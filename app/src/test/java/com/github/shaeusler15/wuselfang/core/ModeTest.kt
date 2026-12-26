package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Sprint 3: Infektion + Versteinern (Regeln, Punkte, Rundenende). */
class ModeTest {

    private fun players(count: Int): List<PlayerState> =
        (0 until count).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }

    private fun infectionGame(count: Int = 6, roundSeconds: Double = 90.0): Game =
        Game(players(count), InfectionMode(), roundSeconds, Random(7))

    private fun freezeGame(count: Int = 6, roundSeconds: Double = 90.0): Game =
        Game(players(count), FreezeMode(), roundSeconds, Random(7))

    /** Zwei Spieler aufeinander setzen und einen Schritt simulieren. */
    private fun touch(game: Game, a: PlayerState, b: PlayerState) {
        a.pos = Vec2(0.0, 0.0)
        b.pos = Vec2(1.0, 0.0)
        a.vel = Vec2.ZERO
        b.vel = Vec2.ZERO
        // Alle anderen weit weg und weit auseinander (Ring, Abstand
        // deutlich über der Fangdistanz), damit keine Zufalls-
        // Berührungen untereinander zählen.
        game.players.filter { it !== a && it !== b }.forEachIndexed { i, p ->
            val angle = i * 2.39996322972865332 // goldener Winkel
            p.pos = Vec2(
                kotlin.math.cos(angle) * 38.0,
                kotlin.math.sin(angle) * 38.0
            )
            p.vel = Vec2.ZERO
        }
        game.step(1.0 / 30.0, emptyMap())
    }

    // ---------- Infektion ----------

    @Test
    fun `Infektion breitet sich aus und gibt 15 Punkte`() {
        val game = infectionGame()
        val infected = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        val scoreBefore = infected.score

        touch(game, infected, runner)

        assertEquals(Role.CATCHER, runner.role)
        assertEquals(scoreBefore + 15.0, infected.score, 0.01)
        assertTrue("Schrecksekunde für frisch Infizierten", runner.isSlowed(game.time))
        val events = game.drainEvents()
        assertTrue(events.any {
            it is GameEvent.Caught && it.catcherId == infected.id &&
                it.caughtId == runner.id
        })
        assertEquals(GamePhase.RUNNING, game.phase)
    }

    @Test
    fun `Infektion endet beim letzten Laeufer mit Bonus`() {
        val game = infectionGame(count = 4)
        // Alle bis auf einen Läufer infizieren.
        var guard = 0
        while (game.players.count { it.role == Role.RUNNER } > 1 && guard++ < 10) {
            val infected = game.players.first { it.role == Role.CATCHER }
            val runner = game.players.first { it.role == Role.RUNNER }
            runner.immuneUntil = 0.0
            touch(game, infected, runner)
        }
        val lastRunner = game.players.first { it.role == Role.RUNNER }
        // Ein weiterer Schritt löst das Rundenende aus (falls nicht
        // schon beim letzten Touch passiert).
        if (game.phase == GamePhase.RUNNING) {
            game.players.forEachIndexed { i, p -> p.pos = Vec2(i * 10.0, -30.0) }
            game.step(1.0 / 30.0, emptyMap())
        }
        assertEquals(GamePhase.FINISHED, game.phase)
        assertEquals(EndReason.ALL_INFECTED, game.endReason)
        assertTrue(
            "Letzter Läufer bekommt +30 Bonus (war ${lastRunner.score})",
            lastRunner.score >= Balance.LAST_RUNNER_BONUS
        )
    }

    @Test
    fun `Infektion Duell endet erst nach der Infektion`() {
        val game = infectionGame(count = 2)
        // Start: 1 Infizierter, 1 Läufer – Runde darf nicht sofort enden.
        game.step(1.0 / 30.0, emptyMap())
        assertEquals(GamePhase.RUNNING, game.phase)

        val infected = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        touch(game, infected, runner)
        assertEquals(GamePhase.FINISHED, game.phase)
        assertEquals(EndReason.ALL_INFECTED, game.endReason)
    }

    @Test
    fun `Infektion Laeufer sammeln Punkte Infizierte nicht`() {
        val game = infectionGame()
        game.players.forEachIndexed { i, p -> p.pos = Vec2(i * 12.0 - 30.0, 0.0) }
        val infected = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        repeat(30) { game.step(1.0 / 30.0, emptyMap()) }
        assertEquals(0.0, infected.score, 0.01)
        assertEquals(1.0, runner.score, 0.05)
    }

    @Test
    fun `Infektion ohne Infizierten wird ein Laeufer infiziert`() {
        val game = infectionGame(count = 5)
        val infected = game.players.first { it.role == Role.CATCHER }
        game.removePlayer(infected.id, Random(3))
        assertEquals(GamePhase.RUNNING, game.phase)
        assertEquals(1, game.players.count { it.role == Role.CATCHER })
    }

    @Test
    fun `Infektion Spaeteinsteiger kommt als Laeufer dazu`() {
        val game = infectionGame(count = 4)
        val late = PlayerState(99, "Spät", FigureConfig())
        game.addPlayerLate(late, Random(5))
        assertEquals(Role.RUNNER, late.role)
        assertTrue(late.isImmune(game.time))
    }

    // ---------- Versteinern ----------

    @Test
    fun `Versteinern erstarrt gibt Punkte und steht still`() {
        val game = freezeGame()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }

        touch(game, catcher, runner)

        assertEquals(Role.FROZEN, runner.role)
        // Eigenes Ereignis für Stein-Animation/Sound.
        assertTrue(game.drainEvents().any {
            it is GameEvent.Caught && it.frozen &&
                it.caughtId == runner.id
        })
        // Statistik (Simon, v0.18.4): eigener Zähler.
        assertEquals(1, catcher.freezes)
        assertTrue(catcher.score >= 15.0)
        assertTrue("Fänger-Schrecksekunde", catcher.isSlowed(game.time))

        // Versteinerter bewegt sich nicht, auch mit Eingabe + Dash.
        val posBefore = runner.pos
        repeat(10) {
            game.step(
                1.0 / 30.0,
                mapOf(runner.id to PlayerInput(Vec2(1.0, 0.0), dash = true))
            )
        }
        assertEquals(posBefore.x, runner.pos.x, 0.001)
        assertEquals(posBefore.y, runner.pos.y, 0.001)
    }

    @Test
    fun `Befreien durch Beruehrung gibt 10 Punkte und Immunitaet`() {
        val game = freezeGame()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val victim = game.players.first { it.role == Role.RUNNER }
        touch(game, catcher, victim)
        assertEquals(Role.FROZEN, victim.role)
        game.drainEvents()

        val rescuer = game.players.first { it.role == Role.RUNNER }
        val scoreBefore = rescuer.score
        touch(game, rescuer, victim)

        assertEquals(Role.RUNNER, victim.role)
        assertEquals(scoreBefore + 10.0, rescuer.score, 0.05)
        assertTrue("Befreiter kurz immun", victim.isImmune(game.time))
        assertTrue(game.drainEvents().any {
            it is GameEvent.Freed && it.rescuerId == rescuer.id &&
                it.freedId == victim.id
        })

        // Immun: Fänger kann nicht sofort wieder versteinern.
        touch(game, catcher, victim)
        assertEquals(Role.RUNNER, victim.role)
    }

    @Test
    fun `Alle versteinert beendet Runde mit Faenger-Bonus`() {
        val game = freezeGame(count = 3)
        val catcher = game.players.first { it.role == Role.CATCHER }
        game.players.filter { it.role == Role.RUNNER }.forEach { runner ->
            runner.immuneUntil = 0.0
            touch(game, catcher, runner)
        }
        // Feier-Pause (v0.12.3): nicht abrupt aufs Podium.
        assertEquals(GamePhase.RUNNING, game.phase)
        var guard = 0
        while (game.phase != GamePhase.FINISHED && guard++ < 300) {
            game.step(1.0 / 30.0, emptyMap())
        }
        assertEquals(GamePhase.FINISHED, game.phase)
        assertEquals(EndReason.ALL_FROZEN, game.endReason)
        assertEquals(2, catcher.freezes)
        // 2x Versteinern (30) + Bonus (30).
        assertTrue(catcher.score >= 60.0)
    }

    @Test
    fun `Versteinern Zeitablauf gibt freien Laeufern Bonus`() {
        val game = freezeGame(count = 4, roundSeconds = 2.0)
        val catcher = game.players.first { it.role == Role.CATCHER }
        val victim = game.players.first { it.role == Role.RUNNER }
        touch(game, catcher, victim)
        assertEquals(Role.FROZEN, victim.role)

        // Alle auseinander, bis die Zeit um ist.
        game.players.forEachIndexed { i, p -> p.pos = Vec2(i * 12.0 - 18.0, 25.0) }
        var guard = 0
        while (game.phase == GamePhase.RUNNING && guard++ < 200) {
            game.step(1.0 / 30.0, emptyMap())
        }
        assertEquals(EndReason.TIME_UP, game.endReason)
        val freeRunner = game.players.first { it.role == Role.RUNNER }
        // Überlebenspunkte + 10 Bonus.
        assertTrue(freeRunner.score >= Balance.FREE_AT_TIME_UP_BONUS)
        // Versteinerter bekommt keinen Bonus und keine Sekundenpunkte
        // (nur evtl. Punkte vor dem Erstarren, hier ~0).
        assertTrue(victim.score < Balance.FREE_AT_TIME_UP_BONUS)
    }

    @Test
    fun `Versteinern Faenger geht Rolle wird neu vergeben`() {
        val game = freezeGame(count = 5)
        val catcher = game.players.first { it.role == Role.CATCHER }
        game.removePlayer(catcher.id, Random(3))
        assertEquals(GamePhase.RUNNING, game.phase)
        assertEquals(1, game.players.count { it.role == Role.CATCHER })
    }

    @Test
    fun `Versteinern Bot befreit wenn Fänger weit weg ist`() {
        val game = freezeGame(count = 5)
        val catcher = game.players.first { it.role == Role.CATCHER }
        val frozen = game.players.first { it.role == Role.RUNNER }
        frozen.role = Role.FROZEN
        val bot = game.players.first {
            it.role == Role.RUNNER && it.id != frozen.id
        }
        // Bot nah am Versteinerten, Fänger weit weg.
        frozen.pos = Vec2(10.0, 0.0)
        bot.pos = Vec2(0.0, 0.0)
        catcher.pos = Vec2(-40.0, 0.0)
        game.players.filter {
            it !== catcher && it !== frozen && it !== bot
        }.forEach { it.pos = Vec2(0.0, 40.0) }

        val controller = BotController(Random(11), BotSkill.FLOTT)
        var input = PlayerInput()
        // Reaktionszeit abwarten: mehrere Entscheidungen holen.
        repeat(20) {
            input = controller.inputsFor(game, 0.1)[bot.id] ?: PlayerInput()
        }
        assertTrue(
            "Bot läuft zum Versteinerten (x=${input.move.x})",
            input.move.x > 0.3
        )
        // Versteinerter Bot bekommt keine Bewegung.
        val frozenBot = PlayerState(50, "Stein", FigureConfig(), isBot = true)
        frozenBot.role = Role.FROZEN
        val game2 = Game(
            listOf(frozenBot, PlayerState(51, "A", FigureConfig(), isBot = true)),
            FreezeMode(), 90.0, Random(1)
        )
        frozenBot.role = Role.FROZEN
        val frozenInput = BotController(Random(2))
            .inputsFor(game2, 1.0)[frozenBot.id]
        assertEquals(Vec2.ZERO, frozenInput?.move)
        assertFalse(frozenInput?.dash ?: true)
    }

    @Test
    fun `Modus-Auswahl erstellt passende Modi`() {
        assertTrue(GameModeType.CLASSIC.create() is ClassicMode)
        assertTrue(GameModeType.INFECTION.create() is InfectionMode)
        assertTrue(GameModeType.FREEZE.create() is FreezeMode)
        assertEquals(GameModeType.CLASSIC, GameModeType.fromOrdinal(null))
        assertEquals(GameModeType.CLASSIC, GameModeType.fromOrdinal(99))
        assertEquals(GameModeType.FREEZE, GameModeType.fromOrdinal(2))
    }
}
