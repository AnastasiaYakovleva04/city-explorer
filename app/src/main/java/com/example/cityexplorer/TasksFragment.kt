package com.example.cityexplorer

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cityexplorer.adapters.AchievementAdapter
import com.example.cityexplorer.adapters.TaskAdapter
import com.example.cityexplorer.database.Achievement
import com.example.cityexplorer.database.Task
class TasksFragment : Fragment() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        return inflater.inflate(R.layout.fragment_tasks, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTasks(view)
        setupAchievements(view)
    }

    private fun setupTasks(view: View) {
        val rvTasks = view.findViewById<RecyclerView>(R.id.tasks)
        rvTasks.layoutManager = LinearLayoutManager(requireContext())

        // Моковые данные
        val tasksList = listOf(
            Task("Пройти 5 новых улиц", "Откройте еще 5 улиц города", 100, 3, 5),
            Task("Прогуляться 3 дня подряд", "Возвращайтесь в приложение каждый день", 150, 1, 3),
            Task("Сделать 1 фото маршрута", "Запечатлите своё путешествие", 50, 0, 1)
        )

        rvTasks.adapter = TaskAdapter(tasksList)
    }

    private fun setupAchievements(view: View) {
        val rvAchievements = view.findViewById<RecyclerView>(R.id.achievements)

        rvAchievements.layoutManager = GridLayoutManager(requireContext(), 3)

        // Моковые данные
        val achievementsList = listOf(
            Achievement(R.drawable.ic_location_city, "Исследователь", "Откройте 10% карты", true),
            Achievement(R.drawable.ic_location_city, "Первые шаги", "Откройте 5 улиц", true),

            Achievement(R.drawable.ic_location_city, "Активный", "Пройдите 10 км", false),
            Achievement(R.drawable.ic_location_city, "Фотограф", "Сделайте 5 фото", false),
            Achievement(R.drawable.ic_location_city, "Звезда", "Получите 5 достижений", false),
            Achievement(R.drawable.ic_location_city, "Мостостроитель", "Пройдите 3 моста", false)
        )

        val sortedList = achievementsList.sortedByDescending { it.isUnlocked }

        rvAchievements.adapter = AchievementAdapter(sortedList)
    }
}