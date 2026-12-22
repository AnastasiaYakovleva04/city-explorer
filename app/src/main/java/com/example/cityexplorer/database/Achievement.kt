package com.example.cityexplorer.database

import androidx.annotation.DrawableRes

data class Achievement(
    @DrawableRes val iconRes: Int,
    val title: String,
    val description: String,
    val isUnlocked: Boolean
)
