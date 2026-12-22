package com.example.cityexplorer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.navigation.fragment.findNavController
import com.example.cityexplorer.extensions.showSnackbar
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationsFragment : Fragment() {

    private lateinit var notificationAllow: SwitchMaterial
    private lateinit var notificationSmart: SwitchMaterial
    private lateinit var silentTime: SwitchMaterial

    private lateinit var notificationTime: MaterialCardView
    private lateinit var notificationTimePreview: TextView

    private lateinit var quietTime: MaterialCardView
    private lateinit var quietTimePreview: TextView

    private lateinit var backBtn: ImageView

    private lateinit var prefs: SharedPreferences

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            view?.showSnackbar("Без разрешения уведомления не будут приходить")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_notifications, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)

        notificationAllow = view.findViewById(R.id.allow_notifications)
        notificationSmart = view.findViewById(R.id.smart_notifications)
        silentTime = view.findViewById(R.id.silent_time)

        notificationTime = view.findViewById(R.id.notification_time)
        notificationTimePreview = view.findViewById(R.id.notifications_time_preview)

        quietTime = view.findViewById(R.id.quiet_time)
        quietTimePreview = view.findViewById(R.id.quiet_time_preview)

        notificationAllow.isChecked = prefs.getBoolean("allow_notifications", true)
        notificationSmart.isChecked = prefs.getBoolean("smart_notifications", false)
        silentTime.isChecked = prefs.getBoolean("silent_time", false)
        notificationTimePreview.text = prefs.getString("notification_time", "18:00")
        quietTimePreview.text = prefs.getString("quiet_time", "23:00 - 08:00")

        val notificationTypes = arrayOf(notificationSmart, silentTime, notificationTime, quietTime)
        for (i in 0 until notificationTypes.count()) {
            notificationTypes[i].isEnabled = notificationAllow.isChecked
            alfaChange(notificationTypes[i], notificationAllow)
        }

        quietTime.isEnabled = silentTime.isChecked
        alfaChange(quietTime, silentTime)

        notificationAllow.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("allow_notifications", isChecked).apply()
            updateUIState()

            if (isChecked) {
                checkNotificationPermission()
                val time = prefs.getString("notification_time", "18:00") ?: "18:00"
                NotificationScheduler.schedule(requireContext(), time)
            } else {
                NotificationScheduler.cancel(requireContext())
            }
        }

        notificationSmart.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("smart_notifications", isChecked).apply()
        }

        silentTime.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("silent_time", isChecked).apply()
            updateUIState()
        }

        notificationTime.setOnClickListener {
            val currentTime = notificationTimePreview.text.toString()
            val hour = currentTime.substring(0, 2).toIntOrNull() ?: 18
            val minute = currentTime.substring(3, 5).toIntOrNull() ?: 0

            TimePickerDialog(requireContext(), { _, h, m ->
                val formatted = String.format("%02d:%02d", h, m)
                notificationTimePreview.text = formatted
                prefs.edit().putString("notification_time", formatted).apply()
                NotificationScheduler.schedule(requireContext(), formatted)
            }, hour, minute, true).show()
        }

        quietTime.setOnClickListener {
            val fullRange = quietTimePreview.text.toString().split('-')
            val start = fullRange[0].trim()
            val end = fullRange[1].trim()

            val startHour = start.substring(0, 2).toIntOrNull() ?: 23
            val startMinute = start.substring(3, 5).toIntOrNull() ?: 0
            val endHour = end.substring(0, 2).toIntOrNull() ?: 8
            val endMinute = end.substring(3, 5).toIntOrNull() ?: 0

            TimePickerDialog(requireContext(), { _, sh, sm ->
                val startTime = String.format("%02d:%02d", sh, sm)
                TimePickerDialog(requireContext(), { _, eh, em ->
                    val endTime = String.format("%02d:%02d", eh, em)
                    val newFullRange = "$startTime - $endTime"
                    quietTimePreview.text = newFullRange
                    prefs.edit().putString("quiet_time", newFullRange).apply()
                }, endHour, endMinute, true).show()
            }, startHour, startMinute, true).show()
        }

        backBtn = view.findViewById(R.id.back_btn)
        backBtn.setOnClickListener { findNavController().navigateUp() }

        if (notificationAllow.isChecked) {
            val time = prefs.getString("notification_time", "18:00") ?: "18:00"
            NotificationScheduler.schedule(requireContext(), time)
        }
    }

    private fun updateUIState() {
        val isAllow = notificationAllow.isChecked
        val isSilent = silentTime.isChecked

        notificationSmart.isEnabled = isAllow
        notificationSmart.alpha = if (isAllow) 1.0f else 0.5f

        notificationTime.isEnabled = isAllow
        notificationTime.alpha = if (isAllow) 1.0f else 0.5f

        silentTime.isEnabled = isAllow
        silentTime.alpha = if (isAllow) 1.0f else 0.5f

        val quietActive = isAllow && isSilent
        quietTime.isEnabled = quietActive
        quietTime.alpha = if (quietActive) 1.0f else 0.5f
    }

    private fun alfaChange(alfaLayout: View, switch: SwitchMaterial) {
        alfaLayout.alpha = if (switch.isChecked) 1.0f else 0.5f
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}