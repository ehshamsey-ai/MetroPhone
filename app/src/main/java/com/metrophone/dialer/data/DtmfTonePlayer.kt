package com.metrophone.dialer.data

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

class DtmfTonePlayer {
    private var generator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_DTMF, 65)
    } catch (e: Exception) {
        Log.w("DtmfTonePlayer", "ToneGenerator unavailable: ${e.message}")
        null
    }

    fun playDigit(digit: Char, durationMs: Int = 110) {
        val tone = when (digit) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        try {
            generator?.startTone(tone, durationMs)
        } catch (_: Exception) {
            // Audio stream might be temporarily restricted on some devices.
        }
    }

    fun release() {
        try {
            generator?.release()
        } catch (_: Exception) {
        }
        generator = null
    }
}
