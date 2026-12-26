package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Fang-Effekt-Signaturen: Jedes Emoji hat seine eigene Animation
 * (💣 Explosion, 😍/💖 Herz-Umarmung, 🎉 Konfetti …), keine
 * generischen Stile mehr.
 */
class CatchParticlesTest {

    private fun frame(index: Int, progress: Double) =
        catchEffectFrame(index, progress)

    private fun texts(index: Int, progress: Double) =
        frame(index, progress).particles
            .filter { it.shape == ParticleShape.TEXT }
            .map { it.text }

    @Test
    fun `Alle Effekte leer ausserhalb der Dauer und faden am Ende`() {
        CATCH_EFFECT_EMOJIS.indices.forEach { index ->
            assertTrue(frame(index, -0.1).particles.isEmpty())
            assertTrue(frame(index, 1.0).particles.isEmpty())
            assertTrue(frame(index, 0.5).particles.isNotEmpty())
            val lateAlpha = frame(index, 0.97).particles
                .maxOfOrNull { it.alpha } ?: 0.0
            assertTrue(
                "Effekt $index fadet am Ende (alpha=$lateAlpha)",
                lateAlpha < 0.35
            )
            frame(index, 0.5).particles.forEach { particle ->
                assertTrue(particle.alpha in 0.0..1.0)
                assertTrue(particle.scale > 0.0)
            }
            assertTrue(catchEffectDurationSeconds(index) in 1.2..1.8)
        }
    }

    @Test
    fun `Bombe faellt mit Funken und explodiert danach`() {
        // Fallphase: 💣 oben, noch keine Explosion.
        val falling = frame(11, 0.12)
        val bomb = falling.particles.first { it.text == "💣" }
        assertTrue("Bombe startet oben", bomb.offset.y < -1.8)
        assertTrue("Funken an der Zündschnur", "✨" in texts(11, 0.12))
        assertTrue("Noch kein 💥", "💥" !in texts(11, 0.12))

        // Kurz vor der Explosion ist sie unten angekommen.
        val landed = frame(11, 0.4).particles.first { it.text == "💣" }
        assertTrue(landed.offset.y > -0.9)

        // Explosionsphase: Lichtblitz, Druckwelle, Feuer/Rauch, Wackeln.
        val boom = frame(11, 0.52)
        assertTrue("💥" in texts(11, 0.52))
        assertTrue("🔥" in texts(11, 0.52))
        assertTrue("💨" in texts(11, 0.52))
        assertTrue(boom.particles.any { it.shape == ParticleShape.CIRCLE })
        val ringsEarly = frame(11, 0.5).particles
            .filter { it.shape == ParticleShape.RING }
            .maxOfOrNull { it.scale } ?: 0.0
        val ringsLate = frame(11, 0.85).particles
            .filter { it.shape == ParticleShape.RING }
            .maxOfOrNull { it.scale } ?: 0.0
        assertTrue("Druckwelle wächst", ringsLate > ringsEarly)
        assertTrue(
            "Figur wackelt bei der Explosion",
            abs(frame(11, 0.55).shakeX) > 0.01 ||
                abs(frame(11, 0.6).shakeX) > 0.01
        )
        assertTrue(frame(11, 0.55).squash < 1.0)
    }

    @Test
    fun `Herzen umarmen und steigen auf`() {
        listOf(2, 10).forEach { index ->
            // Umarmungs-Bögen vorhanden und schließen sich (Radius sinkt).
            val earlyArc = frame(index, 0.1).particles
                .filter { it.shape == ParticleShape.ARC }
            val lateArc = frame(index, 0.6).particles
                .filter { it.shape == ParticleShape.ARC }
            assertEquals(2, earlyArc.size)
            assertTrue(lateArc.first().scale < earlyArc.first().scale)
            assertTrue(lateArc.first().arcSweepDeg > earlyArc.first().arcSweepDeg)

            // Großes Emoji über der Figur.
            val big = frame(index, 0.5).particles
                .first { it.text == CATCH_EFFECT_EMOJIS[index] }
            assertTrue(big.offset.y < -1.0)
            assertTrue(big.scale > 1.0)

            // Herzen steigen auf (y wird kleiner).
            fun avgHeartY(progress: Double) = frame(index, progress).particles
                .filter { it.text in listOf("💖", "💕", "💗") }
                .map { it.offset.y }.average()
            assertTrue(avgHeartY(0.8) < avgHeartY(0.25))
            assertTrue("✨" in texts(index, 0.5))
        }
        assertTrue("😍" in texts(10, 0.5))
    }

    @Test
    fun `Konfetti-Kanone schiesst Rechtecke hoch`() {
        val early = frame(1, 0.15).particles
            .filter { it.shape == ParticleShape.RECT }
        val mid = frame(1, 0.45).particles
            .filter { it.shape == ParticleShape.RECT }
        assertTrue(early.size >= 8)
        assertTrue(
            "Konfetti steigt erst",
            mid.map { it.offset.y }.average() <
                early.map { it.offset.y }.average()
        )
        // Bunte Farben, Streamer-Linien, 🎊.
        assertTrue(mid.map { it.colorArgb }.toSet().size >= 4)
        assertTrue(frame(1, 0.45).particles.any {
            it.shape == ParticleShape.LINE
        })
        assertTrue("🎊" in texts(1, 0.45))
    }

    @Test
    fun `Blasen steigen und platzen als Ringe`() {
        fun avgBubbleY(progress: Double) = frame(3, progress).particles
            .filter { it.text == "🫧" }
            .map { it.offset.y }.average()
        assertTrue(avgBubbleY(0.6) < avgBubbleY(0.2))
        // Spät platzen einige Blasen: Ringe tauchen auf.
        assertTrue(frame(3, 0.85).particles.any {
            it.shape == ParticleShape.RING
        })
    }

    @Test
    fun `Eis friert Figur ein und Schnee faellt`() {
        val mid = frame(6, 0.45)
        assertTrue("Eis-Schleier", mid.overlayAlpha > 0.15)
        assertTrue(mid.particles.any { it.shape == ParticleShape.LINE })
        assertTrue(mid.particles.any { it.shape == ParticleShape.RING })
        fun avgSnowY(progress: Double) = frame(6, progress).particles
            .filter { it.text == "❄️" }
            .map { it.offset.y }.average()
        assertTrue("Schnee fällt", avgSnowY(0.7) > avgSnowY(0.25))
    }

    @Test
    fun `Comic-Knall mit Zackenstern und POW`() {
        val frame = frame(9, 0.4)
        assertEquals(
            2, frame.particles.count { it.shape == ParticleShape.STARBURST }
        )
        assertTrue("POW!" in texts(9, 0.4))
        assertTrue(frame.squash < 1.0)
    }

    @Test
    fun `Ballons steigen mit Schnueren Kleeblaetter wirbeln mit Regenbogen`() {
        fun avgBalloonY(progress: Double) = frame(7, progress).particles
            .filter { it.text == "🎈" }
            .map { it.offset.y }.average()
        assertTrue(avgBalloonY(0.7) < avgBalloonY(0.25))
        assertTrue(frame(7, 0.5).particles.any {
            it.shape == ParticleShape.LINE
        })

        val clover = frame(4, 0.6)
        assertEquals(
            3, clover.particles.count { it.shape == ParticleShape.ARC }
        )
        assertTrue("🍀" in texts(4, 0.6))
        // Regenbogen wächst (Öffnungswinkel steigt).
        val earlySweep = frame(4, 0.15).particles
            .filter { it.shape == ParticleShape.ARC }
            .first().arcSweepDeg
        val lateSweep = clover.particles
            .filter { it.shape == ParticleShape.ARC }
            .first().arcSweepDeg
        assertTrue(lateSweep > earlySweep)
    }

    @Test
    fun `Feuer flackert Sterne blitzen`() {
        assertTrue("🔥" in texts(5, 0.5))
        assertTrue(frame(5, 0.5).particles.any {
            it.shape == ParticleShape.CIRCLE
        })
        fun avgFlameY(progress: Double) = frame(5, progress).particles
            .filter { it.text == "🔥" }
            .map { it.offset.y }.average()
        assertTrue(avgFlameY(0.7) < avgFlameY(0.25))

        assertTrue("⭐" in texts(0, 0.5))
        assertTrue("🌟" in texts(8, 0.5))
        // Sternschnuppen-Schweife als Linien.
        assertTrue(frame(0, 0.5).particles.any {
            it.shape == ParticleShape.LINE
        })
    }

    @Test
    fun `Partikel-Budget macht Befreiung dezenter`() {
        val full = catchEffectFrame(11, 0.6, CATCH_EFFECT_PARTICLES)
        val gentle = catchEffectFrame(11, 0.6, FREED_EFFECT_PARTICLES)
        assertTrue(gentle.particles.size < full.particles.size)
        assertEquals(FREED_EFFECT_PARTICLES, gentle.particles.size)
    }

    @Test
    fun `Deterministisch gleiche Eingabe gleiches Bild`() {
        assertEquals(frame(11, 0.6), frame(11, 0.6))
        assertEquals(frame(10, 0.42), frame(10, 0.42))
    }

    @Test
    fun `Emoji-Auswahl enthaelt Herzchenaugen und Bombe mit Namen`() {
        assertEquals(12, CATCH_EFFECT_EMOJIS.size)
        assertEquals(12, CATCH_EFFECT_NAMES.size)
        assertTrue("😍" in CATCH_EFFECT_EMOJIS)
        assertTrue("💣" in CATCH_EFFECT_EMOJIS)
        assertEquals(
            CATCH_EFFECT_EMOJIS.size,
            CATCH_EFFECT_EMOJIS.toSet().size
        )
        assertEquals("Bombe!", CatchEffect(11).name)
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
        roster.forEach { bot ->
            assertTrue(bot.catchEffect.emojiIndex in CATCH_EFFECT_EMOJIS.indices)
        }
        assertTrue(roster.map { it.catchEffect }.toSet().size >= 6)
    }

    @Test
    fun `Versteinern zuckt zusammen und wird Stein`() {
        assertTrue(stoneFreezeFrame(-0.1).particles.isEmpty())
        assertTrue(stoneFreezeFrame(1.0).particles.isEmpty())
        // Zucken früh: gedrückt + seitliches Zittern.
        val flinch = stoneFreezeFrame(0.21)
        assertTrue("Squash beim Zucken", flinch.squash < 0.9)
        val shakes = listOf(0.08, 0.14, 0.2, 0.27, 0.34)
            .map { abs(stoneFreezeFrame(it).shakeX) }
        assertTrue("Zittern vorhanden", shakes.max() > 0.02)
        // Spät starr: kein Wackeln mehr, Squash zurück.
        val stiff = stoneFreezeFrame(0.95)
        assertTrue(abs(stiff.shakeX) < 0.01)
        assertTrue(stiff.squash > 0.98)
        // Stein-Schleier wächst, 🗿 + Staub sichtbar.
        assertTrue(
            stoneFreezeFrame(0.6).overlayAlpha >
                stoneFreezeFrame(0.1).overlayAlpha
        )
        val mid = stoneFreezeFrame(0.5)
        assertTrue(mid.particles.any { it.text == "🗿" })
        assertTrue(mid.particles.any { it.text == "💨" })
        assertTrue(mid.particles.any {
            it.shape == ParticleShape.RING
        })
        assertTrue(mid.particles.all { it.alpha in 0.0..1.0 })
        assertTrue(STONE_FREEZE_DURATION_SECONDS in 1.2..1.8)
    }
}
