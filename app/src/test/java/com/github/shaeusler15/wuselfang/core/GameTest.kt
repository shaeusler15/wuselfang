package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt
import kotlin.random.Random

class GameTest {

    private fun players(count: Int): List<PlayerState> =
        (0 until count).map { PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0) }

    private fun classicGame(count: Int = 6, roundSeconds: Double = 90.0): Game =
        Game(players(count), ClassicMode(), roundSeconds, Random(7))

    @Test
    fun `Feldradius waechst mit Wurzel der Spielerzahl`() {
        assertEquals(55.0, Balance.fieldRadiusFor(4), 0.001)
        assertEquals(55.0 * sqrt(6.0 / 4.0), Balance.fieldRadiusFor(6), 0.001)
        assertEquals(110.0, Balance.fieldRadiusFor(16), 0.001)
        assertTrue(Balance.fieldRadiusFor(12) > Balance.fieldRadiusFor(6))
    }

    @Test
    fun `Faengeranzahl nach Spielerzahl`() {
        assertEquals(1, Balance.catcherCountFor(3))
        assertEquals(1, Balance.catcherCountFor(6))
        assertEquals(2, Balance.catcherCountFor(7))
        assertEquals(2, Balance.catcherCountFor(12))
        assertEquals(3, Balance.catcherCountFor(13))
    }

    @Test
    fun `Startaufstellung hat genau einen Faenger in der Mitte`() {
        val game = classicGame(6)
        val catchers = game.players.filter { it.role == Role.CATCHER }
        assertEquals(1, catchers.size)
        assertEquals(0.0, catchers.first().pos.length, 0.001)
        game.players.filter { it.role == Role.RUNNER }.forEach { runner ->
            assertTrue(runner.pos.length > game.fieldRadius * 0.5)
        }
    }

    @Test
    fun `Faenger ist 6 Prozent schneller`() {
        val game = classicGame()
        val mode = ClassicMode()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        assertEquals(1.06, mode.speedFactor(game, catcher), 0.0001)
        assertEquals(1.0, mode.speedFactor(game, runner), 0.0001)
    }

    @Test
    fun `Fang wechselt Rollen gibt Punkte und Immunitaet`() {
        val game = classicGame()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        runner.pos = catcher.pos + Vec2(2.0, 0.0)

        game.step(0.016, emptyMap())

        assertEquals(Role.RUNNER, catcher.role)
        assertEquals(Role.CATCHER, runner.role)
        assertTrue(catcher.score >= Balance.POINTS_PER_CATCH)
        assertTrue(catcher.isImmune(game.time))
        assertTrue(runner.isSlowed(game.time))

        val events = game.drainEvents()
        assertTrue(events.any { it is GameEvent.Caught && it.caughtId == runner.id })
    }

    @Test
    fun `Immunitaet verhindert sofortiges Zurueckfangen`() {
        val game = classicGame()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        runner.pos = catcher.pos + Vec2(2.0, 0.0)
        game.step(0.016, emptyMap())
        // Jetzt ist runner der Fänger, catcher ist immun – sie stehen
        // immer noch nebeneinander, es darf kein Ping-Pong geben.
        repeat(30) { game.step(0.016, emptyMap()) }
        assertEquals(Role.CATCHER, runner.role)
        assertEquals(Role.RUNNER, catcher.role)
    }

    @Test
    fun `Laeufer sammeln Ueberlebenspunkte Faenger nicht`() {
        val game = classicGame()
        // Alle weit auseinander stellen, damit niemand gefangen wird.
        game.players.forEachIndexed { index, player ->
            val angle = index * 2.0 * Math.PI / game.players.size
            player.pos = Vec2(
                kotlin.math.cos(angle) * game.fieldRadius * 0.8,
                kotlin.math.sin(angle) * game.fieldRadius * 0.8
            )
        }
        repeat(60) { game.step(1.0 / 60.0, emptyMap()) } // 1 Sekunde

        val catcher = game.players.first { it.role == Role.CATCHER }
        assertEquals(0.0, catcher.score, 0.001)
        game.players.filter { it.role == Role.RUNNER }.forEach { runner ->
            assertEquals(1.0, runner.score, 0.01)
        }
    }

    @Test
    fun `Runde endet nach Zeitablauf`() {
        val game = classicGame(roundSeconds = 2.0)
        repeat(130) { game.step(1.0 / 60.0, emptyMap()) }
        assertEquals(GamePhase.FINISHED, game.phase)
        assertEquals(0.0, game.timeLeft, 0.001)
        assertTrue(game.drainEvents().any { it is GameEvent.RoundOver })
    }

    @Test
    fun `Dash hat Cooldown und macht schneller`() {
        val game = classicGame()
        val runner = game.players.first { it.role == Role.RUNNER }
        runner.pos = Vec2(0.0, -game.fieldRadius * 0.8)
        val input = mapOf(runner.id to PlayerInput(move = Vec2(1.0, 0.0), dash = true))

        game.step(0.016, input)
        assertTrue(runner.isDashing(game.time))
        assertFalse(runner.dashReady(game.time))
        assertEquals(
            Balance.DASH_COOLDOWN_SECONDS,
            runner.dashReadyAt - game.time,
            0.02
        )

        // Nach Ablauf des Cooldowns wieder bereit.
        var guard = 0
        while (!runner.dashReady(game.time) && guard < 600) {
            game.step(0.016, emptyMap())
            guard++
        }
        assertTrue(runner.dashReady(game.time))
    }

    @Test
    fun `Spieler bleibt im runden Feld`() {
        val game = classicGame()
        val runner = game.players.first { it.role == Role.RUNNER }
        runner.pos = Vec2(game.fieldRadius * 0.9, 0.0)
        val input = mapOf(runner.id to PlayerInput(move = Vec2(1.0, 0.0)))
        repeat(180) { game.step(1.0 / 60.0, input) }
        assertTrue(runner.pos.length <= game.fieldRadius - Balance.PLAYER_RADIUS + 0.001)
    }

    @Test
    fun `Bot-Faenger jagt und Bot-Laeufer flieht`() {
        val game = classicGame()
        // Rollen fest vergeben, damit Fänger und Läufer sicher Bots sind.
        game.players.forEach { it.role = Role.RUNNER }
        val catcher = game.players[1]
        val runner = game.players[2]
        catcher.role = Role.CATCHER
        catcher.pos = Vec2(-20.0, 0.0)
        runner.pos = Vec2(0.0, 0.0)
        // Alle anderen weit weg, damit sie das Ziel nicht verfälschen.
        game.players.filter { it != catcher && it != runner }.forEachIndexed { i, p ->
            p.pos = Vec2(0.0, game.fieldRadius * 0.85 - i * 3.0)
        }

        val bots = BotController(Random(3))
        val inputs = bots.inputsFor(game, 0.016)

        val catcherMove = inputs[catcher.id]?.move ?: Vec2.ZERO
        assertTrue("Fänger-Bot läuft zum Läufer", catcherMove.x > 0.5)

        val runnerMove = inputs[runner.id]?.move ?: Vec2.ZERO
        assertTrue("Läufer-Bot flieht vom Fänger weg", runnerMove.x > 0.3)
    }

    @Test
    fun `Bot-Anzahl im Training wird auf 1 bis 8 begrenzt`() {
        assertEquals(1, Balance.clampTrainingBots(0))
        assertEquals(1, Balance.clampTrainingBots(1))
        assertEquals(5, Balance.clampTrainingBots(5))
        assertEquals(8, Balance.clampTrainingBots(8))
        assertEquals(8, Balance.clampTrainingBots(99))
        assertEquals(5, Balance.DEFAULT_TRAINING_BOTS)
        // Das Bot-Roster muss für die maximale Anzahl reichen.
        assertTrue(botRoster().size >= Balance.MAX_TRAINING_BOTS)
        assertEquals(
            botRoster().size,
            botRoster().map { it.name }.distinct().size
        )
    }

    @Test
    fun `Duell mit einem Bot startet mit einem Fänger`() {
        // 1 Mensch + 1 Bot = 2 Spieler.
        val game = classicGame(2)
        assertEquals(2, game.players.size)
        assertEquals(1, game.players.count { it.role == Role.CATCHER })
        assertEquals(1, game.players.count { it.role == Role.RUNNER })
        assertEquals(Balance.fieldRadiusFor(2), game.fieldRadius, 0.001)
        // Ein paar Sekunden mit Bot-Eingaben laufen lassen.
        val bots = BotController(Random(11))
        repeat(300) {
            val inputs = HashMap(bots.inputsFor(game, 1.0 / 60.0))
            inputs[0] = PlayerInput(move = Vec2(0.5, -0.5))
            game.step(1.0 / 60.0, inputs)
        }
        assertEquals(GamePhase.RUNNING, game.phase)
        assertEquals(1, game.players.count { it.role == Role.CATCHER })
    }

    @Test
    fun `Acht Bots starten mit zwei Fängern`() {
        // 1 Mensch + 8 Bots = 9 Spieler, ab 7 Spielern zwei Fänger.
        val game = classicGame(9)
        assertEquals(9, game.players.size)
        assertEquals(2, game.players.count { it.role == Role.CATCHER })
        assertEquals(7, game.players.count { it.role == Role.RUNNER })
        assertEquals(Balance.fieldRadiusFor(9), game.fieldRadius, 0.001)
        assertTrue(game.fieldRadius > Balance.fieldRadiusFor(6))
        // Ein paar Sekunden mit Bot-Eingaben laufen lassen.
        val bots = BotController(Random(13))
        repeat(300) {
            val inputs = HashMap(bots.inputsFor(game, 1.0 / 60.0))
            inputs[0] = PlayerInput(move = Vec2(-0.5, 0.5), dash = it == 60)
            game.step(1.0 / 60.0, inputs)
        }
        assertEquals(GamePhase.RUNNING, game.phase)
        assertEquals(2, game.players.count { it.role == Role.CATCHER })
        game.players.forEach { player ->
            assertTrue(
                player.pos.length <=
                    game.fieldRadius - Balance.PLAYER_RADIUS + 0.001
            )
        }
    }

    @Test
    fun `Rangliste sortiert nach Punkten`() {
        val game = classicGame()
        game.players[0].score = 10.0
        game.players[1].score = 50.0
        game.players[2].score = 30.0
        val ranking = game.ranking()
        assertEquals(1, ranking[0].id)
        assertEquals(2, ranking[1].id)
        assertEquals(0, ranking[2].id)
    }
}
