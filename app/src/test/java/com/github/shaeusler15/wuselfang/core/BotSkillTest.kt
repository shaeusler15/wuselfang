package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BotSkillTest {

    @Test
    fun `Stufen unterscheiden sich sinnvoll`() {
        val easy = BotSkill.GEMUETLICH
        val mid = BotSkill.FLOTT
        val hard = BotSkill.TURBO

        // Reaktion: Gemütlich am langsamsten, Turbo am schnellsten.
        assertTrue(easy.reactionBaseSeconds > mid.reactionBaseSeconds)
        assertTrue(mid.reactionBaseSeconds > hard.reactionBaseSeconds)

        // Zielfehler: Gemütlich am größten, Turbo am kleinsten.
        assertTrue(easy.chaseNoiseDegrees > mid.chaseNoiseDegrees)
        assertTrue(mid.chaseNoiseDegrees > hard.chaseNoiseDegrees)
        assertTrue(easy.fleeNoiseDegrees > mid.fleeNoiseDegrees)
        assertTrue(mid.fleeNoiseDegrees > hard.fleeNoiseDegrees)

        // Vorhersage und Dash: Turbo am klügsten, Gemütlich am seltensten.
        assertTrue(easy.predictionSeconds < mid.predictionSeconds)
        assertTrue(mid.predictionSeconds < hard.predictionSeconds)
        assertTrue(easy.chaseDashChance < mid.chaseDashChance)
        assertTrue(mid.chaseDashChance < hard.chaseDashChance)
        assertTrue(easy.fleeDashChance < mid.fleeDashChance)
        assertTrue(mid.fleeDashChance < hard.fleeDashChance)

        // Geschwindigkeit: Gemütlich läuft langsamer als ein Mensch,
        // keine Stufe ist schneller als ein Mensch (Eingabe-Länge <= 1).
        assertTrue(easy.moveStrength < 1.0)
        BotSkill.entries.forEach { skill ->
            assertTrue(skill.moveStrength <= 1.0)
            assertTrue(skill.moveStrength > 0.0)
        }
    }

    @Test
    fun `BotController erzeugt gueltige Eingaben je Stufe`() {
        BotSkill.entries.forEach { skill ->
            val game = botGame(seed = 7)
            val bots = BotController(Random(11), skill)
            repeat(120) {
                val inputs = bots.inputsFor(game, 1.0 / 30.0)
                assertEquals(game.players.size, inputs.size)
                inputs.values.forEach { input ->
                    assertTrue(
                        "Eingabe-Länge ${input.move.length} bei $skill",
                        input.move.length <= skill.moveStrength + 1e-9
                    )
                }
                game.step(1.0 / 30.0, inputs)
            }
        }
    }

    @Test
    fun `Turbo faengt deutlich oefter als Gemuetlich`() {
        // All-Bot-Simulation mit festen Seeds, Fänge über 60 s zählen.
        // Schwellen großzügig (Python-Gegenprobe: Gemütlich ~43,
        // Flott ~130, Turbo ~156 Fänge über 8 Seeds), damit der Test
        // nicht flaky ist, aber die Stufen-Wirkung sicher belegt.
        val easy = totalCatches(BotSkill.GEMUETLICH)
        val mid = totalCatches(BotSkill.FLOTT)
        val hard = totalCatches(BotSkill.TURBO)

        assertTrue("Gemütlich ($easy) muss seltener fangen als Flott ($mid)", easy < mid)
        assertTrue("Flott ($mid) muss klar über Gemütlich ($easy) liegen", mid > easy * 3 / 2)
        assertTrue("Turbo ($hard) muss mindestens Flott ($mid) erreichen", hard >= mid)
        assertTrue("Turbo ($hard) muss Gemütlich ($easy) klar schlagen", hard > easy * 9 / 5)
    }

    private fun botGame(seed: Int): Game {
        val players = botRoster().take(6).mapIndexed { index, profile ->
            PlayerState(index, profile.name, profile.figure, isBot = true)
        }
        // Cheats aus: Kalibrierung misst die Bot-Stufen pur,
        // ohne Letzten-Cheat (Flitze/Zeitlupe verfälschen Fänge).
        return Game(
            players, ClassicMode(), roundSeconds = 600.0,
            random = Random(seed), cheatsEnabled = false
        )
    }

    private fun totalCatches(skill: BotSkill): Int {
        var catches = 0
        for (seed in 1..8) {
            val game = botGame(seed)
            val bots = BotController(Random(seed * 1000 + skill.ordinal), skill)
            val dt = 1.0 / 30.0
            repeat(60 * 30) {
                game.step(dt, bots.inputsFor(game, dt))
                catches += game.drainEvents().count { it is GameEvent.Caught }
            }
        }
        return catches
    }
}
