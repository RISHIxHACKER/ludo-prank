package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads all game sound effects once into a single SoundPool at app startup.
 * Never allocates MediaPlayer or ToneGenerator during gameplay.
 */
class SoundManager(context: Context) {

    private val soundPool: SoundPool
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private val diceRollId: Int
    private val tokenStepId: Int
    private val captureId: Int
    private val homeId: Int
    private val winId: Int

    @Volatile
    var isSoundEnabled: Boolean = true

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build()

        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSoundIds.add(sampleId)
            }
        }

        diceRollId = soundPool.load(context, R.raw.snd_dice_roll, 1)
        tokenStepId = soundPool.load(context, R.raw.snd_token_step, 1)
        captureId = soundPool.load(context, R.raw.snd_capture, 1)
        homeId = soundPool.load(context, R.raw.snd_home, 1)
        winId = soundPool.load(context, R.raw.snd_win, 1)
    }

    fun playDiceRoll() = play(diceRollId, volume = 0.85f)

    fun playTokenStep() = play(tokenStepId, volume = 0.72f)

    fun playCapture() = play(captureId, volume = 0.90f)

    fun playHome() = play(homeId, volume = 0.90f)

    fun playWin() = play(winId, volume = 0.95f)

    private fun play(soundId: Int, volume: Float) {
        if (!isSoundEnabled || soundId == 0 || !loadedSoundIds.contains(soundId)) return
        soundPool.play(soundId, volume, volume, 1, 0, 1.0f)
    }
}
