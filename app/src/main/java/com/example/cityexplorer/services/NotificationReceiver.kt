package com.example.cityexplorer.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.cityexplorer.MainActivity
import com.example.cityexplorer.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)

        if (!prefs.getBoolean("allow_notifications", true)) return

        // Тихие часы
        if (prefs.getBoolean("silent_time", false)) {
            val quietRange = prefs.getString("quiet_time", "23:00 - 08:00") ?: "23:00 - 08:00"
            val parts = quietRange.split("-")
            if (parts.size == 2) {
                val start = parts[0].trim()
                val end = parts[1].trim()
                val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                if (isTimeInRange(now, start, end)) {
                    scheduleNext(context)
                    return
                }
            }
        }

        // Умные уведомления: не отправлять, если уже гулял сегодня
        if (prefs.getBoolean("smart_notifications", false)) {
            val lastWalkDate = prefs.getString("last_walk_date", "")
            val today = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
            if (lastWalkDate == today) {
                scheduleNext(context)
                return
            }
        }

        sendNotification(context)
        scheduleNext(context)
    }

    private fun sendNotification(context: Context) {
        val channelId = "city_explorer_channel"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Напоминания о прогулках",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle("Пора на прогулку!")
            .setContentText("Открой новые улицы города и заработай XP")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1, notification)
    }

    private fun scheduleNext(context: Context) {
        val prefs = context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val time = prefs.getString("notification_time", "18:00") ?: "18:00"
        NotificationScheduler.schedule(context, time)
    }

    private fun isTimeInRange(now: String, start: String, end: String): Boolean {
        return try {
            val nowMinutes = now.substring(0, 2).toInt() * 60 + now.substring(3, 5).toInt()
            val startMinutes = start.substring(0, 2).toInt() * 60 + start.substring(3, 5).toInt()
            val endMinutes = end.substring(0, 2).toInt() * 60 + end.substring(3, 5).toInt()
            if (startMinutes <= endMinutes) nowMinutes in startMinutes..endMinutes
            else nowMinutes >= startMinutes || nowMinutes <= endMinutes
        } catch (e: Exception) {
            false
        }
    }
}