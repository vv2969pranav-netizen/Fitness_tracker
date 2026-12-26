package com.fitnesstracker.app.ui.cardio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fitnesstracker.app.domain.model.CardioPoint
import com.fitnesstracker.app.ui.theme.TelemetryTheme
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.roundToInt

/**
 * Reusable osmdroid MapView wrapper with telemetry styling, lifecycle forwarding,
 * inverted dark grayscale tiles for dark mode, Signal Amber polyline, and dot markers.
 */
@Composable
fun OsmMapView(
    points: List<CardioPoint>,
    modifier: Modifier = Modifier,
    followLatest: Boolean = false,
    fitToBounds: Boolean = false,
    recenterRequestKey: Int = 0,
    onUserPan: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = TelemetryTheme.colors
    val isDark = colors.background.luminance() < 0.5f

    val accentArgb = colors.accent.toArgb()
    val ringArgb = colors.surface.toArgb()
    val startArgb = colors.textPrimary.toArgb()
    val surfaceArgb = colors.surface.toArgb()

    val darkTileFilter = remember {
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    -0.153f, -0.515f, -0.052f, 0f, 205f,
                    -0.153f, -0.515f, -0.052f, 0f, 210f,
                    -0.153f, -0.515f, -0.052f, 0f, 218f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val currentDotDrawable = remember(context, accentArgb, ringArgb) {
        createDotDrawable(context, fillColor = accentArgb, borderColor = ringArgb, sizeDp = 16)
    }
    val startDotDrawable = remember(context, startArgb, ringArgb) {
        createDotDrawable(context, fillColor = startArgb, borderColor = ringArgb, sizeDp = 12)
    }

    val mapHolder = remember { OsmMapHolder() }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 3.0
            maxZoomLevel = 20.0
            controller.setZoom(DEFAULT_LIVE_ZOOM)
            setBackgroundColor(surfaceArgb)

            setOnTouchListener { view, event ->
                if (event.action == MotionEvent.ACTION_MOVE) {
                    onUserPan?.invoke()
                }
                if (event.action == MotionEvent.ACTION_UP) {
                    view.performClick()
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.setOnTouchListener(null)
            mapView.overlays.clear()
            mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.setBackgroundColor(surfaceArgb)
            view.overlayManager.tilesOverlay.setColorFilter(if (isDark) darkTileFilter else null)

            val geoPoints = points.map { GeoPoint(it.latitude, it.longitude) }
            view.overlays.clear()

            if (geoPoints.size >= 2) {
                val polyline = Polyline(view).apply {
                    setPoints(geoPoints)
                    outlinePaint.color = accentArgb
                    outlinePaint.strokeWidth = 4f * view.resources.displayMetrics.density
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                    outlinePaint.isAntiAlias = true
                }
                view.overlays.add(polyline)
            }

            if (geoPoints.isNotEmpty()) {
                if (fitToBounds && geoPoints.size >= 2) {
                    val startMarker = Marker(view).apply {
                        position = geoPoints.first()
                        icon = startDotDrawable
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                    }
                    view.overlays.add(startMarker)
                }

                val latestMarker = Marker(view).apply {
                    position = geoPoints.last()
                    icon = currentDotDrawable
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    infoWindow = null
                }
                view.overlays.add(latestMarker)
            }

            val countChanged = geoPoints.size != mapHolder.lastPointCount
            val recenterRequested = recenterRequestKey != mapHolder.lastRecenterKey

            if (geoPoints.isNotEmpty()) {
                if (fitToBounds && (countChanged || recenterRequested)) {
                    view.post {
                        if (geoPoints.size == 1) {
                            view.controller.setZoom(DEFAULT_LIVE_ZOOM)
                            view.controller.setCenter(geoPoints.first())
                        } else {
                            val box = BoundingBox.fromGeoPoints(geoPoints)
                            val paddingPx = (48f * view.resources.displayMetrics.density).roundToInt()
                            runCatching {
                                view.zoomToBoundingBox(box, true, paddingPx)
                            }.onFailure {
                                view.controller.setZoom(DEFAULT_LIVE_ZOOM)
                                view.controller.setCenter(geoPoints.last())
                            }
                        }
                    }
                } else if (followLatest && (countChanged || recenterRequested)) {
                    if (mapHolder.lastPointCount == 0 || recenterRequested) {
                        view.controller.setZoom(DEFAULT_LIVE_ZOOM)
                        view.controller.setCenter(geoPoints.last())
                    } else {
                        view.controller.animateTo(geoPoints.last())
                    }
                }
            }

            mapHolder.lastPointCount = geoPoints.size
            mapHolder.lastRecenterKey = recenterRequestKey
            view.invalidate()
        }
    )
}

private class OsmMapHolder(
    var lastPointCount: Int = 0,
    var lastRecenterKey: Int = 0
)

private fun createDotDrawable(
    context: Context,
    fillColor: Int,
    borderColor: Int,
    sizeDp: Int
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).roundToInt().coerceAtLeast(16)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }

    canvas.drawCircle(center, center, center, borderPaint)
    canvas.drawCircle(center, center, center - (2.5f * density), fillPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private const val DEFAULT_LIVE_ZOOM = 16.5

internal fun Color.isTelemetryDark(): Boolean = this.luminance() < 0.5f
