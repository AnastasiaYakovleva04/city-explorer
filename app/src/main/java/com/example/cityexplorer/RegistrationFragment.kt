package com.example.cityexplorer

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import androidx.core.util.PatternsCompat

class RegistrationFragment : Fragment() {

    private lateinit var emailInput: TextInputEditText
    private lateinit var loginInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var signIn: TextView
    private lateinit var regBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        return inflater.inflate(R.layout.fragment_registration, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        emailInput = view.findViewById(R.id.email_input)
        loginInput = view.findViewById(R.id.login_input)
        passwordInput = view.findViewById(R.id.password_input)
        signIn = view.findViewById(R.id.sign_in)
        regBtn = view.findViewById(R.id.reg_btn)

        regBtn.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val login = loginInput.text.toString().trim()
            val password = passwordInput.text.toString()

            if (email.isEmpty() || login.isEmpty() || password.isEmpty()){
                view.showSnackbar("Все поля должны быть заполнены")
                return@setOnClickListener
            }

            if (!PatternsCompat.EMAIL_ADDRESS.matcher(email).matches()){
                view.showSnackbar("Некорректный ввод e-mail")
                return@setOnClickListener
            }

            //проверка на уникальность логина

            if (password.length < 8){
                view.showSnackbar("Пароль должен сожержать не менее 8 символов")
                return@setOnClickListener
            }

            //регистрация на сервере и сохранение сессии

            findNavController().navigate(R.id.action_fragment_registration_to_fragment_main)
        }

        signIn.setOnClickListener { findNavController().navigate(R.id.action_fragment_registration_to_fragment_login) }
    }
}