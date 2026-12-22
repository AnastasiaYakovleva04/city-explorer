package com.example.cityexplorer.api

import com.google.gson.annotations.SerializedName

data class StreetSectionDto(
    @SerializedName("Id") val id: Long,
    @SerializedName("StreetId") val streetId: Long,
    @SerializedName("StartId") val startId: Long,
    @SerializedName("EndId") val endId: Long,
    @SerializedName("StartLongitude") val startLongitude: Double,
    @SerializedName("StartLatitude") val startLatitude: Double,
    @SerializedName("EndLongitude") val endLongitude: Double,
    @SerializedName("EndLatitude") val endLatitude: Double,
    @SerializedName("IsWalked") val isWalked: Boolean
)
