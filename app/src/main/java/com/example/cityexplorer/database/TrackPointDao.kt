package com.example.cityexplorer.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cityexplorer.database.TrackPoint
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackPointDao {
    @Query("SELECT * FROM track_points WHERE isSent = 0 ORDER BY timestamp ASC")
    fun getUnsentPoints(): Flow<List<TrackPoint>>

    @Insert
    suspend fun insert(point: TrackPoint)

    @Query("UPDATE track_points SET isSent = 1")
    suspend fun markAllSent()

    @Query("DELETE FROM track_points WHERE isSent = 1")
    suspend fun deleteSentPoints()
}