package com.mytvhome.launcher.ui

import android.view.View

/** Shared focus "pop" animation (spec section 11: visible focus + smooth animation). */
object FocusScaleHelper {
    fun attach(view: View) {
        view.setOnFocusChangeListener { v, hasFocus ->
            val scale = if (hasFocus) 1.08f else 1.0f
            v.animate().scaleX(scale).scaleY(scale).setDuration(140).start()
        }
    }
}
