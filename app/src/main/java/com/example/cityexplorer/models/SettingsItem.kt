package com.example.cityexplorer.models

import androidx.annotation.DrawableRes

data class SettingsItem(
    @DrawableRes val iconRes: Int,
    val title: String,
    val actionId: String
)
