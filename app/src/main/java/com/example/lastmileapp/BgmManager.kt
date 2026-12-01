package com.example.lastmileapp

import android.content.Context
import android.media.MediaPlayer

object BgmManager {
    private const val PREFS_NAME = "brainwalk_audio_prefs"
    private const val KEY_BGM_ENABLED = "bgm_enabled"

    private var mediaPlayer: MediaPlayer? = null
    private var currentTrackResName: String? = null
    private var isBattleMode: Boolean = false

    fun isEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BGM_ENABLED, true)
    }

    fun toggle(context: Context): Boolean {
        val next = !isEnabled(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BGM_ENABLED, next)
            .apply()
        if (next) {
            resume(context)
        } else {
            pause()
        }
        return next
    }

    fun setBattleMode(context: Context, battle: Boolean) {
        if (isBattleMode == battle && mediaPlayer?.isPlaying == true) return
        isBattleMode = battle
        if (isEnabled(context)) {
            playTrack(context, if (battle) "bgm_battle" else "bgm_field")
        }
    }

    fun resume(context: Context) {
        if (!isEnabled(context)) return
        val targetTrack = if (isBattleMode) "bgm_battle" else "bgm_field"
        if (mediaPlayer != null && currentTrackResName == targetTrack) {
            runCatching {
                if (mediaPlayer?.isPlaying == false) {
                    mediaPlayer?.start()
                }
            }
            return
        }
        playTrack(context, targetTrack)
    }

    private fun playTrack(context: Context, resName: String) {
        release()
        val appCtx = context.applicationContext
        val resId = appCtx.resources.getIdentifier(resName, "raw", appCtx.packageName)
        if (resId == 0) return

        runCatching {
            val mp = MediaPlayer.create(appCtx, resId) ?: return
            mp.isLooping = true
            mp.setVolume(0.45f, 0.45f)
            mp.start()
            mediaPlayer = mp
            currentTrackResName = resName
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
    }

    fun release() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        currentTrackResName = null
    }
}
