package com.fitnesstracker.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp
import org.osmdroid.config.Configuration
import java.io.File

@HiltAndroidApp
class FitnessTrackerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        configureOsmdroid()
        createNotificationChannels()
    }

    private fun configureOsmdroid() {
        val osmdroidBase = File(filesDir, "osmdroid").apply { mkdirs() }
        val tileCache = File(osmdroidBase, "tiles").apply { mkdirs() }

        Configuration.getInstance().apply {
            userAgentValue = "$packageName/${BuildConfig.VERSION_NAME}"
            osmdroidBasePath = osmdroidBase
            osmdroidTileCache = tileCache
        }
    }

    private fun createNotificationChannels() {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return

        val gpsChannel = NotificationChannel(
            CHANNEL_GPS_TRACKING,
            getString(R.string.channel_gps_tracking_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_gps_tracking_description)
            setShowBadge(false)
        }

        val restTimerChannel = NotificationChannel(
            CHANNEL_REST_TIMER,
            getString(R.string.channel_rest_timer_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.channel_rest_timer_description)
            enableVibration(true)
            setShowBadge(false)
        }

        notificationManager.createNotificationChannels(listOf(gpsChannel, restTimerChannel))
    }

    companion object {
        const val CHANNEL_GPS_TRACKING = "gps_tracking"
        const val CHANNEL_REST_TIMER = "rest_timer"
    }
}
