package com.orthodox.charity.payment

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.orthodox.charity.R

/** Preloads the short signal, played only after payment approval. */
internal class PaymentApprovalSound(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(1)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private var loaded = false
    private var requested = false
    private var played = false
    private var closed = false
    private var soundId = 0

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            synchronized(this) {
                if (!closed && status == 0) {
                    soundId = sampleId
                    loaded = true
                    playIfReady()
                }
            }
        }
        pool.load(context, R.raw.card_read, 1)
    }

    @Synchronized fun playOnce() {
        requested = true
        playIfReady()
    }

    private fun playIfReady() {
        if (!closed && requested && loaded && !played) {
            played = pool.play(soundId, 1f, 1f, 1, 0, 1f) != 0
        }
    }

    @Synchronized fun close() {
        if (!closed) {
            closed = true
            pool.release()
        }
    }
}
