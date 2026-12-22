package com.example.cityexplorer.extensions

import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.transition.TransitionManager
import com.example.cityexplorer.R
import com.google.android.material.snackbar.Snackbar

fun View.showSnackbar(message: String) {
    val snackbar = Snackbar.make(this, message, Snackbar.LENGTH_SHORT)
    snackbar.setBackgroundTint(ContextCompat.getColor(this.context, R.color.mint))
    snackbar.setTextColor(ContextCompat.getColor(this.context, R.color.black))
    snackbar.show()
}
fun LinearLayout.toggleExpand(settingsView: View, arrow: ImageView, rootView: ViewGroup) {
    val isExpanding = !settingsView.isVisible

    TransitionManager.beginDelayedTransition(rootView)

    settingsView.visibility = if (settingsView.isVisible) View.GONE else View.VISIBLE

    arrow.animate()
        .alpha(0f)
        .setDuration(150)
        .withEndAction {
            arrow.setImageResource(
                if (isExpanding) R.drawable.ic_expand_less else R.drawable.ic_expand_more
            )
            arrow.animate()
                .alpha(1f)
                .setDuration(150)
                .start()
        }
        .start()
}
