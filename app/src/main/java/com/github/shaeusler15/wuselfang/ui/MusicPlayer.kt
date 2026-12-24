package com.github.shaeusler15.wuselfang.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.github.shaeusler15.wuselfang.core.MENU_MUSIC

/**
 * Leise Menü-Musik als Loop (v0.8.0): synthetisiert
 * (core/Sounds.kt MENU_MUSIC), keine Audiodatei.
 * Läuft nur im Menü und im Vordergrund, im Spiel aus.
 * Default dezent an, in den Einstellungen abschaltbar;
 * Sounds-aus schaltet sie mit ab.
 */
class MusicPlayer {

    private var track: AudioTrack? = null

    @Volatile
    var shouldPlay: Boolean = false
        set(value) {
            field = value
            if (value) start() else stop()
        }

    private fun start() {
        if (track != null) return
        try {
            val pcm = renderPcm(MENU_MUSIC, SAMPLE_RATE)
            val created = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(
                            AudioAttributes.CONTENT_TYPE_MUSIC
                        )
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            created.write(pcm, 0, pcm.size)
            created.setLoopPoints(0, pcm.size, -1)
            created.setVolume(VOLUME)
            track = created
            created.play()
        } catch (e: Exception) {
            // Musik darf nie die App crashen.
            stop()
        }
    }

    fun stop() {
        val current = track ?: return
        track = null
        try {
            current.stop()
        } catch (e: Exception) {
            // egal, wird gleich freigegeben
        }
        try {
            current.release()
        } catch (e: Exception) {
            // egal
        }
    }

    private companion object {
        const val SAMPLE_RATE = 44100
        /** Dezent leise unter allen Ereignis-Sounds. */
        const val VOLUME = 0.32f
    }
}
