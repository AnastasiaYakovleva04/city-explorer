package com.example.cityexplorer

import android.view.View
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar

fun View.showSnackbar(message: String) {
    val snackbar = Snackbar.make(this, message, Snackbar.LENGTH_SHORT)
    snackbar.setBackgroundTint(ContextCompat.getColor(this.context, R.color.mint))
    snackbar.setTextColor(ContextCompat.getColor(this.context, R.color.black))
    snackbar.show()
}
