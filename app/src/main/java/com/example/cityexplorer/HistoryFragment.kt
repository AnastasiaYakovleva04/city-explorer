package com.example.cityexplorer

import android.graphics.Color
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cityexplorer.database.AppDatabase
import com.example.cityexplorer.database.WalksHistory
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HistoryFragment : Fragment() {

    private lateinit var history: RecyclerView
    private lateinit var emptyState: View
    private lateinit var allWalks: TextView

    private lateinit var totalSections: TextView
    private lateinit var totalWalks: TextView
    private lateinit var totalXp: TextView
    private lateinit var chart: BarChart

    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_history, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        history = view.findViewById(R.id.history)
        emptyState = view.findViewById(R.id.empty_state)
        allWalks = view.findViewById(R.id.all_walks)

        totalSections = view.findViewById(R.id.total_sections)
        totalWalks = view.findViewById(R.id.total_walks)
        totalXp = view.findViewById(R.id.total_xp)
        chart = view.findViewById(R.id.chart)

        allWalks.setOnClickListener {
            findNavController().navigate(R.id.action_fragment_history_to_fragment_all_walks)
        }

        history.layoutManager = LinearLayoutManager(requireContext())

        val db = AppDatabase.getDatabase(requireContext())
        val dao = db.walksHistoryDao()

        viewLifecycleOwner.lifecycleScope.launch {
            val allSections = dao.getAllWalks().first()

            if (allSections.isEmpty()) {
                emptyState.isVisible = true
                history.isVisible = false
                totalSections.text = "0"
                totalWalks.text = "0"
                totalXp.text = "0 XP"
                setupChart(emptyMap())
            } else {
                emptyState.isVisible = false
                history.isVisible = true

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
                    findNavController().navigate(R.id.action_fragment_history_to_fragment_walk_details, bundle)
                }
                history.adapter = adapter

                totalSections.text = allSections.size.toString()
                totalWalks.text = groupedByDay.size.toString()
                totalXp.text = "${allSections.size * 10} XP"

                setupChart(groupedByDay)
            }
        }
    }

    private fun setupChart(groupedByDay: Map<String, List<WalksHistory>>) {
        val daysList = ArrayList<String>()
        val dayValues = IntArray(7) { 0 }

        val calendar = Calendar.getInstance()
        val formatterDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val formatterLabel = SimpleDateFormat("dd.MM", Locale.getDefault())

        calendar.add(Calendar.DAY_OF_YEAR, -6)
        for (i in 0 until 7) {
            val dateStr = formatterDate.format(calendar.time)
            val label = formatterLabel.format(calendar.time)
            daysList.add(label)

            val sections = groupedByDay[dateStr]
            if (sections != null) {
                dayValues[i] = sections.size
            }

            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        val entries = ArrayList<BarEntry>()
        for (i in 0 until 7) {
            entries.add(BarEntry(i.toFloat(), dayValues[i].toFloat()))
        }

        val dataSet = BarDataSet(entries, "")
        dataSet.color = ContextCompat.getColor(requireContext(), R.color.mint)
        dataSet.setHighLightColor(ContextCompat.getColor(requireContext(), R.color.green_primary))
        dataSet.setDrawValues(false)

        val barData = BarData(dataSet)
        barData.barWidth = 0.5f
        chart.data = barData

        val xAxis = chart.xAxis
        xAxis.valueFormatter = IndexAxisValueFormatter(daysList)
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.granularity = 1f
        xAxis.textColor = ContextCompat.getColor(requireContext(), R.color.gray)

        chart.axisRight.isEnabled = false
        chart.legend.isEnabled = false
        chart.description.isEnabled = false

        chart.axisLeft.axisMinimum = 0f
        chart.axisLeft.textColor = ContextCompat.getColor(requireContext(), R.color.gray)
        chart.axisLeft.setDrawGridLines(true)
        chart.axisLeft.gridColor = ContextCompat.getColor(requireContext(), R.color.mint_light)

        chart.setScaleEnabled(false)
        chart.setPinchZoom(false)
        chart.setHighlightPerTapEnabled(true)
        chart.animateY(300)

        chart.setOnChartValueSelectedListener(object : com.github.mikephil.charting.listener.OnChartValueSelectedListener {
            override fun onValueSelected(e: com.github.mikephil.charting.data.Entry?, h: com.github.mikephil.charting.highlight.Highlight?) {
                if (e != null) {
                    val index = e.x.toInt()
                    val value = e.y.toInt()
                    val day = daysList.getOrNull(index) ?: ""
                    android.widget.Toast.makeText(requireContext(), "$day: $value секций", android.widget.Toast.LENGTH_SHORT).show()
                }
            }

            override fun onNothingSelected() {}
        })

        chart.invalidate()
    }
}