package com.example.cityexplorer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class WalkHistoryItem(
    val city: String,
    val date: String,
    val xp: Int
)

class HistoryAdapter(
    private val items: List<WalkHistoryItem>,
    private val onItemClick: (WalkHistoryItem) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val city: TextView = view.findViewById(R.id.city)
        val date: TextView = view.findViewById(R.id.date)
        val xp: TextView = view.findViewById(R.id.xp)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_walk_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.city.text = item.city
        holder.date.text = item.date
        holder.xp.text = "+${item.xp} XP"

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = items.size
}