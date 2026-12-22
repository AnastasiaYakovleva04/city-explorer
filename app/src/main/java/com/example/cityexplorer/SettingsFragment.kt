package com.example.cityexplorer

import android.app.TimePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.switchmaterial.SwitchMaterial
import androidx.transition.TransitionManager
import com.example.cityexplorer.adapters.SettingsAdapter
import com.example.cityexplorer.database.AppDatabase
import com.example.cityexplorer.models.SettingsItem
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {
    private lateinit var avatar: ImageView
    private lateinit var login: TextView
    private lateinit var level: TextView
    private lateinit var settings: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val db = AppDatabase.getDatabase(requireContext())
        val userDao = db.userDao()

        settings = view.findViewById(R.id.recycler_settings)
        settings.layoutManager = LinearLayoutManager(requireContext())

        val settingsList = listOf(
            SettingsItem(R.drawable.ic_account, "Аккаунт", "account"),
            SettingsItem(R.drawable.ic_notification_full, "Уведомления", "notifications"),
            SettingsItem(R.drawable.ic_settings, "Режим работы", "mode")
        )

        val adapter = SettingsAdapter(settingsList) { clickedItem ->
            when (clickedItem.actionId) {
                "account" -> findNavController().navigate(R.id.action_fragment_settings_to_fragment_account)
                "notifications" -> findNavController().navigate(R.id.action_fragment_settings_to_fragment_notifications)
                "mode" -> findNavController().navigate(R.id.action_fragment_settings_to_fragment_mode)
            }
        }
        settings.adapter = adapter

        avatar = view.findViewById(R.id.avatar)
        login = view.findViewById(R.id.login)
        level = view.findViewById(R.id.level)

        viewLifecycleOwner.lifecycleScope.launch {
            val user = userDao.getUser().first()
            if (user != null){
                login.text = user.username
                level.text = "${user.level} уровень"
            }
            else{
                login.text = "Пользователь"
                level.text = "0 уровень"
            }
        }
    }
}