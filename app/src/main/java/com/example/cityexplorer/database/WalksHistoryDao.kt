package com.example.cityexplorer

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.cityexplorer.database.WalksHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface WalksHistoryDao {

    @Query("SELECT * FROM walks_history ORDER BY passedDate DESC")
    fun getAllWalks(): Flow<List<WalksHistory>>

    @Insert
    suspend fun insertAll(walks: List<WalksHistory>)
}