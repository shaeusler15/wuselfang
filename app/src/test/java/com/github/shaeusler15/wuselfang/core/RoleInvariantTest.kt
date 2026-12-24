package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Regression v0.12.3 (Realgeräte-Befund Familie): Klassisch
 * lief ohne Fänger, nachdem der Fänger kurz weg war und als
 * Läufer zurückkam. Die Rollen-Invariante muss in jedem
 * Modus und nach jedem Abbruch/Reconnect halten.
 */
class RoleInvariantTest {

    private fun players(count: Int): List<PlayerState> =
        (0 until count).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }

    private fun game(
        mode: GameModeType,
        count: Int = 4
    ): Game = Game(
        players = players(count),
        mode = mode.create(),
        roundSeconds = 90.0,
        random = Random(42)
    )

    @Test
    fun `Klassisch Start hat genau einen Faenger ab sieben zwei`() {
        assertEquals(
            1,
            game(GameModeType.CLASSIC, 2).players
                .count { it.role == Role.CATCHER }
        )
        assertEquals(
            1,
            game(GameModeType.CLASSIC, 6).players
                .count { it.role == Role.CATCHER }
        )
        assertEquals(
            2,
            game(GameModeType.CLASSIC, 7).players
                .count { it.role == Role.CATCHER }
        )
    }

    @Test
    fun `Alle Modi starten mit besetzter Sonderrolle`() {
        val expected = mapOf(
            GameModeType.CLASSIC to Role.CATCHER,
            GameModeType.INFECTION to Role.CATCHER,
            GameModeType.FREEZE to Role.CATCHER,
            GameModeType.CROWN to Role.CROWN,
            GameModeType.BOMB to Role.BOMB
        )
        expected.forEach { (mode, role) ->
            val g = game(mode, 5)
            assertEquals(
                "$mode muss genau eine Sonderrolle vergeben",
                1,
                g.players.count { it.role == role }
            )
        }
    }

    @Test
    fun `Faenger fliegt raus Rueckkehrer als Laeufer Runde hat wieder Faenger`() {
        // Exakt der Familien-Fall: 2 Spieler, Fänger bricht ab,
        // Host bleibt allein (Gnadenfrist), Rückkehrer steigt
        // als Läufer ein – vorher: kein Fänger mehr.
        val g = game(GameModeType.CLASSIC, 2)
        val catcher = g.players.first { it.role == Role.CATCHER }
        g.removePlayer(catcher.id, Random(1))
        assertEquals(1, g.players.size)
        g.addPlayerLate(
            PlayerState(99, "Rueckkehrer", FigureConfig()),
            Random(2)
        )
        assertEquals(2, g.players.size)
        assertEquals(
            1,
            g.players.count { it.role == Role.CATCHER }
        )
        // Und der Fang wechselt danach die Rolle.
        val newCatcher = g.players.first { it.role == Role.CATCHER }
        val runner = g.players.first { it.role == Role.RUNNER }
        runner.immuneUntil = 0.0
        newCatcher.immuneUntil = 0.0
        newCatcher.slowUntil = 0.0
        newCatcher.pos = Vec2.ZERO
        runner.pos = Vec2(1.0, 0.0)
        g.step(1.0 / 30.0, emptyMap())
        assertEquals(Role.CATCHER, runner.role)
        assertEquals(Role.RUNNER, newCatcher.role)
        assertTrue(newCatcher.score >= Balance.POINTS_PER_CATCH)
    }

    @Test
    fun `Traeger fliegt raus Krone und Bombe werden neu vergeben`() {
        listOf(
            GameModeType.CROWN to Role.CROWN,
            GameModeType.BOMB to Role.BOMB,
            GameModeType.INFECTION to Role.CATCHER,
            GameModeType.FREEZE to Role.CATCHER
        ).forEach { (mode, role) ->
            val g = game(mode, 2)
            val holder = g.players.first { it.role == role }
            g.removePlayer(holder.id, Random(3))
            g.addPlayerLate(
                PlayerState(98, "Rueckkehrer", FigureConfig()),
                Random(4)
            )
            g.step(1.0 / 30.0, emptyMap())
            assertEquals(
                "$mode braucht nach Reconnect wieder seine Rolle",
                1,
                g.players.count { it.role == role }
            )
        }
    }

    @Test
    fun `Versteinern Duell endet nicht abrupt sondern nach Feier-Pause`() {
        // Familien-Fall: Simon versteinert Bruder, Runde war
        // unerwartet sofort zu Ende. Jetzt: kurze Pause, in
        // der ein Späteinsteiger noch befreien könnte.
        val g = game(GameModeType.FREEZE, 2)
        val catcher = g.players.first { it.role == Role.CATCHER }
        val runner = g.players.first { it.role == Role.RUNNER }
        runner.immuneUntil = 0.0
        catcher.pos = Vec2.ZERO
        runner.pos = Vec2(1.0, 0.0)
        g.step(1.0 / 30.0, emptyMap())
        assertEquals(Role.FROZEN, runner.role)
        assertEquals(GamePhase.RUNNING, g.phase)
        // Späteinsteiger kommt und befreit: Runde läuft weiter.
        val rescuer = PlayerState(96, "Retter", FigureConfig())
        g.addPlayerLate(rescuer, Random(7))
        rescuer.immuneUntil = 0.0
        rescuer.pos = runner.pos
        catcher.pos = Vec2(40.0, 40.0)
        g.step(1.0 / 30.0, emptyMap())
        assertEquals(Role.RUNNER, runner.role)
        assertEquals(GamePhase.RUNNING, g.phase)
    }

    @Test
    fun `Klassisch fuellt Faenger bei sieben Spielern wieder auf`() {
        val g = game(GameModeType.CLASSIC, 7)
        val catcher = g.players.first { it.role == Role.CATCHER }
        g.removePlayer(catcher.id, Random(5))
        // 6 Spieler übrig: ein Fänger genügt und muss da sein.
        assertEquals(
            1,
            g.players.count { it.role == Role.CATCHER }
        )
        g.addPlayerLate(
            PlayerState(97, "Spaet", FigureConfig()),
            Random(6)
        )
        // Wieder 7 Spieler: zwei Fänger.
        assertEquals(
            2,
            g.players.count { it.role == Role.CATCHER }
        )
    }
}
