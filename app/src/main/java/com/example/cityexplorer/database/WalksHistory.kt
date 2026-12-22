package com.example.cityexplorer.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "walks_history")
data class WalksHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val idSection: Long,
    val passedDate: Long
)