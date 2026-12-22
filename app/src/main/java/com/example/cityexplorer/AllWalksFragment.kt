package com.example.cityexplorer

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cityexplorer.database.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AllWalksFragment : Fragment() {

    private lateinit var backBtn: ImageView
    private lateinit var walksList: RecyclerView
    private lateinit var emptyState: View
    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_all_walks, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        backBtn = view.findViewById(R.id.back_btn)
        walksList = view.findViewById(R.id.all_walks_list)
        emptyState = view.findViewById(R.id.empty_state)

        backBtn.setOnClickListener {
            findNavController().navigateUp()
        }

        walksList.layoutManager = LinearLayoutManager(requireContext())

        val db = AppDatabase.getDatabase(requireContext())
        val dao = db.walksHistoryDao()

        viewLifecycleOwner.lifecycleScope.launch {
            val allSections = dao.getAllWalks().first()

            if (allSections.isEmpty()) {
                emptyState.isVisible = true
                walksList.isVisible = false
            } else {
                emptyState.isVisible = false
                walksList.isVisible = true

                val formatterDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                val formatterTime = SimpleDateFormat("HH:mm", Locale.getDefault())

                val groupedByDay = allSections.groupBy {
                    formatterDate.format(Date(it.passedDate))
                }

                val items = groupedByDay.map { (date, sections) ->
                    val xp = sections.size * 10
                    val firstTime = sections.minOf { it.passedDate }

                    WalkHistoryItem(
                        city = "Екатеринбург",
                        date = "$date, ${formatterTime.format(Date(firstTime))}",
                        xp = xp
                    )
                }.sortedByDescending { it.date }

                adapter = HistoryAdapter(items) { item ->
                    val bundle = Bundle().apply {
                        putString("walk_date", item.date)
                        putInt("xp", item.xp)
                    }
                    findNavController().navigate(R.id.action_fragment_all_walks_to_fragment_walk_details, bundle)
                }
                walksList.adapter = adapter
            }
        }
    }
}