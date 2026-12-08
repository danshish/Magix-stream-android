package com.magix.stream

import android.app.Application
import androidx.media3.cast.Cast

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { Cast.getSingletonInstance(this).initialize() }
    }
}
