package com.example

import android.app.Application
import com.example.audio.HapticsManager
import com.example.audio.SoundManager

class LudoApplication : Application() {

    lateinit var soundManager: SoundManager
        private set

    lateinit var hapticsManager: HapticsManager
        private set

    override fun onCreate() {
        super.onCreate()
        // Preload all SoundPool effects strictly once at application startup
        soundManager = SoundManager(applicationContext)
        hapticsManager = HapticsManager(applicationContext)
    }
}
