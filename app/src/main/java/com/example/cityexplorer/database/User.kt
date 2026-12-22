package com.example.cityexplorer.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: Int = 1,
    val username: String,
    val email: String,
    val level: Int,
    val xp: Int
)
