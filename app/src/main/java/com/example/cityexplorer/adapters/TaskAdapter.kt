package com.example.cityexplorer.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.cityexplorer.R
import com.example.cityexplorer.database.Task

class TaskAdapter(private val tasks: List<Task>) : RecyclerView.Adapter<TaskAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.title)
        val desc: TextView = view.findViewById(R.id.desc)
        val reward: TextView = view.findViewById(R.id.reward)
        val progressBar: ProgressBar = view.findViewById(R.id.task)
        val progressText: TextView = view.findViewById(R.id.progress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val task = tasks[position]
        holder.title.text = task.title
        holder.desc.text = task.description
        holder.reward.text = "+${task.rewardXp} XP"

        holder.progressBar.max = task.maxProgress
        holder.progressBar.progress = task.progress
        holder.progressText.text = "${task.progress} / ${task.maxProgress}"
    }

    override fun getItemCount() = tasks.size
}