package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sprint 5: Sound-Definitionen, Haptik-Muster, Rate-Limit,
 * Countdown-Logik und Feedback-Einstellungen (reine Logik).
 */
class SoundTest {

    @Test
    fun `Alle 12 Effekte haben eigenen Sound`() {
        assertEquals(CATCH_EFFECT_EMOJIS.size, CATCH_EFFECT_SOUNDS.size)
        assertEquals(12, CATCH_EFFECT_SOUNDS.size)
        // Jeder Effekt klingt anders (keine doppelte Definition).
        val signatures = CATCH_EFFECT_SOUNDS.map { def ->
            def.notes.map {
                listOf(
                    it.freqHz, it.startSeconds, it.durationSeconds,
                    it.waveform.ordinal.toDouble(), it.freqEndHz
                )
            }
        }
        assertEquals(signatures.size, signatures.toSet().size)
        // Namen passen zu den Effekt-Namen.
        CATCH_EFFECT_SOUNDS.forEachIndexed { index, def ->
            assertEquals(CATCH_EFFECT_NAMES[index], def.name)
            assertEquals(def, catchEffectSound(index))
        }
        // Index wird sicher begrenzt statt zu crashen.
        assertEquals(CATCH_EFFECT_SOUNDS.first(), catchEffectSound(-5))
        assertEquals(CATCH_EFFECT_SOUNDS.last(), catchEffectSound(99))
    }

    @Test
    fun `Frequenzen Dauern und Lautstaerken im sinnvollen Bereich`() {
        val all = CATCH_EFFECT_SOUNDS + EVENT_SOUNDS.values
        assertEquals(SoundId.entries.size, EVENT_SOUNDS.size)
        all.forEach { def ->
            assertTrue("${def.name}: Noten vorhanden", def.notes.isNotEmpty())
            assertTrue(
                "${def.name}: Dauer ${def.durationSeconds}",
                def.durationSeconds in 0.03..1.6
            )
            assertTrue(
                "${def.name}: Rate-Limit",
                def.minIntervalSeconds in 0.05..1.0
            )
            def.notes.forEach { note ->
                assertTrue(
                    "${def.name}: Frequenz ${note.freqHz}",
                    note.freqHz in 30.0..3000.0
                )
                assertTrue(
                    "${def.name}: Zielfrequenz ${note.freqEndHz}",
                    note.freqEndHz in 30.0..3000.0
                )
                assertTrue(note.startSeconds >= 0.0)
                assertTrue(note.durationSeconds in 0.02..1.0)
                assertTrue(
                    "${def.name}: Lautstärke ${note.volume}",
                    note.volume in 0.05..0.95
                )
            }
            // Keine Note startet nach dem Sound-Ende.
            assertTrue(def.notes.all { it.startSeconds < def.durationSeconds })
        }
    }

    @Test
    fun `Signatur-Sounds passen zu den Effekten`() {
        // 💣 (Index 11): tiefer Boom + Rauschen.
        val bomb = catchEffectSound(11)
        assertTrue(bomb.notes.any { it.waveform == Waveform.NOISE })
        assertTrue(bomb.notes.any { it.freqEndHz < 60.0 })
        // 😍/💖 (10/2): warme Töne, kein Rauschen, steigt.
        listOf(2, 10).forEach { index ->
            val def = catchEffectSound(index)
            assertTrue(def.notes.none { it.waveform == Waveform.NOISE })
            val first = def.notes.minOf { it.freqHz }
            val last = def.notes.maxOf { it.freqHz }
            assertTrue("Herzen steigen", last > first)
        }
        // 🫧 (3): Blubber steigt per Glissando.
        assertTrue(
            catchEffectSound(3).notes.all { it.freqEndHz > it.freqHz }
        )
        // ❄️ (6): helle Glöckchen.
        assertTrue(catchEffectSound(6).notes.all { it.freqHz > 1200.0 })
        // 🔥 (5): Rauschen.
        assertTrue(
            catchEffectSound(5).notes.count {
                it.waveform == Waveform.NOISE
            } >= 3
        )
        // Explosion lauter/tiefer als Weitergabe-Piep.
        val boom = eventSound(SoundId.BOMB_EXPLODE)
        val pass = eventSound(SoundId.BOMB_PASS)
        assertTrue(boom.notes.minOf { it.freqEndHz } < 60.0)
        assertTrue(pass.notes.all { it.freqHz > 900.0 })
        // Ticken ist leise (nicht nervig).
        assertTrue(
            eventSound(SoundId.BOMB_TICK).notes.all { it.volume <= 0.2 }
        )
        assertTrue(
            eventSound(SoundId.TIME_TICK).notes.all { it.volume <= 0.2 }
        )
    }

    @Test
    fun `Rate-Limit verhindert Sound-Brei`() {
        val limiter = SoundRateLimiter()
        assertTrue(limiter.tryAcquire("a", 0.25, 1000))
        assertFalse(limiter.tryAcquire("a", 0.25, 1100))
        assertFalse(limiter.tryAcquire("a", 0.25, 1249))
        assertTrue(limiter.tryAcquire("a", 0.25, 1250))
        // Anderer Sound ist unabhängig.
        assertTrue(limiter.tryAcquire("b", 0.25, 1100))
        // Reset gibt alles frei.
        limiter.reset()
        assertTrue(limiter.tryAcquire("a", 0.25, 1100))
    }

    @Test
    fun `Haptik-Muster sind gueltig`() {
        assertTrue(Haptics.ALL.size >= 8)
        Haptics.ALL.forEach { pattern ->
            assertTrue(pattern.timingsMs.isNotEmpty())
            assertTrue(pattern.timingsMs.all { it in 0..500 })
            assertTrue(pattern.strength in 0.05..1.0)
            // Mindestens eine echte Vibration (ungerader Index).
            assertTrue(
                pattern.timingsMs.filterIndexed { i, _ -> i % 2 == 1 }
                    .any { it >= 20 }
            )
        }
        // Selbst gefangen stärker als selbst gefangen haben,
        // Explosion am längsten.
        assertTrue(Haptics.CAUGHT_SELF.strength > Haptics.CAUGHT_OTHER.strength)
        val explosionMs = Haptics.EXPLOSION.timingsMs.sum()
        assertTrue(Haptics.ALL.all { it.timingsMs.sum() <= explosionMs })
    }

    @Test
    fun `Countdown Anzeige und Schritte`() {
        assertEquals(
            "Bereit machen …",
            RoundCountdown.label(RoundCountdown.TOTAL_SECONDS)
        )
        assertEquals("3", RoundCountdown.label(3.0))
        assertEquals("3", RoundCountdown.label(2.01))
        assertEquals("2", RoundCountdown.label(2.0))
        assertEquals("2", RoundCountdown.label(1.5))
        assertEquals("1", RoundCountdown.label(1.0))
        assertEquals("1", RoundCountdown.label(0.01))
        assertEquals("Los!", RoundCountdown.label(0.0))
        assertEquals("Los!", RoundCountdown.label(-0.5))

        assertEquals(listOf(2), RoundCountdown.crossedSteps(2.5, 1.9))
        assertEquals(listOf(2, 1), RoundCountdown.crossedSteps(3.0, 0.9))
        assertEquals(listOf(0), RoundCountdown.crossedSteps(0.9, -0.1))
        assertEquals(
            listOf(2, 1, 0), RoundCountdown.crossedSteps(3.0, -0.1)
        )
        assertTrue(RoundCountdown.crossedSteps(1.5, 1.4).isEmpty())
        assertTrue(RoundCountdown.crossedSteps(1.0, 2.0).isEmpty())

        // Advance zählt herunter, Los!-Anzeige endet bei -0,6.
        assertEquals(2.5, RoundCountdown.advance(3.0, 0.5), 1e-9)
        assertEquals(-0.6, RoundCountdown.advance(0.1, 5.0), 1e-9)
        assertTrue(RoundCountdown.isShowing(-0.59))
        assertFalse(RoundCountdown.isShowing(-0.6))
        assertEquals(3, RoundCountdown.wholeSeconds(2.2))
        assertEquals(0, RoundCountdown.wholeSeconds(-1.0))
    }

    @Test
    fun `Feedback-Einstellungen Default an und kopierbar`() {
        val defaults = FeedbackSettings()
        assertTrue(defaults.soundEnabled)
        assertTrue(defaults.vibrationEnabled)
        val muted = defaults.copy(soundEnabled = false)
        assertFalse(muted.soundEnabled)
        assertTrue(muted.vibrationEnabled)
    }
}
