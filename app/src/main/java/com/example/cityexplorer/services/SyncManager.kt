package com.example.cityexplorer.services

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.example.cityexplorer.api.ApiService
import com.example.cityexplorer.api.CityDto
import com.example.cityexplorer.api.CoordinateDto
import com.example.cityexplorer.api.MapRequestDto
import com.example.cityexplorer.api.RetrofitClient
import com.example.cityexplorer.api.RetrofitClient.apiService
import com.example.cityexplorer.api.StreetSectionDto
import com.example.cityexplorer.database.AppDatabase
import com.example.cityexplorer.database.City
import com.example.cityexplorer.database.Street
import com.example.cityexplorer.database.StreetSection
import com.example.cityexplorer.database.WalksHistory
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.zip.GZIPInputStream

object SyncManager {

    private val apiService: ApiService = RetrofitClient.apiService

    private val isSyncing = java.util.concurrent.atomic.AtomicBoolean(false)

    suspend fun sendMapRequest(context: Context): Boolean {
        if (!isSyncing.compareAndSet(false, true)) {
            Log.d("Sync", "Уже идёт синхронизация — пропускаем")
            return false
        }
        val db = AppDatabase.getDatabase(context)
        val trackPointDao = db.trackPointDao()
        val streetSectionDao = db.streetSectionDao()
        val cityDao = db.cityDao()

        try {
            val unsent = trackPointDao.getUnsentPoints().first()
            val prePassed = streetSectionDao.getPrePassedIds()

            if (unsent.isEmpty() && prePassed.isEmpty()) {
                Log.d("Sync", "Нет данных для отправки")
                return false
            }

            Log.d("Sync", "Отправка: coords=${unsent.size}, prePassed=${prePassed.size}")

            val cityId = cityDao.getCity().first()?.id ?: 0L
            val userId = db.userDao().getUser().first()?.id?.toInt() ?: 1

            val request = MapRequestDto(
                userId = userId,
                cityId = cityId,
                coordinates = unsent.map { CoordinateDto(it.latitude, it.longitude) },
                matchedSectionIds = prePassed
            )

            val response = apiService.syncMap(request)

            Log.d(
                "Sync",
                "Ответ: city=${response.city?.name}, walked=${response.walkedSectionIds?.size}"
            )

            trackPointDao.markAllSent()
            trackPointDao.deleteSentPoints()

            response.city?.let { city ->
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Установка карты: ${city.name}", Toast.LENGTH_SHORT)
                        .show()
                }
                saveCityAndMap(context, city)
            }

            response.walkedSectionIds?.let { ids ->
                streetSectionDao.clearPrePassed()
                streetSectionDao.markPassed(ids)
                streetSectionDao.markActive(ids)

                val now = System.currentTimeMillis()
                db.walksHistoryDao().insertAll(
                    ids.map { WalksHistory(idSection = it, passedDate = now) }
                )
            }

            return true
        } catch (e: Exception) {
            Log.e("Sync", "Ошибка sync: ${e.message}", e)
            withContext(Dispatchers.Main) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Офлайн/ошибка: ${e.message}", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        } finally {
            isSyncing.set(false)
        }
        return false
    }

    private suspend fun saveCityAndMap(context: Context, city: CityDto) {
        val db = AppDatabase.getDatabase(context)
        val streetDao = db.streetDao()
        val streetSectionDao = db.streetSectionDao()

        db.cityDao().saveCity(City(city.id, city.name))

        val body = apiService.downloadMap(city.id)
        val sections = parseCityMapGzip(body.bytes())

        val streets = sections.map { it.streetId }.distinct().map {
            Street(id = it, cityId = city.id, name = "")
        }
        streetDao.insertAll(streets)

        val streetSections = sections.map { dto ->
            val geometry =
                """{"type":"LineString","coordinates":[[${dto.startLongitude},${dto.startLatitude}],[${dto.endLongitude},${dto.endLatitude}]]}"""
            StreetSection(
                id = dto.id,
                idStreet = dto.streetId,
                geometry = geometry,
                isPassed = dto.isWalked,
                isPrePassed = false,
                startLat = dto.startLatitude,
                startLon = dto.startLongitude,
                endLat = dto.endLatitude,
                endLon = dto.endLongitude
            )
        }
        streetSectionDao.insertAll(streetSections)

        val userId = db.userDao().getUser().first()?.id?.toInt() ?: 1
        val walked = apiService.getWalked(city.id, userId)
        if (walked.isNotEmpty()) {
            streetSectionDao.markPassed(walked)
        }
    }

    private fun parseCityMapGzip(gzipBytes: ByteArray): List<StreetSectionDto> {
        val gzipStream = GZIPInputStream(gzipBytes.inputStream())
        val json = gzipStream.bufferedReader().use { it.readText() }
        val array = Gson().fromJson(json, Array<StreetSectionDto>::class.java)
        return array.toList()
    }
}