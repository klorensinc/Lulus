package com.glairen.code

import android.app.Application
import java.io.File

class GlairenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val base = File(filesDir, "glairen")
        if (!base.exists()) base.mkdirs()
        ApiServer.start(this)
    }

    override fun onTerminate() {
        ApiServer.stop()
        super.onTerminate()
    }
}
