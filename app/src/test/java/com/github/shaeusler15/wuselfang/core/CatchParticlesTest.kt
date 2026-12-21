package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fang-Effekt: Partikel-Logik und Emoji-Auswahl. */
class CatchParticlesTest {

    @Test
    fun `Ausserhalb der Dauer keine Partikel`() {
        CatchEffectStyle.entries.forEach { style ->
            assertTrue(catchParticles(style, -0.1).isEmpty())
            assertTrue(catchParticles(style, 1.0).isEmpty())
            assertTrue(catchParticles(style, 1.5).isEmpty())
            assertEquals(
                CATCH_EFFECT_PARTICLES,
                catchParticles(style, 0.5).size
            )
            assertEquals(6, catchParticles(style, 0.5, count = 6).size)
        }
    }

    @Test
    fun `Aufsteigen steigt nach oben`() {
        val early = catchParticles(CatchEffectStyle.RISE, 0.1)
        val late = catchParticles(CatchEffectStyle.RISE, 0.8)
        // y wächst nach unten: aufsteigende Emojis haben kleineres y.
        assertTrue(late.map { it.offset.y }.average() <
            early.map { it.offset.y }.average())
        assertTrue(late.all { it.offset.y < -1.0 })
    }

    @Test
    fun `Platzen breitet sich aus`() {
        fun avgDist(progress: Double) =
            catchParticles(CatchEffectStyle.BURST, progress)
                .map { it.offset.length }.average()

        assertTrue(avgDist(0.7) > avgDist(0.15) * 1.8)
    }

    @Test
    fun `Kreiseln dreht sich und steigt`() {
        val early = catchParticles(CatchEffectStyle.SPIRAL, 0.1)
        val late = catchParticles(CatchEffectStyle.SPIRAL, 0.8)
        // Positionen ändern sich deutlich (Rotation) und steigen.
        val moved = early.zip(late).count { (a, b) ->
            a.offset.distanceTo(b.offset) > 0.8
        }
        assertTrue(moved >= early.size / 2)
        assertTrue(late.map { it.offset.y }.average() <
            early.map { it.offset.y }.average())
    }

    @Test
    fun `Alpha blendet ein und aus`() {
        CatchEffectStyle.entries.forEach { style ->
            val start = catchParticles(style, 0.0).first().alpha
            val middle = catchParticles(style, 0.4).first().alpha
            val end = catchParticles(style, 0.97).first().alpha
            assertEquals(0.0, start, 0.001)
            assertTrue(middle > 0.9)
            assertTrue(end < 0.2)
            catchParticles(style, 0.5).forEach { particle ->
                assertTrue(particle.alpha in 0.0..1.0)
                assertTrue(particle.scale > 0.0)
            }
        }
    }

    @Test
    fun `Deterministisch gleiche Eingabe gleiches Bild`() {
        assertEquals(
            catchParticles(CatchEffectStyle.SPIRAL, 0.42),
            catchParticles(CatchEffectStyle.SPIRAL, 0.42)
        )
    }

    @Test
    fun `Emoji-Auswahl enthaelt Herzchenaugen und Bombe`() {
        assertEquals(12, CATCH_EFFECT_EMOJIS.size)
        assertTrue("😍" in CATCH_EFFECT_EMOJIS)
        assertTrue("💣" in CATCH_EFFECT_EMOJIS)
        assertEquals(
            CATCH_EFFECT_EMOJIS.size,
            CATCH_EFFECT_EMOJIS.toSet().size
        )
        // Kaputte Indizes fallen sicher zurück.
        assertEquals("⭐", CatchEffect(emojiIndex = 99).emoji)
        assertEquals(
            CATCH_EFFECT_EMOJIS.lastIndex,
            CatchEffect(emojiIndex = 99).sanitized().emojiIndex
        )
    }

    @Test
    fun `Bots haben eigene Fang-Effekte`() {
        val roster = botRoster()
        assertEquals(8, roster.size)
        // Alle Effekte gültig und nicht alle gleich.
        roster.forEach { bot ->
            assertTrue(bot.catchEffect.emojiIndex in CATCH_EFFECT_EMOJIS.indices)
        }
        assertTrue(roster.map { it.catchEffect }.toSet().size >= 6)
    }
}
