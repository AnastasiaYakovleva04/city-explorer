package com.example.cityexplorer

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cityexplorer.database.City
import kotlinx.coroutines.flow.Flow

@Dao
interface CityDao {

    @Query("SELECT * FROM cities LIMIT 1")
    fun getCity(): Flow<City?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCity(city: City)
}