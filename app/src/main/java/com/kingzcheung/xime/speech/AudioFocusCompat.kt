package com.kingzcheung.xime.speech

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.annotation.RequiresApi
import com.kingzcheung.xime.platform.AndroidPlatform

internal object AudioFocusCompat {
    /** The handle owns the exact listener/request and releases it once the last recording ends. */
    fun requestExclusive(manager: AudioManager): (() -> Unit)? {
        if (AndroidPlatform.audioFocusRequest) return Api26.request(manager)
        val listener = AudioManager.OnAudioFocusChangeListener { }
        @Suppress("DEPRECATION")
        val granted = manager.requestAudioFocus(listener, AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return if (granted) ({ @Suppress("DEPRECATION") manager.abandonAudioFocus(listener); Unit }) else null
    }

    @RequiresApi(26)
    private object Api26 {
        fun request(manager: AudioManager): (() -> Unit)? {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener { }.build()
            return if (manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
                ({ manager.abandonAudioFocusRequest(request); Unit }) else null
        }
    }
}
