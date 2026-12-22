package com.example.cityexplorer.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "street_sections")
data class StreetSection(
    @PrimaryKey val id: Long,
    val idStreet: Long,
    val geometry: String,
    val isPassed: Boolean,
    val isPrePassed: Boolean = false
)