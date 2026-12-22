package com.example.cityexplorer.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.cityexplorer.R
import com.example.cityexplorer.database.Achievement

class AchievementAdapter(private val achievements: List<Achievement>) : RecyclerView.Adapter<AchievementAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.icon)
        val title: TextView = view.findViewById(R.id.title)
        val desc: TextView = view.findViewById(R.id.desc)
        val check: ImageView = view.findViewById(R.id.check)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_achievement, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = achievements[position]
        holder.icon.setImageResource(item.iconRes)
        holder.title.text = item.title
        holder.desc.text = item.description

        if (item.isUnlocked) {
            holder.check.isVisible = true
            holder.icon.alpha = 1.0f
        } else {
            holder.check.isVisible = false
            holder.icon.alpha = 0.3f
        }
    }

    override fun getItemCount() = achievements.size
}