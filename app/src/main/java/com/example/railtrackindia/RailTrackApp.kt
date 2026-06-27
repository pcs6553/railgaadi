package com.example.railtrackindia

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.osmdroid.config.Configuration
import java.io.File

@HiltAndroidApp
class RailTrackApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Initialize osmdroid configuration
        Configuration.getInstance().apply {
            userAgentValue = packageName
            tileFileSystemCacheMaxBytes = 100 * 1024 * 1024L // 100 MB
            osmdroidBasePath = filesDir
            osmdroidTileCache = File(cacheDir, "osmdroid")
        }
    }
}
