package com.example.cityexplorer.services

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.cityexplorer.LocationHelper
import com.example.cityexplorer.MainActivity
import com.example.cityexplorer.R
import com.example.cityexplorer.database.AppDatabase
import com.example.cityexplorer.database.TrackPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
class TrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var isTracking = true
    private var satellitesUsedInFix = 0

    private val gnssCallback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            var count = 0
            for (i in 0 until status.satelliteCount) {
                if (status.usedInFix(i)) count++
            }
            satellitesUsedInFix = count
        }
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (location.accuracy > LocationHelper.ACCURACY_THRESHOLD) return
            if (location.provider == LocationManager.GPS_PROVIDER &&
                satellitesUsedInFix < LocationHelper.MIN_SATELLITES
            ) return
            if (!isTracking) return

            val prefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
            val lastTime = prefs.getLong("last_track_point_time", 0L)
            if (lastTime > 0 && System.currentTimeMillis() - lastTime > 10 * 60 * 1000) {
                serviceScope.launch { SyncManager.sendMapRequest(applicationContext) }
            }
            prefs.edit().putLong("last_track_point_time", System.currentTimeMillis()).apply()

            val db = AppDatabase.getDatabase(applicationContext)
            val trackPointDao = db.trackPointDao()
            serviceScope.launch {
                trackPointDao.insert(
                    TrackPoint(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        timestamp = System.currentTimeMillis()
                    )
                )

                //поиск секций рядом
                val delta = 0.0005
                val nearby = db.streetSectionDao().getSectionsInArea(
                    location.latitude - delta, location.latitude + delta,
                    location.longitude - delta, location.longitude + delta
                )
                Log.d("Active", "nearby=${nearby.size}")
                val prepassed = nearby.filter {
                    LocationHelper.distanceToSegment(
                        location.latitude, location.longitude,
                        it.startLat, it.startLon, it.endLat, it.endLon
                    ) < 8.0
                }.map { it.id }

                if (prepassed.isNotEmpty()) {
                    db.streetSectionDao().markPrePassed(prepassed)
                    db.streetSectionDao().markActive(prepassed)
                }
            }
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}

        @Deprecated("Deprecated")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    override fun onCreate() {
        super.onCreate()
        val hasFine = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            stopSelf()
            return
        }

        createNotificationChannel()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                createNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, createNotification())
        }

        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            locationManager.registerGnssStatusCallback(
                gnssCallback,
                Handler(Looper.getMainLooper())
            )
        }

        val prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val mode = prefs.getString("tracking_mode", "background")
        isTracking = mode != "manual"

        LocationHelper.start(this, locationListener)
        serviceScope.launch {
            while (isActive) {
                delay(5000)
                if (isTracking) {
                    Log.d("Sync", "Таймер: вызываю sendMapRequest")
                    SyncManager.sendMapRequest(applicationContext)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                isTracking = true
                getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().putBoolean("is_tracking", true).apply()
                updateNotification()
            }
            ACTION_STOP -> {
                isTracking = false
                getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().putBoolean("is_tracking", false).apply()
                updateNotification()
                serviceScope.launch {
                    val db = AppDatabase.getDatabase(applicationContext)
                    db.streetSectionDao().clearActive()
                    db.streetSectionDao().clearPrePassed()
                }
            }
            ACTION_EXIT -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            locationManager.unregisterGnssStatusCallback(gnssCallback)
        }
        LocationHelper.stop(this, locationListener)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Трекинг прогулки",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CityExplorer")
            .setContentText(if (isTracking) "Идёт запись прогулки" else "Трекинг остановлен")
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, createNotification())
    }

    companion object {
        const val CHANNEL_ID = "tracking_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.cityexplorer.ACTION_START"
        const val ACTION_STOP = "com.example.cityexplorer.ACTION_STOP"
        const val ACTION_EXIT = "com.example.cityexplorer.ACTION_EXIT"

        fun start(context: Context) {
            val intent = Intent(context, TrackingService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, TrackingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun exit(context: Context) {
            val intent = Intent(context, TrackingService::class.java).apply {
                action = ACTION_EXIT
            }
            context.startService(intent)
        }
    }
}