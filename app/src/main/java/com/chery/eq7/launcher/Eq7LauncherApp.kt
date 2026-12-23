package com.chery.eq7.launcher

import android.app.Application
import org.maplibre.android.MapLibre

class Eq7LauncherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { MapLibre.getInstance(this) }
    }
}
