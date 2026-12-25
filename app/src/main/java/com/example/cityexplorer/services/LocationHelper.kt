package com.example.cityexplorer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat

object LocationHelper {
    const val INTERVAL_MS = 500L
    const val MIN_DISTANCE = 3f
    const val ACCURACY_THRESHOLD = 25f
    const val MIN_SATELLITES = 4
    private const val EARTH_RADIUS = 6371000.0

    fun start(context: Context, listener: LocationListener) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val provider = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return
        }

        lm.requestLocationUpdates(
            provider,
            INTERVAL_MS,
            MIN_DISTANCE,
            listener,
            Looper.getMainLooper()
        )
    }

    fun stop(context: Context, listener: LocationListener) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm.removeUpdates(listener)
    }

    fun distanceToSegment(
        lat: Double, lon: Double,
        startLat: Double, startLon: Double,
        endLat: Double, endLon: Double
    ): Double {
        //перевод в локальные координаты (метры) относительно точки
        val x = (lon - startLon) * Math.cos(Math.toRadians(lat)) * EARTH_RADIUS * Math.PI / 180
        val y = (lat - startLat) * EARTH_RADIUS * Math.PI / 180

        val dx = (endLon - startLon) * Math.cos(Math.toRadians(lat)) * EARTH_RADIUS * Math.PI / 180
        val dy = (endLat - startLat) * EARTH_RADIUS * Math.PI / 180

        val lengthSq = dx * dx + dy * dy
        val t = if (lengthSq == 0.0) 0.0 else ((x * dx + y * dy) / lengthSq).coerceIn(0.0, 1.0)

        val projX = t * dx
        val projY = t * dy
        return Math.hypot(x - projX, y - projY)
    }
}