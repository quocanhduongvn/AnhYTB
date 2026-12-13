package com.ytbmod.app.player

import android.media.AudioManager
import android.media.ToneGenerator

class BeepFeedback {
    private var toneGenerator: ToneGenerator? = null

    private fun ensureGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun playSeekTone(forward: Boolean) {
        runCatching {
            val gen = ensureGenerator() ?: return
            if (forward) {
                gen.startTone(ToneGenerator.TONE_PROP_BEEP, 55)
            } else {
                gen.startTone(ToneGenerator.TONE_PROP_ACK, 85)
            }
        }
    }

    fun release() {
        runCatching {
            toneGenerator?.release()
        }
        toneGenerator = null
    }
}
