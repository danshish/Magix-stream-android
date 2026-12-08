package com.magix.stream

import android.app.Application
import androidx.media3.cast.Cast
import androidx.media3.common.util.UnstableApi

@UnstableApi
class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { Cast.getSingletonInstance(this).initialize() }
    }
}
