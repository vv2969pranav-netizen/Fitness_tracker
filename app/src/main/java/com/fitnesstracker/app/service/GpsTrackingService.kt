package com.fitnesstracker.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.fitnesstracker.app.FitnessTrackerApp
import com.fitnesstracker.app.R
import com.fitnesstracker.app.data.preferences.SettingsStore
import com.fitnesstracker.app.data.repository.CardioRepository
import com.fitnesstracker.app.di.IoDispatcher
import com.fitnesstracker.app.domain.calculator.PaceSplitCalculator
import com.fitnesstracker.app.domain.calculator.UnitConverter
import com.fitnesstracker.app.domain.model.CardioActivityType
import com.fitnesstracker.app.domain.model.CardioPoint
import com.fitnesstracker.app.domain.model.CardioSplit
import com.fitnesstracker.app.domain.model.UnitSystem
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class GpsTrackingState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val activityType: CardioActivityType = CardioActivityType.RUN,
    val startedAtMs: Long = 0L,
    val elapsedMs: Long = 0L,
    val distanceMeters: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val currentPaceSecPerKm: Int = 0,
    val avgPaceSecPerKm: Int = 0,
    val currentAccuracyMeters: Float? = null,
    val points: List<CardioPoint> = emptyList(),
    val splits: List<CardioSplit> = emptyList(),
    val lastError: String? = null
)

@AndroidEntryPoint
class GpsTrackingService : Service() {

    @Inject
    lateinit var cardioRepository: CardioRepository

    @Inject
    lateinit var settingsStore: SettingsStore

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var locationManager: LocationManager? = null
    private var tickerJob: Job? = null
    private var settingsJob: Job? = null
    private var isFinishing = false

    @Volatile
    private var unitSystem: UnitSystem = UnitSystem.METRIC
    private var accumulatedActiveMs: Long = 0L
    private var segmentStartRealtimeMs: Long = 0L
    private var lastGpsFixRealtimeMs: Long = 0L
    private val recordedPoints = mutableListOf<CardioPoint>()
    private var isListeningLocations = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER) {
                _trackingState.update { state ->
                    if (state.lastError == ERROR_GPS_DISABLED) state.copy(lastError = null) else state
                }
            }
        }

        override fun onProviderDisabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER && _trackingState.value.isActive) {
                val networkEnabled = runCatching {
                    locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
                }.getOrDefault(false)
                if (!networkEnabled) {
                    _trackingState.update { it.copy(lastError = ERROR_GPS_DISABLED) }
                    updateNotification()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LocationManager::class.java)
        settingsJob = serviceScope.launch(ioDispatcher) {
            settingsStore.settings.collect { settings ->
                unitSystem = settings.unitSystem
                if (_trackingState.value.isActive) {
                    updateNotification()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val type = CardioActivityType.fromName(intent.getStringExtra(EXTRA_ACTIVITY_TYPE))
                startSession(type)
            }
            ACTION_PAUSE -> pauseSession()
            ACTION_RESUME -> resumeSession()
            ACTION_STOP -> stopAndSaveSession()
            else -> {
                if (!_trackingState.value.isActive && !isFinishing) {
                    stopSelf()
                }
            }
        }
        return if (_trackingState.value.isActive || isFinishing) START_STICKY else START_NOT_STICKY
    }

    override fun onDestroy() {
        stopLocationUpdates()
        tickerJob?.cancel()
        settingsJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startSession(activityType: CardioActivityType) {
        if (_trackingState.value.isActive) {
            startForegroundSafely(buildNotification())
            return
        }

        isFinishing = false
        _lastSavedSessionId.value = null
        _isSaving.value = false
        recordedPoints.clear()
        accumulatedActiveMs = 0L
        lastGpsFixRealtimeMs = 0L
        segmentStartRealtimeMs = SystemClock.elapsedRealtime()

        _trackingState.value = GpsTrackingState(
            isActive = true,
            isPaused = false,
            activityType = activityType,
            startedAtMs = System.currentTimeMillis(),
            elapsedMs = 0L
        )

        if (!startForegroundSafely(buildNotification())) {
            abortWithError(ERROR_LOCATION_PERMISSION)
            return
        }

        if (!startLocationUpdates()) {
            return
        }

        startTicker()
    }

    private fun pauseSession() {
        val current = _trackingState.value
        if (!current.isActive || current.isPaused || isFinishing) return

        accumulatedActiveMs = computeElapsedMs()
        stopLocationUpdates()
        _trackingState.update {
            it.copy(
                isPaused = true,
                elapsedMs = accumulatedActiveMs,
                currentPaceSecPerKm = 0
            )
        }
        updateNotification()
    }

    private fun resumeSession() {
        val current = _trackingState.value
        if (!current.isActive || !current.isPaused || isFinishing) return

        segmentStartRealtimeMs = SystemClock.elapsedRealtime()
        _trackingState.update {
            it.copy(
                isPaused = false,
                lastError = null
            )
        }
        if (!startLocationUpdates()) {
            return
        }
        updateNotification()
    }

    private fun stopAndSaveSession() {
        val current = _trackingState.value
        if (isFinishing) return
        if (!current.isActive) {
            _isSaving.value = false
            stopForegroundSafely()
            stopSelf()
            return
        }

        isFinishing = true
        _isSaving.value = true
        val finalElapsedMs = if (current.isPaused) accumulatedActiveMs else computeElapsedMs()
        val pointsSnapshot = recordedPoints.toList()
        recordedPoints.clear()
        accumulatedActiveMs = 0L
        val activityType = current.activityType
        val startedAt = if (current.startedAtMs > 0L) current.startedAtMs else System.currentTimeMillis()

        tickerJob?.cancel()
        tickerJob = null
        stopLocationUpdates()

        _trackingState.update {
            it.copy(
                isActive = false,
                isPaused = false,
                elapsedMs = finalElapsedMs,
                currentPaceSecPerKm = 0
            )
        }

        serviceScope.launch {
            val savedId: Long? = withContext(ioDispatcher + NonCancellable) {
                if (pointsSnapshot.isNotEmpty() || finalElapsedMs >= MIN_SAVE_DURATION_MS) {
                    runCatching {
                        cardioRepository.saveGpsSession(
                            activityType = activityType,
                            startedAt = startedAt,
                            durationMs = finalElapsedMs,
                            points = pointsSnapshot,
                            notes = ""
                        )
                    }.onFailure {
                        _trackingState.update { state -> state.copy(lastError = ERROR_SAVE_FAILED) }
                    }.getOrNull()
                } else {
                    null
                }
            }

            _lastSavedSessionId.value = savedId
            _isSaving.value = false
            isFinishing = false
            stopForegroundSafely()
            stopSelf()
        }
    }

    private fun startForegroundSafely(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            _trackingState.update { it.copy(lastError = ERROR_SERVICE_START) }
            false
        }
    }

    private fun stopForegroundSafely() {
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    private fun startLocationUpdates(): Boolean {
        val manager = locationManager ?: run {
            abortWithError(ERROR_LOCATION_UNAVAILABLE)
            return false
        }

        if (isListeningLocations) return true

        val gpsEnabled = runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        val networkEnabled = runCatching {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)

        return try {
            var registeredAny = false
            if (manager.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                manager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    LOCATION_MIN_TIME_MS,
                    LOCATION_MIN_DISTANCE_M,
                    locationListener,
                    mainLooper
                )
                registeredAny = true
            }
            if (manager.allProviders.contains(LocationManager.NETWORK_PROVIDER)) {
                manager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    NETWORK_MIN_TIME_MS,
                    LOCATION_MIN_DISTANCE_M,
                    locationListener,
                    mainLooper
                )
                registeredAny = true
            }
            isListeningLocations = registeredAny
            if (!gpsEnabled && !networkEnabled) {
                _trackingState.update { it.copy(lastError = ERROR_GPS_DISABLED) }
            } else if (!registeredAny) {
                abortWithError(ERROR_LOCATION_UNAVAILABLE)
                return false
            }
            true
        } catch (_: SecurityException) {
            abortWithError(ERROR_LOCATION_PERMISSION)
            false
        } catch (_: IllegalArgumentException) {
            abortWithError(ERROR_LOCATION_UNAVAILABLE)
            false
        }
    }

    private fun stopLocationUpdates() {
        if (!isListeningLocations) return
        runCatching {
            locationManager?.removeUpdates(locationListener)
        }
        isListeningLocations = false
    }

    private fun abortWithError(message: String) {
        tickerJob?.cancel()
        tickerJob = null
        stopLocationUpdates()
        _trackingState.update {
            it.copy(
                isActive = false,
                isPaused = false,
                currentPaceSecPerKm = 0,
                lastError = message
            )
        }
        _isSaving.value = false
        isFinishing = false
        stopForegroundSafely()
        stopSelf()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(TICK_INTERVAL_MS)
                val current = _trackingState.value
                if (!current.isActive || current.isPaused) continue

                val elapsed = computeElapsedMs()
                val avgPace = PaceSplitCalculator.averagePaceSecPerKm(current.distanceMeters, elapsed)
                val staleFix = recordedPoints.lastOrNull()?.let { last ->
                    System.currentTimeMillis() - last.timestamp > STALE_PACE_WINDOW_MS
                } ?: true

                _trackingState.update {
                    it.copy(
                        elapsedMs = elapsed,
                        avgPaceSecPerKm = avgPace,
                        currentPaceSecPerKm = if (staleFix) 0 else it.currentPaceSecPerKm
                    )
                }
                updateNotification()
            }
        }
    }

    private fun handleLocation(location: Location) {
        val current = _trackingState.value
        if (!current.isActive || current.isPaused || isFinishing) return

        val nowRealtime = SystemClock.elapsedRealtime()
        val isGps = location.provider == LocationManager.GPS_PROVIDER
        if (isGps) {
            lastGpsFixRealtimeMs = nowRealtime
        } else if (lastGpsFixRealtimeMs > 0L && nowRealtime - lastGpsFixRealtimeMs < GPS_PRIORITY_WINDOW_MS) {
            return
        }

        val accuracy = if (location.hasAccuracy()) location.accuracy else Float.POSITIVE_INFINITY
        val accuracyValue = if (accuracy.isFinite() && accuracy >= 0f) accuracy else null

        if (current.lastError == ERROR_GPS_DISABLED) {
            _trackingState.update { it.copy(lastError = null) }
        }

        // Always expose live accuracy so UI can accurately display "Acquiring GPS signal..."
        if (accuracyValue == null || accuracyValue >= PaceSplitCalculator.MAX_ACCURACY_METERS) {
            _trackingState.update { it.copy(currentAccuracyMeters = accuracyValue) }
            return
        }

        val timestamp = if (location.time > 0L) location.time else System.currentTimeMillis()
        val candidate = CardioPoint(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = if (location.hasAltitude()) location.altitude else 0.0,
            accuracyMeters = accuracyValue,
            timestamp = timestamp
        )

        val previous = recordedPoints.lastOrNull()
        if (previous != null) {
            val deltaMeters = PaceSplitCalculator.haversineMeters(
                previous.latitude,
                previous.longitude,
                candidate.latitude,
                candidate.longitude
            )
            val deltaTimeMs = (candidate.timestamp - previous.timestamp).coerceAtLeast(0L)
            if (deltaMeters < MIN_POINT_DISPLACEMENT_M && deltaTimeMs < LOCATION_MIN_TIME_MS) {
                _trackingState.update { it.copy(currentAccuracyMeters = accuracyValue) }
                return
            }
        }

        recordedPoints.add(candidate)
        val elapsed = computeElapsedMs()
        val snapshot = recordedPoints.toList()
        val summary = PaceSplitCalculator.summarize(
            points = snapshot,
            durationMs = elapsed
        )
        val currentPace = computeCurrentPaceSecPerKm(snapshot, location)

        _trackingState.update {
            it.copy(
                elapsedMs = elapsed,
                distanceMeters = summary.distanceMeters,
                elevationGainMeters = summary.elevationGainMeters,
                avgPaceSecPerKm = summary.avgPaceSecPerKm,
                currentPaceSecPerKm = currentPace,
                currentAccuracyMeters = accuracyValue,
                points = snapshot,
                splits = summary.splits,
                lastError = null
            )
        }
        updateNotification()
    }

    private fun computeCurrentPaceSecPerKm(
        points: List<CardioPoint>,
        latestLocation: Location
    ): Int {
        if (latestLocation.hasSpeed() && latestLocation.speed >= MIN_MOVING_SPEED_MPS) {
            val secPerKm = (1000.0 / latestLocation.speed).toInt()
            if (secPerKm in MIN_VALID_PACE_SEC_PER_KM..MAX_VALID_PACE_SEC_PER_KM) {
                return secPerKm
            }
        }
        if (points.size < 2) return 0
        val endPoint = points.last()
        val cutoffTime = endPoint.timestamp - CURRENT_PACE_WINDOW_MS
        val windowStartIdx = points.indexOfFirst { it.timestamp >= cutoffTime }
            .takeIf { it >= 0 && it < points.lastIndex }
            ?: (points.size - 2)

        var distance = 0.0
        for (i in windowStartIdx until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            distance += PaceSplitCalculator.haversineMeters(a.latitude, a.longitude, b.latitude, b.longitude)
        }
        val durationMs = endPoint.timestamp - points[windowStartIdx].timestamp
        if (distance < MIN_WINDOW_DISTANCE_M || durationMs <= 0L) return 0
        val pace = PaceSplitCalculator.averagePaceSecPerKm(distance, durationMs)
        return if (pace in MIN_VALID_PACE_SEC_PER_KM..MAX_VALID_PACE_SEC_PER_KM) pace else 0
    }

    private fun computeElapsedMs(): Long {
        val activeSegment = (SystemClock.elapsedRealtime() - segmentStartRealtimeMs).coerceAtLeast(0L)
        return accumulatedActiveMs + activeSegment
    }

    private fun updateNotification() {
        val state = _trackingState.value
        if (!state.isActive) return
        val manager = getSystemService(android.app.NotificationManager::class.java) ?: return
        runCatching {
            manager.notify(NOTIF_ID, buildNotification())
        }
    }

    private fun buildNotification(): Notification {
        val state = _trackingState.value
        val statusSuffix = if (state.isPaused) " · PAUSED" else ""
        val title = "${state.activityType.label.uppercase()} · ${UnitConverter.formatDuration(state.elapsedMs)}$statusSuffix"
        val distanceText = UnitConverter.formatDistance(state.distanceMeters, unitSystem)
        val paceText = UnitConverter.formatPace(state.avgPaceSecPerKm, unitSystem)
        val contentText = "$distanceText · $paceText"

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                REQUEST_OPEN_APP,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val toggleAction = if (state.isPaused) {
            val resumeIntent = Intent(this, GpsTrackingService::class.java).apply {
                action = ACTION_RESUME
            }
            val pending = PendingIntent.getService(
                this,
                REQUEST_TOGGLE,
                resumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(0, "Resume", pending).build()
        } else {
            val pauseIntent = Intent(this, GpsTrackingService::class.java).apply {
                action = ACTION_PAUSE
            }
            val pending = PendingIntent.getService(
                this,
                REQUEST_TOGGLE,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(0, "Pause", pending).build()
        }

        return NotificationCompat.Builder(this, FitnessTrackerApp.CHANNEL_GPS_TRACKING)
            .setSmallIcon(R.drawable.ic_stat_telemetry)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentPendingIntent)
            .addAction(toggleAction)
            .build()
    }

    companion object {
        const val ACTION_START = "com.fitnesstracker.app.action.GPS_START"
        const val ACTION_PAUSE = "com.fitnesstracker.app.action.GPS_PAUSE"
        const val ACTION_RESUME = "com.fitnesstracker.app.action.GPS_RESUME"
        const val ACTION_STOP = "com.fitnesstracker.app.action.GPS_STOP"
        const val EXTRA_ACTIVITY_TYPE = "extra_activity_type"
        const val NOTIF_ID = 4101

        private const val REQUEST_OPEN_APP = 100
        private const val REQUEST_TOGGLE = 101
        private const val TICK_INTERVAL_MS = 1000L
        private const val LOCATION_MIN_TIME_MS = 1000L
        private const val NETWORK_MIN_TIME_MS = 3000L
        private const val LOCATION_MIN_DISTANCE_M = 2f
        private const val GPS_PRIORITY_WINDOW_MS = 15_000L
        private const val STALE_PACE_WINDOW_MS = 12_000L
        private const val CURRENT_PACE_WINDOW_MS = 20_000L
        private const val MIN_WINDOW_DISTANCE_M = 15.0
        private const val MIN_POINT_DISPLACEMENT_M = 0.5
        private const val MIN_MOVING_SPEED_MPS = 0.5f
        private const val MIN_VALID_PACE_SEC_PER_KM = 60
        private const val MAX_VALID_PACE_SEC_PER_KM = 1800
        private const val MIN_SAVE_DURATION_MS = 1000L

        private const val ERROR_LOCATION_PERMISSION = "Location permission required."
        private const val ERROR_LOCATION_UNAVAILABLE = "Location provider unavailable."
        private const val ERROR_GPS_DISABLED = "GPS is disabled. Enable location services."
        private const val ERROR_SERVICE_START = "Unable to start tracking service."
        private const val ERROR_SAVE_FAILED = "Failed to save GPS session."

        private val _trackingState = MutableStateFlow(GpsTrackingState())
        val trackingState: StateFlow<GpsTrackingState> = _trackingState.asStateFlow()

        private val _lastSavedSessionId = MutableStateFlow<Long?>(null)
        val lastSavedSessionId: StateFlow<Long?> = _lastSavedSessionId.asStateFlow()

        private val _isSaving = MutableStateFlow(false)
        val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

        fun clearLastSavedSessionId() {
            _lastSavedSessionId.value = null
        }

        fun startTracking(context: Context, activityType: CardioActivityType) {
            val intent = Intent(context, GpsTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ACTIVITY_TYPE, activityType.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pauseTracking(context: Context) {
            val intent = Intent(context, GpsTrackingService::class.java).apply {
                action = ACTION_PAUSE
            }
            runCatching { context.startService(intent) }
        }

        fun resumeTracking(context: Context) {
            val intent = Intent(context, GpsTrackingService::class.java).apply {
                action = ACTION_RESUME
            }
            runCatching { context.startService(intent) }
        }

        fun stopTracking(context: Context) {
            val intent = Intent(context, GpsTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
