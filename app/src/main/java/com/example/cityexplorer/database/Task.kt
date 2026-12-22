package com.example.cityexplorer.database

data class Task(
    val title: String,
    val description: String,
    val rewardXp: Int,
    val progress: Int,
    val maxProgress: Int
)
