package com.atomic.workbench.model

import android.graphics.drawable.Drawable
import android.hardware.display.VirtualDisplay

data class AppSession(
    val sessionId: String,
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    var virtualDisplay: VirtualDisplay? = null,
    var displayId: Int = -1,
    var width: Int = 1080,
    var height: Int = 1920
)
