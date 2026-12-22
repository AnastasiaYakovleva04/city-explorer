package com.example.cityexplorer.api

data class MapRequestDto(
    val userId: Int,
    val cityId: Long,
    val coordinates: List<CoordinateDto>,
    val matchedSectionIds: List<Long>
)
