package com.github.shaeusler15.wuselfang.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.util.Base64
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.github.shaeusler15.wuselfang.core.FeedbackSettings
import com.github.shaeusler15.wuselfang.core.GameEvent
import com.github.shaeusler15.wuselfang.core.HapticPattern
import com.github.shaeusler15.wuselfang.core.Haptics
import com.github.shaeusler15.wuselfang.core.SoundDef
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.RealKidClips
import com.github.shaeusler15.wuselfang.core.SoundPack
import com.github.shaeusler15.wuselfang.core.SoundRateLimiter
import com.github.shaeusler15.wuselfang.core.Vowel
import com.github.shaeusler15.wuselfang.core.realKidCatchClip
import com.github.shaeusler15.wuselfang.core.realKidClipFor
import com.github.shaeusler15.wuselfang.core.Waveform
import com.github.shaeusler15.wuselfang.core.catchEffectSound
import com.github.shaeusler15.wuselfang.core.eventSound
import com.github.shaeusler15.wuselfang.core.powerUpSoundId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Spielt die synthetisierten Sounds (core/Sounds.kt) per AudioTrack
 * und Vibrationsmuster per Vibrator. Keine Audio-Dateien, keine
 * Dependencies.
 *
 * Regeln:
 * - Schalter wirken sofort ([settings] austauschen).
 * - Kein Sound/Vibration, wenn die App im Hintergrund ist
 *   ([foreground] = false stoppt auch laufende Sounds).
 * - Rate-Limit pro Sound, höchstens [MAX_CONCURRENT] Sounds
 *   gleichzeitig, jeder AudioTrack wird nach dem Abspielen
 *   freigegeben (keine Leaks, keine Crashes bei Wiederholungen).
 * - Fremde Ereignisse (Bot fängt Bot) nur leise, eigene voll.
 */
class FeedbackPlayer(private val context: Context) {

    @Volatile
    var settings: FeedbackSettings = FeedbackSettings()

    @Volatile
    var foreground: Boolean = true
        set(value) {
            field = value
            if (!value) stopAll()
        }

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(
                Context.VIBRATOR_MANAGER_SERVICE
            ) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Exception) {
        null
    }

    private val rateLimiter = SoundRateLimiter()
    private val pcmCache = HashMap<String, ShortArray>()
    private val activeTracks = mutableListOf<AudioTrack>()
    private val lock = Any()

    // ---------- Sounds ----------

    /** Ereignis-Sound abspielen; [volumeScale] 1 = voll, < 1 = leiser. */
    fun play(id: SoundId, volumeScale: Double = 1.0) {
        val pack = settings.soundPack
        if (pack == SoundPack.REAL_KIDS) {
            realKidClipFor(id)?.let { clip ->
                if (playClip(clip, volumeScale)) return
            }
        }
        playDef(
            "event:${pack.name}:${id.name}",
            eventSound(id, pack), volumeScale
        )
    }

    /** Signatur-Sound eines Fang-Effekts abspielen. */
    fun playCatchEffect(emojiIndex: Int, volumeScale: Double = 1.0) {
        val pack = settings.soundPack
        if (pack == SoundPack.REAL_KIDS &&
            playClip(realKidCatchClip(emojiIndex), volumeScale)
        ) {
            return
        }
        playDef(
            "effect:${pack.name}:$emojiIndex",
            catchEffectSound(emojiIndex, pack),
            volumeScale
        )
    }

    /**
     * Vorschau eines Soundpakets (Einstellungen, v0.13.0):
     * Jubel + Kichern im gewählten Paket, egal was gerade
     * eingestellt ist. Rate-Limit wird umgangen, damit man
     * Pakete direkt hintereinander vergleichen kann.
     */
    fun playPackPreview(pack: SoundPack) {
        if (!settings.soundEnabled || !foreground) return
        rateLimiter.reset()
        val previous = settings
        settings = previous.copy(soundPack = pack)
        try {
            play(SoundId.CHEER)
            play(SoundId.GIGGLE)
        } finally {
            settings = previous
        }
    }

    // ---------- Echte Kinder-Clips (CC0, SoundPool) ----------

    private var soundPool: SoundPool? = null
    private val clipIds = HashMap<String, Int>()
    private val clipReady = HashSet<String>()

    /**
     * Echten Clip abspielen; false = noch nicht geladen
     * oder Fehler, dann spielt die Synthese als Ersatz.
     * Clips werden einmalig aus Base64 in den Cache
     * geschrieben und per SoundPool geladen.
     */
    private fun playClip(name: String, volumeScale: Double): Boolean {
        if (!settings.soundEnabled || !foreground) return true
        if (volumeScale <= 0.01) return true
        val nowMs = System.currentTimeMillis()
        synchronized(lock) {
            if (!rateLimiter.tryAcquire("clip:$name", 0.45, nowMs)) {
                return true
            }
        }
        return try {
            val pool = ensureSoundPool()
            val id = synchronized(lock) { clipIds[name] }
            val ready = synchronized(lock) { name in clipReady }
            if (id == null || !ready) {
                loadClip(pool, name)
                false
            } else {
                val volume =
                    (MASTER_VOLUME * volumeScale.coerceIn(0.0, 1.0))
                        .toFloat()
                pool.play(id, volume, volume, 1, 0, 1.0f) != 0
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun ensureSoundPool(): SoundPool {
        soundPool?.let { return it }
        val pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(
                        AudioAttributes.CONTENT_TYPE_SONIFICATION
                    )
                    .build()
            )
            .build()
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(lock) {
                    clipIds.entries.firstOrNull {
                        it.value == sampleId
                    }?.let { clipReady += it.key }
                }
            }
        }
        soundPool = pool
        return pool
    }

    private fun loadClip(pool: SoundPool, name: String) {
        val base64 = RealKidClips.CLIPS[name] ?: return
        synchronized(lock) {
            if (clipIds.containsKey(name)) return
            clipIds[name] = -1
        }
        Thread {
            try {
                val file = java.io.File(context.cacheDir, "$name.ogg")
                if (!file.exists() || file.length() == 0L) {
                    file.writeBytes(Base64.decode(base64, Base64.DEFAULT))
                }
                val id = pool.load(file.absolutePath, 1)
                synchronized(lock) { clipIds[name] = id }
            } catch (e: Exception) {
                synchronized(lock) { clipIds.remove(name) }
            }
        }.apply { isDaemon = true }.start()
    }

    private fun playDef(key: String, def: SoundDef, volumeScale: Double) {
        if (!settings.soundEnabled || !foreground) return
        if (volumeScale <= 0.01) return
        val nowMs = System.currentTimeMillis()
        synchronized(lock) {
            if (!rateLimiter.tryAcquire(key, def.minIntervalSeconds, nowMs)) {
                return
            }
            if (activeTracks.size >= MAX_CONCURRENT) return
        }
        val pcm = synchronized(lock) {
            pcmCache.getOrPut(key) { renderPcm(def) }
        }
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
            track.write(pcm, 0, pcm.size)
            track.setVolume(
                (MASTER_VOLUME * volumeScale.coerceIn(0.0, 1.0)).toFloat()
            )
            val playing = track
            synchronized(lock) { activeTracks += playing }
            playing.setNotificationMarkerPosition(pcm.size)
            playing.setPlaybackPositionUpdateListener(
                object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(track: AudioTrack?) {
                        releaseTrack(playing)
                    }

                    override fun onPeriodicNotification(track: AudioTrack?) = Unit
                }
            )
            playing.play()
            // Sicherheitsnetz: falls der Marker nie kommt, trotzdem
            // freigeben (kurzer Daemon-Thread pro Sound, max. 6 parallel).
            Thread {
                try {
                    Thread.sleep(
                        (def.durationSeconds * 1000).toLong() + 400
                    )
                } catch (e: InterruptedException) {
                    // egal, dann eben jetzt freigeben
                }
                releaseTrack(playing)
            }.apply { isDaemon = true }.start()
        } catch (e: Exception) {
            // Audio darf nie das Spiel crashen (z. B. kein Ausgabegerät).
            track?.let { releaseTrack(it) }
        }
    }

    private fun releaseTrack(track: AudioTrack) {
        val removed = synchronized(lock) { activeTracks.remove(track) }
        if (!removed) return
        try {
            track.stop()
        } catch (e: Exception) {
            // schon gestoppt – egal
        }
        try {
            track.release()
        } catch (e: Exception) {
            // egal
        }
    }

    /** Alle laufenden Sounds sofort stoppen (App geht in Hintergrund). */
    fun stopAll() {
        try {
            soundPool?.autoPause()
        } catch (e: Exception) {
            // egal
        }
        val tracks = synchronized(lock) {
            val copy = activeTracks.toList()
            activeTracks.clear()
            copy
        }
        tracks.forEach { track ->
            try {
                track.stop()
            } catch (e: Exception) {
                // egal
            }
            try {
                track.release()
            } catch (e: Exception) {
                // egal
            }
        }
    }

    // ---------- Haptik ----------

    fun vibrate(pattern: HapticPattern) {
        if (!settings.vibrationEnabled || !foreground) return
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            val amplitudes = pattern.timingsMs.mapIndexed { index, _ ->
                if (index % 2 == 0) {
                    0
                } else {
                    (pattern.strength.coerceIn(0.05, 1.0) * 255).toInt()
                        .coerceIn(1, 255)
                }
            }.toIntArray()
            vib.vibrate(
                VibrationEffect.createWaveform(pattern.timingsMs, amplitudes, -1)
            )
        } catch (e: Exception) {
            // Haptik darf nie crashen.
        }
    }

    // ---------- Spiel-Ereignisse ----------

    /**
     * Sound + Haptik zu einem Spiel-Ereignis, aus Sicht von [ownId].
     * [actorEffectIndex] = Fang-Effekt des Akteurs (Fänger/Klauender/
     * Weitergebender/Befreier). Eigene Ereignisse voll, fremde leise
     * und ohne Vibration.
     */
    fun onGameEvent(event: GameEvent, ownId: Int, actorEffectIndex: Int) {
        when (event) {
            is GameEvent.Caught -> {
                val own = event.catcherId == ownId || event.caughtId == ownId
                if (event.frozen) {
                    // Versteinern: eigener weicher Stein-Sound
                    // statt Fang-Effekt (Simon, v0.18.4).
                    play(SoundId.FROZEN, if (own) 1.0 else 0.4)
                    when {
                        event.caughtId == ownId ->
                            vibrate(Haptics.FROZEN)
                        event.catcherId == ownId ->
                            vibrate(Haptics.CAUGHT_OTHER)
                    }
                } else {
                    playCatchEffect(
                        actorEffectIndex, if (own) 1.0 else 0.35
                    )
                    when {
                        event.caughtId == ownId ->
                            vibrate(Haptics.CAUGHT_SELF)
                        event.catcherId == ownId ->
                            vibrate(Haptics.CAUGHT_OTHER)
                    }
                }
            }

            is GameEvent.Freed -> {
                val own = event.rescuerId == ownId || event.freedId == ownId
                play(SoundId.FREED, if (own) 1.0 else 0.35)
                if (own) vibrate(Haptics.FREED)
            }

            is GameEvent.CrownStolen -> {
                val own = event.thiefId == ownId || event.victimId == ownId
                play(SoundId.CROWN, if (own) 1.0 else 0.4)
                if (own) vibrate(Haptics.CROWN)
            }

            is GameEvent.BombPassed -> {
                val own = event.fromId == ownId || event.toId == ownId
                play(SoundId.BOMB_PASS, if (own) 1.0 else 0.35)
                if (own) vibrate(Haptics.BOMB)
            }

            is GameEvent.BombExploded -> {
                val own = event.playerId == ownId
                play(SoundId.BOMB_EXPLODE, if (own) 1.0 else 0.55)
                if (own) vibrate(Haptics.EXPLOSION)
            }

            is GameEvent.PowerUpCollected -> {
                // Eigener Stern voll (Sound + Haptik), fremder nur
                // leise – sonst vibriert es bei jedem Bot-Stern.
                val own = event.playerId == ownId
                play(powerUpSoundId(event.kind), if (own) 1.0 else 0.35)
                if (own) vibrate(Haptics.POWERUP)
            }

            is GameEvent.ShieldBlocked -> {
                // Abpraller: Opfer und Angreifer spüren ihn, alle
                // anderen hören ihn nur leise.
                val own = event.attackerId == ownId ||
                    event.victimId == ownId
                play(SoundId.SHIELD_BLOCK, if (own) 1.0 else 0.4)
                if (own) vibrate(Haptics.SHIELD_BLOCK)
            }

            is GameEvent.SnackEaten -> {
                // Eigenes Naschen ploppt voll + Mini-Haptik,
                // fremdes nur leise (viele Bots naschen sonst laut).
                val own = event.playerId == ownId
                play(SoundId.SNACK, if (own) 1.0 else 0.25)
                if (own) vibrate(Haptics.SNACK)
            }

            is GameEvent.TreatPickedUp -> {
                val own = event.playerId == ownId
                play(SoundId.TREAT, if (own) 1.0 else 0.45)
                if (own) vibrate(Haptics.TREAT)
            }

            is GameEvent.TreatDropped -> {
                val own = event.playerId == ownId
                play(SoundId.TREAT_DROP, if (own) 1.0 else 0.4)
                if (own) vibrate(Haptics.SHIELD_BLOCK)
            }

            GameEvent.RoundOver -> Unit
        }
    }

    companion object {
        private const val SAMPLE_RATE = 44100

        /** Moderate Gesamtlautstärke, nie schrill/laut. */
        private const val MASTER_VOLUME = 0.46
        private const val MAX_CONCURRENT = 4
    }
}

/**
 * Rendert eine Sound-Definition zu 16-Bit-PCM (mono). Weiche
 * Hüllkurve (Attack/Decay), Frequenz-Glissando, Rauschen wird je
 * nach Ziel-Frequenz geglättet (tief = Grollen, hoch = Zischen).
 * Deterministisch (fester Rausch-Seed), damit nichts flackert.
 */
internal fun renderPcm(def: SoundDef, sampleRate: Int = 44100): ShortArray {
    val totalSamples = ((def.durationSeconds + 0.05) * sampleRate)
        .toInt().coerceAtLeast(1)
    val mix = DoubleArray(totalSamples)
    var noiseState = 0x2F6E2B1L
    fun nextNoise(): Double {
        // Kleiner deterministischer Generator (xorshift).
        noiseState = noiseState xor (noiseState shl 13)
        noiseState = noiseState xor (noiseState ushr 7)
        noiseState = noiseState xor (noiseState shl 17)
        return ((noiseState % 20000L).toDouble() / 10000.0) - 1.0
    }

    def.notes.forEach { note ->
        val startSample = (note.startSeconds * sampleRate).toInt()
        val noteSamples = (note.durationSeconds * sampleRate).toInt()
            .coerceAtLeast(1)
        var phase = 0.0
        var smoothedNoise = 0.0
        for (i in 0 until noteSamples) {
            val index = startSample + i
            if (index !in mix.indices) break
            val t = i.toDouble() / noteSamples
            // Frequenz weich vom Start zum Ziel gleiten (logarithmisch).
            val freq = note.freqHz *
                exp(
                    kotlin.math.ln(note.freqEndHz / note.freqHz) * t
                )
            phase += 2.0 * PI * freq / sampleRate
            val raw = when (note.waveform) {
                Waveform.SINE -> sin(phase)
                Waveform.TRIANGLE -> {
                    val cycle = (phase / (2.0 * PI)) % 1.0
                    2.0 * abs(2.0 * cycle - 1.0) - 1.0
                }

                Waveform.VOICE -> {
                    // Formant-Synthese: harmonische Stimme
                    // (Grundton + Obertöne), deren Lautstärke
                    // an den Vokal-Formanten ansteigt. Klingt
                    // wie eine Kinderstimme statt Piepton.
                    val vowel = note.vowel ?: Vowel.A
                    var sum = 0.0
                    var norm = 0.0
                    for (harmonic in 1..10) {
                        val harmonicFreq = freq * harmonic
                        if (harmonicFreq > 4200.0) break
                        val rolloff = 1.0 / (harmonic * harmonic.toDouble().let { kotlin.math.sqrt(it) })
                        val formantGain =
                            formantWeight(harmonicFreq, vowel.formant1) +
                                0.7 * formantWeight(
                                    harmonicFreq, vowel.formant2
                                ) + 0.08
                        val weight = rolloff * formantGain
                        // Leichtes Vibrato macht es lebendig.
                        val vibrato = 1.0 + 0.008 * sin(
                            2.0 * PI * 5.5 * i / sampleRate
                        )
                        sum += weight * sin(phase * harmonic * vibrato)
                        norm += weight
                    }
                    if (norm > 0.0) sum / norm * 1.45 else 0.0
                }

                Waveform.NOISE -> {
                    // Glättung: tiefe Frequenz = dunkles Grollen,
                    // hohe = helles Zischen.
                    val alpha = (freq / (freq + 1800.0)).coerceIn(0.015, 0.65)
                    smoothedNoise += alpha * (nextNoise() - smoothedNoise)
                    smoothedNoise * 1.15
                }
            }
            // Hüllkurve (v0.16.1, Simon: weniger aggressiv):
            // 30 ms Raised-Cosine-Attack statt hartem Einsatz,
            // sanfteres Ausklingen + Release-Fade am Notenende,
            // damit nichts knallt oder scharf abreißt.
            val attackT = (i / (0.030 * sampleRate)).coerceAtMost(1.0)
            val attack = 0.5 - 0.5 * kotlin.math.cos(PI * attackT)
            val decay = exp(-2.1 * t)
            val release = if (t > 0.75) {
                val rt = (t - 0.75) / 0.25
                0.5 + 0.5 * kotlin.math.cos(PI * rt)
            } else {
                1.0
            }
            mix[index] += raw * note.volume * attack * decay * release
        }
    }

    // Warmer Tiefpass (v0.16.1): nimmt scharfe Höhen und
    // Transienten raus, alle Pakete klingen runder im Raum.
    var warm = 0.0
    for (i in mix.indices) {
        warm += 0.42 * (mix[i] - warm)
        mix[i] = warm
    }
    // Sanft begrenzen statt hart zu clippen.
    return ShortArray(totalSamples) { i ->
        val soft = mix[i] / (1.0 + abs(mix[i]))
        (soft * 0.82 * Short.MAX_VALUE).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}

/** Gauß-Gewicht um eine Formant-Frequenz (Stimmklang). */
private fun formantWeight(freq: Double, formant: Double): Double {
    val distance = (freq - formant) / (formant * 0.45)
    return exp(-distance * distance)
}
