package com.example.lastmileapp

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator

object SfxManager {
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<String, Int>()
    private var initialized = false

    private val toneGen: ToneGenerator? by lazy {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull()
    }

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val appCtx = context.applicationContext
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
        soundPool = sp

        val names = listOf(
            "sfx_coin",
            "sfx_attack",
            "sfx_victory",
            "sfx_gacha_tick",
            "sfx_gacha_ssr",
            "sfx_upgrade_tick",
            "sfx_upgrade_success",
            "sfx_upgrade_fail"
        )
        names.forEach { name ->
            val resId = appCtx.resources.getIdentifier(name, "raw", appCtx.packageName)
            if (resId != 0) {
                soundIds[name] = sp.load(appCtx, resId, 1)
            }
        }
    }

    private fun playRawOrTone(name: String, rate: Float = 1.0f, fallbackTone: Int, fallbackMs: Int) {
        val sp = soundPool
        val id = soundIds[name]
        if (sp != null && id != null && id != 0) {
            sp.play(id, 0.85f, 0.85f, 1, 0, rate)
        } else {
            runCatching { toneGen?.startTone(fallbackTone, fallbackMs) }
        }
    }

    fun playCoin() {
        playRawOrTone("sfx_coin", 1.0f, ToneGenerator.TONE_PROP_ACK, 120)
    }

    fun playAttack() {
        playRawOrTone("sfx_attack", 1.0f, ToneGenerator.TONE_DTMF_1, 90)
    }

    fun playVictory() {
        playRawOrTone("sfx_victory", 1.0f, ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 280)
    }

    fun playGachaTick(step: Int) {
        val rate = (0.85f + step * 0.04f).coerceIn(0.8f, 1.4f)
        playRawOrTone("sfx_gacha_tick", rate, ToneGenerator.TONE_PROP_BEEP, 55)
    }

    fun playGachaResult(rarity: String) {
        val rate = when (rarity) {
            "SSR" -> 1.15f
            "SR"  -> 1.0f
            else  -> 0.88f
        }
        playRawOrTone("sfx_gacha_ssr", rate, ToneGenerator.TONE_PROP_ACK, 240)
    }

    fun playUpgradeTick(step: Int) {
        val rate = (0.9f + step * 0.05f).coerceIn(0.85f, 1.4f)
        playRawOrTone("sfx_upgrade_tick", rate, ToneGenerator.TONE_DTMF_5, 65)
    }

    fun playUpgradeSuccess() {
        playRawOrTone("sfx_upgrade_success", 1.0f, ToneGenerator.TONE_PROP_ACK, 220)
    }

    fun playUpgradeFail() {
        playRawOrTone("sfx_upgrade_fail", 1.0f, ToneGenerator.TONE_PROP_NACK, 240)
    }
}
