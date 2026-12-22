package com.example.cityexplorer.api

import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface ApiService {
    @POST("api/map/sync")
    suspend fun syncMap(@Body request: MapRequestDto): MapResponseDto

    @GET("api/map/{cityId}")
    suspend fun downloadMap(@Path("cityId") cityId: Long): ResponseBody

    @GET("api/map/{cityId}/walked")
    suspend fun getWalked(
        @Path("cityId") cityId: Long,
        @Query("userId") userId: Int
    ): List<Long>
}