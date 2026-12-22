package com.example.cityexplorer

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.transition.TransitionManager
import com.example.cityexplorer.database.AppDatabase
import com.example.cityexplorer.database.User
import com.example.cityexplorer.extensions.showSnackbar
import com.example.cityexplorer.extensions.toggleExpand
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AccountFragment : Fragment() {

    private lateinit var accountRoot: LinearLayout
    private lateinit var avatar: ImageView
    private lateinit var loginPreview: TextView
    private lateinit var emailPreview: TextView

    private lateinit var editData: LinearLayout
    private lateinit var arrowEditData: ImageView
    private lateinit var settingsEditData: LinearLayout

    private lateinit var loginInput: TextInputEditText
    private lateinit var emailInput: TextInputEditText
    private lateinit var cancelEditBtn: MaterialButton
    private lateinit var saveEditBtn: MaterialButton

    private lateinit var changePass: LinearLayout
    private lateinit var arrowChangePass: ImageView
    private lateinit var settingsChangePass: LinearLayout

    private lateinit var oldPassInput: TextInputEditText
    private lateinit var newPassInput: TextInputEditText
    private lateinit var confirmPassInput: TextInputEditText
    private lateinit var cancelPassBtn: MaterialButton
    private lateinit var savePassBtn: MaterialButton

    private lateinit var logoutBtn: MaterialButton
    private lateinit var backBtn: ImageView

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        return inflater.inflate(R.layout.fragment_account, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val db = AppDatabase.getDatabase(requireContext())
        val userDao = db.userDao()
        prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)


        accountRoot = view.findViewById(R.id.account_root)

        avatar = view.findViewById(R.id.avatar)
        loginPreview = view.findViewById(R.id.login_preview)
        emailPreview = view.findViewById(R.id.email_preview)

        editData = view.findViewById(R.id.edit_data)
        arrowEditData = view.findViewById(R.id.arrow_edit_data)
        settingsEditData = view.findViewById(R.id.settings_edit_data)


        editData.setOnClickListener {
            editData.toggleExpand(settingsEditData, arrowEditData, accountRoot)
        }

        loginInput = view.findViewById(R.id.login_input)
        emailInput = view.findViewById(R.id.email_input)


        viewLifecycleOwner.lifecycleScope.launch {
            val user = userDao.getUser().first()
            if (user != null) {
                loginPreview.text = user.username
                emailPreview.text = user.email
                loginInput.setText(user.username)
                emailInput.setText(user.email)
            }
            else{
                loginPreview.text = "Пользователь"
                loginPreview.text = "user@mail.ru"
                loginInput.setText("Пользователь")
                emailInput.setText("user@mail.ru")
            }
        }

        saveEditBtn = view.findViewById(R.id.save_edit_btn)
        cancelEditBtn = view.findViewById(R.id.cancel_edit_btn)

        saveEditBtn.setOnClickListener {
            val newLogin = loginInput.text.toString().trim()
            val newEmail = emailInput.text.toString().trim()

            if (newLogin.isEmpty() || newEmail.isEmpty()) {
                view.showSnackbar("Поля не могут быть пустыми")
                return@setOnClickListener
            }

            viewLifecycleOwner.lifecycleScope.launch {
                val curUser = userDao.getUser().first()
                if (curUser != null)
                    userDao.saveUser(curUser.copy(username = newLogin, email = newEmail))
            }

            loginPreview.text = newLogin
            emailPreview.text = newEmail

            editData.toggleExpand(settingsEditData, arrowEditData, accountRoot)
            view.showSnackbar("Данные успешно обновлены")
        }

        cancelEditBtn.setOnClickListener {
            loginInput.setText(loginPreview.text)
            emailInput.setText(emailPreview.text)
            editData.toggleExpand(settingsEditData, arrowEditData, accountRoot)
        }


        changePass = view.findViewById(R.id.change_pass)
        arrowChangePass = view.findViewById(R.id.arrow_change_pass)
        settingsChangePass = view.findViewById(R.id.settings_change_pass)

        changePass.setOnClickListener {
            changePass.toggleExpand(settingsChangePass, arrowChangePass, accountRoot)
        }

        oldPassInput = view.findViewById(R.id.old_pass)
        newPassInput = view.findViewById(R.id.new_pass)
        confirmPassInput = view.findViewById(R.id.confirm_pass)
        savePassBtn = view.findViewById(R.id.save_pass_btn)
        cancelPassBtn = view.findViewById(R.id.cancel_pass_btn)

        savePassBtn.setOnClickListener {
            val oldPass = oldPassInput.text.toString()
            val newPass = newPassInput.text.toString()
            val confirmPass = confirmPassInput.text.toString()

            // В реальности старый пароль проверяется на сервере!
            // Пока для теста берем сохраненный в SharedPreferences
            val savedPassword = prefs.getString("user_password", "12345678")

            when {
                oldPass != savedPassword -> {
                    oldPassInput.error = "Неверный старый пароль"
                }
                newPass.length < 8 -> {
                    newPassInput.error = "Пароль должен быть не менее 8 символов"
                }
                newPass != confirmPass -> {
                    confirmPassInput.error = "Пароли не совпадают"
                }
                else -> {
                    prefs.edit().putString("user_password", newPass).apply()

                    oldPassInput.text?.clear()
                    newPassInput.text?.clear()
                    confirmPassInput.text?.clear()
                    changePass.toggleExpand(settingsChangePass, arrowChangePass, accountRoot)
                    view.showSnackbar("Пароль успешно изменен")
                }
            }
        }

        cancelPassBtn.setOnClickListener {
            oldPassInput.text?.clear()
            newPassInput.text?.clear()
            confirmPassInput.text?.clear()
            changePass.toggleExpand(settingsChangePass, arrowChangePass, accountRoot)
        }


        logoutBtn = view.findViewById(R.id.logout_btn)
        logoutBtn.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Выход")
                .setMessage("Вы уверены, что хотите выйти из аккаунта?")
                .setNegativeButton("Отмена") { dialog, _ -> dialog.dismiss() }
                .setPositiveButton("Выйти") { _, _ ->
                    prefs.edit()
                        .putBoolean("is_logged_in", false)
                        .putBoolean("show_mode_card", true)
                        .apply()

                    val navController = findNavController()
                    navController.navigate(R.id.action_fragment_account_to_fragment_login)
                }
                .show()
        }

        backBtn = view.findViewById(R.id.back_btn)
        backBtn.setOnClickListener { findNavController().navigateUp() }
    }
}