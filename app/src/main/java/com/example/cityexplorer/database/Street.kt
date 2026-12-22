package com.example.cityexplorer.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "streets")
data class Street(
    @PrimaryKey val id: Long,
    val cityId: Long,
    val name: String = ""
)
