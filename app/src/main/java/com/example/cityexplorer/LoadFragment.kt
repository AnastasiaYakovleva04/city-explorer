package com.example.cityexplorer

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.cityexplorer.database.AppDatabase
import com.example.cityexplorer.database.User
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LoadFragment : Fragment() {
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_load, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val db = AppDatabase.getDatabase(requireContext())
        val userDao = db.userDao()

        viewLifecycleOwner.lifecycleScope.launch {
            val existing = userDao.getUser().first()
            if (existing == null) {
                userDao.saveUser(
                    User(
                        id = 1,
                        username = "Анастасия",
                        email = "nnstesse@mail.com",
                        level = 1,
                        xp = 0
                    )
                )
            }
        }

        viewLifecycleOwner.lifecycleScope.launch{
            delay(2000)

            prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
            val isLoggedIn = prefs.getBoolean("is_logged_in", false)
            prefs.edit().putBoolean("show_mode_card", true).apply()

            if (isLoggedIn) {
                findNavController().navigate(R.id.action_fragment_load_to_fragment_main)
            } else {
                findNavController().navigate(R.id.action_fragment_load_to_fragment_login)
            }


        }
    }
}