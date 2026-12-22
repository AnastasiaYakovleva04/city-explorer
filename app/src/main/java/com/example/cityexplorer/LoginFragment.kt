package com.example.cityexplorer

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.navigation.fragment.findNavController
import com.example.cityexplorer.extensions.showSnackbar
import com.google.android.material.textfield.TextInputEditText

class LoginFragment : Fragment() {

    private lateinit var loginInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var forgotPass: TextView
    private lateinit var registration: TextView
    private lateinit var loginBtn: Button
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_login, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loginInput = view.findViewById(R.id.login_input)
        passwordInput = view.findViewById(R.id.password_input)
        forgotPass = view.findViewById(R.id.password_forgot)
        registration = view.findViewById(R.id.registration)
        loginBtn = view.findViewById(R.id.login_btn)
        prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)

        loginBtn.setOnClickListener {
            val login = loginInput.text.toString().trim()
            val password = passwordInput.text.toString()

            if (login.isEmpty() || password.isEmpty()){
                view.showSnackbar("Все поля должны быть заполнены")
                return@setOnClickListener
            }

            //проверка на существующего пользователя

            prefs.edit()
                .putBoolean("is_logged_in", true)
                .putBoolean("show_mode_card", true)
                .apply()
            findNavController().navigate(R.id.action_fragment_login_to_fragment_main)
        }

        registration.setOnClickListener { findNavController().navigate(R.id.action_fragment_login_to_fragment_registration) }
        //forgotPass.setOnClickListener { findNavController().navigate() }
    }
}