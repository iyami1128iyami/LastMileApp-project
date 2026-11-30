package com.example.lastmileapp

import android.content.Context
import android.media.MediaPlayer

object BgmManager {
    private const val PREF_NAME = "brainwalk_rpg_prefs"
    private const val KEY_BGM_ENABLED = "bgm_enabled"
    private val AUDIO_EXTS = listOf(".mp3", ".m4a", ".ogg", ".wav", ".aac", ".flac")

    private var mediaPlayer: MediaPlayer? = null
    private var currentAssetPath: String? = null

    fun isEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BGM_ENABLED, true)
    }

    fun toggle(context: Context): Boolean {
        val next = !isEnabled(context)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BGM_ENABLED, next)
            .apply()
        if (next) {
            startIfEnabled(context)
        } else {
            pause()
        }
        return next
    }

    private fun findBgmAssetPath(context: Context): String? {
        return runCatching {
            val bgmDirFiles = context.assets.list("bgm")?.sorted().orEmpty()
            val inDir = bgmDirFiles.firstOrNull { name ->
                AUDIO_EXTS.any { ext -> name.lowercase().endsWith(ext) }
            }
            if (inDir != null) return@runCatching "bgm/$inDir"

            val rootFiles = context.assets.list("")?.sorted().orEmpty()
            rootFiles.firstOrNull { name ->
                val lower = name.lowercase()
                lower.startsWith("bgm.") && AUDIO_EXTS.any { ext -> lower.endsWith(ext) }
            }
        }.getOrNull()
    }

    fun startIfEnabled(context: Context) {
        if (!isEnabled(context)) return
        val existing = mediaPlayer
        if (existing != null) {
            runCatching {
                if (!existing.isPlaying) existing.start()
            }
            return
        }

        val assetPath = findBgmAssetPath(context) ?: return
        runCatching {
            val afd = context.assets.openFd(assetPath)
            val mp = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                setVolume(0.45f, 0.45f)
                prepare()
                start()
            }
            mediaPlayer = mp
            currentAssetPath = assetPath
        }.onFailure {
            release()
        }
    }

    fun pause() {
        runCatching {
            mediaPlayer?.let { if (it.isPlaying) it.pause() }
        }
    }

    fun resume(context: Context) {
        if (isEnabled(context)) {
            startIfEnabled(context)
        }
    }

    fun release() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        currentAssetPath = null
    }
}
