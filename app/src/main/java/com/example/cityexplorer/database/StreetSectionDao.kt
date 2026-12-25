package com.example.cityexplorer.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface StreetSectionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sections: List<StreetSection>)

    @Query("SELECT * FROM street_sections")
    suspend fun getAll(): List<StreetSection>

    @Query("SELECT id FROM street_sections WHERE isPassed = 1")
    suspend fun getPassedIds(): List<Long>

    @Query("SELECT * FROM street_sections WHERE isPassed = 1")
    suspend fun getPassedSections(): List<StreetSection>
    @Query("UPDATE street_sections SET isPassed = 1 WHERE id IN (:ids)")
    suspend fun markPassed(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM street_sections")
    suspend fun getTotalSections(): Int

    @Query("UPDATE street_sections SET isPrePassed = 1 WHERE id IN (:ids)")
    suspend fun markPrePassed(ids: List<Long>)

    @Query("UPDATE street_sections SET isPrePassed = 0")
    suspend fun clearPrePassed()

    @Query("SELECT id FROM street_sections WHERE isPrePassed = 1")
    suspend fun getPrePassedIds(): List<Long>

    @Query("""
    SELECT * FROM street_sections
    WHERE (startLat BETWEEN :minLat AND :maxLat AND startLon BETWEEN :minLon AND :maxLon)
       OR (endLat BETWEEN :minLat AND :maxLat AND endLon BETWEEN :minLon AND :maxLon)
""")
    suspend fun getSectionsInArea(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<StreetSection>

    @Query("UPDATE street_sections SET isActive = 1 WHERE id IN (:ids)")
    suspend fun markActive(ids: List<Long>)

    @Query("UPDATE street_sections SET isActive = 0")
    suspend fun clearActive()

    @Query("SELECT * FROM street_sections WHERE isActive = 1 OR isPrePassed = 1")
    suspend fun getActive(): List<StreetSection>
}