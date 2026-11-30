package com.mytvhome.launcher.model

import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable,
    var hidden: Boolean = false,
    var sortIndex: Int = 0
)
