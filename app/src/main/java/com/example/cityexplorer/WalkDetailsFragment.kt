package com.example.cityexplorer

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WalkDetailsFragment : Fragment() {

    private lateinit var backBtn: ImageView
    private lateinit var walkDate: TextView
    private lateinit var walkTime: TextView
    private lateinit var sectionsCount: TextView
    private lateinit var xpEarned: TextView
    private lateinit var cityName: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_walk_details, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        backBtn = view.findViewById(R.id.back_btn)
        walkDate = view.findViewById(R.id.walkDate)
        walkTime = view.findViewById(R.id.walkTime)
        sectionsCount = view.findViewById(R.id.sectionsCount)
        xpEarned = view.findViewById(R.id.xpEarned)
        cityName = view.findViewById(R.id.cityName)

        backBtn.setOnClickListener {
            findNavController().navigateUp()
        }

        // Получаем данные из аргументов (пока моковые)
        // В реальности сюда будут передаваться ID прогулки, а потом запрос из БД
        val dateText = arguments?.getString("walk_date") ?: "17.05.2025"
        val sections = arguments?.getInt("sections_count") ?: 8
        val xp = arguments?.getInt("xp") ?: 80

        walkDate.text = dateText
        walkTime.text = "Начало в 15:24 • Длительность: 1 ч 12 мин"
        sectionsCount.text = sections.toString()
        xpEarned.text = "+$xp XP"
        cityName.text = "Екатеринбург"
    }
}