package com.example.cityexplorer.api

data class MapResponseDto(
    val mapUrl: String?,
    val city: CityDto?,
    val walkedSectionIds: List<Long>?
)
