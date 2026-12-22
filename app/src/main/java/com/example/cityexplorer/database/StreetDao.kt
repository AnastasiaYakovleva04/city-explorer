package com.example.cityexplorer.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface StreetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(streets: List<Street>)

    @Query("SELECT * FROM streets WHERE cityId = :cityId")
    suspend fun getStreetsByCity(cityId: Long): List<Street>
}