package com.lightgen.app

import android.app.Application
import com.lightgen.app.shell.ShizukuBridge

class LightGenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ShizukuBridge.init()
    }
}
