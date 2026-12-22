package com.example.cityexplorer

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.navigation.fragment.findNavController
import com.google.android.material.card.MaterialCardView
import com.google.android.material.radiobutton.MaterialRadioButton

class ModeFragment : Fragment() {
    private lateinit var background: MaterialCardView
    private lateinit var radioBackground: MaterialRadioButton
    private lateinit var manual: MaterialCardView
    private lateinit var radioManual: MaterialRadioButton
    private lateinit var backBtn: ImageView
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_mode, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)

        background = view.findViewById(R.id.background)
        radioBackground = view.findViewById(R.id.radio_background)
        manual = view.findViewById(R.id.manual)
        radioManual = view.findViewById(R.id.radio_manual)
        backBtn = view.findViewById(R.id.back_btn)

        backBtn.setOnClickListener {
            findNavController().navigateUp()
        }

        val savedMode = prefs.getString("tracking_mode", "background")
        if (savedMode == "manual") {
            selectManual()
        } else {
            selectBackground()
        }

        background.setOnClickListener {
            selectBackground()
            prefs.edit().putString("tracking_mode", "background").apply()
        }

        manual.setOnClickListener {
            selectManual()
            prefs.edit().putString("tracking_mode", "manual").apply()
        }

        radioBackground.setOnClickListener { background.performClick() }
        radioManual.setOnClickListener { manual.performClick() }
    }

    private fun selectBackground() {
        radioBackground.isChecked = true
        radioManual.isChecked = false

        background.strokeColor = resources.getColor(R.color.green_primary, requireContext().theme)
        background.strokeWidth = 2
        manual.strokeColor = resources.getColor(R.color.mint_light, requireContext().theme)
        manual.strokeWidth = 1
    }

    private fun selectManual() {
        radioManual.isChecked = true
        radioBackground.isChecked = false

        manual.strokeColor = resources.getColor(R.color.green_primary, requireContext().theme)
        manual.strokeWidth = 2
        background.strokeColor = resources.getColor(R.color.mint_light, requireContext().theme)
        background.strokeWidth = 1
    }
}
