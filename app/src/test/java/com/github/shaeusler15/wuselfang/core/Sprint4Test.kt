package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Sprint 4: Kronenklau, Bombenfangen, Party-Mix. */
class Sprint4Test {

    private fun players(count: Int): List<PlayerState> =
        (0 until count).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }

    private fun crownGame(count: Int = 6): Game =
        Game(players(count), CrownMode(), 90.0, Random(7))

    private fun bombGame(count: Int = 6, seed: Int = 7): Pair<Game, BombMode> {
        val mode = BombMode(Random(seed))
        return Game(players(count), mode, 90.0, Random(seed)) to mode
    }

    /** Zwei Spieler aufeinander setzen, alle anderen weit weg (Ring). */
    private fun touch(game: Game, a: PlayerState, b: PlayerState) {
        a.pos = Vec2(0.0, 0.0)
        b.pos = Vec2(1.0, 0.0)
        a.vel = Vec2.ZERO
        b.vel = Vec2.ZERO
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

    private fun spread(game: Game) {
        game.players.forEachIndexed { i, p ->
            p.pos = Vec2(i * 12.0 - 30.0, 0.0)
            p.vel = Vec2.ZERO
        }
    }

    // ---------- Kronenklau ----------

    @Test
    fun `Krone klaut gibt 5 Punkte und Klauschutz`() {
        val game = crownGame()
        val holder = game.players.first { it.role == Role.CROWN }
        val thief = game.players.first { it.role == Role.RUNNER }
        assertEquals(1, game.players.count { it.role == Role.CROWN })

        touch(game, thief, holder)

        assertEquals(Role.CROWN, thief.role)
        assertEquals(Role.RUNNER, holder.role)
        assertEquals(1, thief.crownSteals)
        // +5 Klau-Bonus plus ein Tick Kronenpunkte (2/s).
        assertTrue(thief.score >= Balance.POINTS_PER_CROWN_STEAL)
        assertTrue(thief.score < Balance.POINTS_PER_CROWN_STEAL + 0.2)
        assertTrue("Klauschutz für neuen Träger", thief.isImmune(game.time))
        assertTrue(game.drainEvents().any {
            it is GameEvent.CrownStolen && it.thiefId == thief.id &&
                it.victimId == holder.id
        })

        // Klauschutz: sofortiges Zurückklauen geht nicht.
        touch(game, holder, thief)
        assertEquals(Role.CROWN, thief.role)

        // Nach Ablauf des Schutzes geht es wieder.
        thief.immuneUntil = 0.0
        holder.immuneUntil = 0.0
        touch(game, holder, thief)
        assertEquals(Role.CROWN, holder.role)
    }

    @Test
    fun `Kronentraeger sammelt 2 pro Sekunde andere nichts`() {
        val game = crownGame()
        spread(game)
        val holder = game.players.first { it.role == Role.CROWN }
        val runner = game.players.first { it.role == Role.RUNNER }
        repeat(30) { game.step(1.0 / 30.0, emptyMap()) }
        assertEquals(2.0, holder.score, 0.05)
        assertEquals(1.0, holder.crownSeconds, 0.05)
        assertEquals(0.0, runner.score, 0.01)
        // Ausgleich: Träger 4 % schneller.
        assertEquals(
            Balance.CROWN_SPEED_FACTOR,
            game.mode.speedFactor(game, holder), 0.001
        )
        assertEquals(1.0, game.mode.speedFactor(game, runner), 0.001)
    }

    @Test
    fun `Kronentraeger geht Krone wandert weiter`() {
        val game = crownGame(count = 5)
        val holder = game.players.first { it.role == Role.CROWN }
        game.removePlayer(holder.id, Random(3))
        assertEquals(GamePhase.RUNNING, game.phase)
        assertEquals(1, game.players.count { it.role == Role.CROWN })
        val next = game.players.first { it.role == Role.CROWN }
        assertTrue("Neuer Träger hat Klauschutz", next.isImmune(game.time))
    }

    @Test
    fun `Kronen Bots jagen Traeger und Traeger flieht`() {
        val game = crownGame(count = 5)
        val holder = game.players.first { it.role == Role.CROWN }
        // Echter Bot nötig: Spieler 0 ist der Mensch und bekommt
        // keinen Bot-Input – als erster Läufer wäre er x=0.0.
        val bot = game.players.first { it.role == Role.RUNNER && it.isBot }
        // Bot links, Träger rechts, Rest weit weg.
        bot.pos = Vec2(0.0, 0.0)
        holder.pos = Vec2(20.0, 0.0)
        game.players.filter { it !== bot && it !== holder }
            .forEach { it.pos = Vec2(0.0, 40.0) }
        val chaseInput = BotController(Random(11))
            .inputsFor(game, 0.1)[bot.id] ?: PlayerInput()
        assertTrue(
            "Bot jagt Kronenträger (x=${chaseInput.move.x})",
            chaseInput.move.x > 0.3
        )

        // Träger-Bot flieht vor dem nächsten Jäger.
        val fleeGame = crownGame(count = 5)
        val fleeHolder = fleeGame.players.first { it.role == Role.CROWN }
        val hunter = fleeGame.players.first { it.role == Role.RUNNER }
        fleeHolder.pos = Vec2(0.0, 0.0)
        hunter.pos = Vec2(15.0, 0.0)
        fleeGame.players.filter { it !== fleeHolder && it !== hunter }
            .forEach { it.pos = Vec2(0.0, 40.0) }
        // Träger muss Bot sein: notfalls Rollen tauschen.
        val carrierBot = if (fleeHolder.isBot) {
            fleeHolder
        } else {
            val other = fleeGame.players.first { it.isBot && it !== hunter }
            other.role = Role.CROWN
            fleeHolder.role = Role.RUNNER
            other.pos = Vec2(0.0, 0.0)
            fleeHolder.pos = Vec2(0.0, 40.0)
            other
        }
        val fleeInput = BotController(Random(12))
            .inputsFor(fleeGame, 0.1)[carrierBot.id] ?: PlayerInput()
        assertTrue(
            "Träger-Bot flieht vom Jäger weg (x=${fleeInput.move.x})",
            fleeInput.move.x < -0.2
        )
    }

    // ---------- Bombenfangen ----------

    @Test
    fun `Bombe weitergeben gibt 5 Punkte und Rueckgabe-Schutz`() {
        val (game, _) = bombGame()
        val carrier = game.players.first { it.role == Role.BOMB }
        val receiver = game.players.first { it.role == Role.RUNNER }
        assertEquals(1, game.players.count { it.role == Role.BOMB })

        touch(game, carrier, receiver)

        assertEquals(Role.BOMB, receiver.role)
        assertEquals(Role.RUNNER, carrier.role)
        assertEquals(1, carrier.bombPasses)
        assertTrue(carrier.score >= Balance.POINTS_PER_BOMB_PASS)
        assertTrue(
            "Empfänger kurz geschützt",
            receiver.isImmune(game.time)
        )
        assertTrue(game.drainEvents().any {
            it is GameEvent.BombPassed && it.fromId == carrier.id &&
                it.toId == receiver.id
        })

        // Sofortige Rückgabe geht nicht (Schutz).
        touch(game, receiver, carrier)
        assertEquals(Role.BOMB, receiver.role)

        // Nach Schutzablauf geht die Weitergabe wieder.
        receiver.immuneUntil = 0.0
        carrier.immuneUntil = 0.0
        touch(game, receiver, carrier)
        assertEquals(Role.BOMB, carrier.role)
    }

    @Test
    fun `Bombe Punkte nur ohne Bombe und Dringlichkeit steigt`() {
        val (game, mode) = bombGame()
        spread(game)
        val carrier = game.players.first { it.role == Role.BOMB }
        val runner = game.players.first { it.role == Role.RUNNER }
        val urgencyStart = mode.urgency
        assertTrue(mode.fuseLeftSeconds >= Balance.BOMB_FUSE_MIN_SECONDS)
        assertTrue(mode.fuseLeftSeconds <= Balance.BOMB_FUSE_MAX_SECONDS)
        repeat(30) { game.step(1.0 / 30.0, emptyMap()) }
        assertEquals(0.0, carrier.score, 0.01)
        assertEquals(1.0, runner.score, 0.05)
        assertTrue("Dringlichkeit steigt", mode.urgency > urgencyStart)
        assertEquals(mode.urgency, game.bombUrgency, 0.001)
    }

    @Test
    fun `Bombe explodiert Abzug nicht unter null neue Bombe`() {
        val (game, mode) = bombGame(count = 5, seed = 42)
        spread(game)
        val carrier = game.players.first { it.role == Role.BOMB }
        carrier.score = 10.0 // weniger als der Abzug von 20

        var exploded: GameEvent.BombExploded? = null
        var guard = 0
        while (exploded == null && guard++ < 40 * 30) {
            game.step(1.0 / 30.0, emptyMap())
            exploded = game.drainEvents()
                .filterIsInstance<GameEvent.BombExploded>()
                .firstOrNull()
        }
        assertTrue("Explosion ist passiert", exploded != null)
        assertEquals(carrier.id, exploded!!.playerId)
        // Abzug gekappt: Punkte nie negativ, hier genau 0.
        assertEquals(0.0, carrier.score, 0.05)
        assertEquals(Role.RUNNER, carrier.role)
        assertTrue("Schrecksekunde nach Explosion", carrier.isSlowed(game.time))
        // Neue Bombe bei jemand anderem, neuer Countdown im Bereich.
        assertEquals(1, game.players.count { it.role == Role.BOMB })
        assertTrue(game.players.first { it.role == Role.BOMB }.id != carrier.id)
        assertTrue(mode.fuseLeftSeconds >= Balance.BOMB_FUSE_MIN_SECONDS - 0.1)
        assertTrue(mode.fuseLeftSeconds <= Balance.BOMB_FUSE_MAX_SECONDS)
        assertEquals(GamePhase.RUNNING, game.phase)
    }

    @Test
    fun `Bombentraeger geht Countdown laeuft weiter`() {
        val (game, mode) = bombGame(count = 5)
        spread(game)
        repeat(60) { game.step(1.0 / 30.0, emptyMap()) }
        val carrier = game.players.first { it.role == Role.BOMB }
        val fuseBefore = mode.fuseLeftSeconds
        game.removePlayer(carrier.id, Random(3))
        assertEquals(GamePhase.RUNNING, game.phase)
        assertEquals(1, game.players.count { it.role == Role.BOMB })
        assertEquals(fuseBefore, mode.fuseLeftSeconds, 0.001)
    }

    @Test
    fun `Bomben Bots geben weiter und fliehen`() {
        val (game, _) = bombGame(count = 5)
        val carrier = game.players.first { it.role == Role.BOMB }
        val runner = game.players.first { it.role == Role.RUNNER }
        // Läufer-Bot flieht vor dem Träger.
        runner.pos = Vec2(0.0, 0.0)
        carrier.pos = Vec2(15.0, 0.0)
        game.players.filter { it !== runner && it !== carrier }
            .forEach { it.pos = Vec2(0.0, 40.0) }
        if (runner.isBot) {
            val fleeInput = BotController(Random(13))
                .inputsFor(game, 0.1)[runner.id] ?: PlayerInput()
            assertTrue(
                "Läufer-Bot flieht vor Bombe (x=${fleeInput.move.x})",
                fleeInput.move.x < -0.2
            )
        }
        // Träger-Bot jagt den nächsten Läufer.
        val carrierBot = if (carrier.isBot) {
            carrier
        } else {
            val other = game.players.first { it.isBot && it !== runner }
            other.role = Role.BOMB
            carrier.role = Role.RUNNER
            other.pos = Vec2(0.0, 0.0)
            carrier.pos = Vec2(0.0, 40.0)
            other
        }
        carrierBot.pos = Vec2(0.0, 0.0)
        runner.pos = Vec2(20.0, 0.0)
        val chaseInput = BotController(Random(14))
            .inputsFor(game, 0.1)[carrierBot.id] ?: PlayerInput()
        assertTrue(
            "Träger-Bot jagt Läufer (x=${chaseInput.move.x})",
            chaseInput.move.x > 0.3
        )
    }

    // ---------- Party-Mix ----------

    @Test
    fun `Party Modus wechselt ohne direkte Wiederholung`() {
        val party = PartySession(Random(99))
        var previous = party.currentMode
        assertTrue(previous in GameModeType.playableModes)
        repeat(20) { round ->
            val next = party.recordRound(mapOf(0 to 10.0, 1 to 5.0))
            assertTrue("Kein Modus zweimal hintereinander", next != previous)
            assertTrue(next in GameModeType.playableModes)
            party.advance()
            assertEquals(next, party.currentMode)
            assertEquals(round + 2, party.roundNumber)
            previous = party.currentMode
        }
    }

    @Test
    fun `Party Gesamtpunkte kumulieren und Rangliste sortiert`() {
        val party = PartySession(Random(5))
        party.recordRound(mapOf(0 to 30.0, 1 to 50.0, 2 to 10.0))
        party.advance()
        party.recordRound(mapOf(0 to 40.0, 1 to 5.0, 2 to 10.0))
        assertEquals(70.0, party.totalFor(0), 0.001)
        assertEquals(55.0, party.totalFor(1), 0.001)
        assertEquals(20.0, party.totalFor(2), 0.001)
        assertEquals(
            listOf(0, 1, 2),
            party.totalRanking().map { it.first }
        )
    }

    @Test
    fun `Party Spaeteinsteiger Median und Gehen entfernt`() {
        val party = PartySession(Random(5))
        party.recordRound(mapOf(0 to 10.0, 1 to 30.0, 2 to 50.0))
        party.ensurePlayer(7)
        // Median von 10/30/50 ist 30.
        assertEquals(30.0, party.totalFor(7), 0.001)
        // Bekannte Spieler behalten ihre Punkte.
        party.ensurePlayer(0)
        assertEquals(10.0, party.totalFor(0), 0.001)
        party.removePlayer(1)
        assertTrue(party.totalRanking().none { it.first == 1 })
        assertEquals(0.0, party.totalFor(1), 0.001)
    }

    @Test
    fun `Neue Modi in Auswahl und Erstellung`() {
        assertTrue(GameModeType.CROWN.create() is CrownMode)
        assertTrue(GameModeType.BOMB.create() is BombMode)
        assertEquals(
            listOf(
                GameModeType.CLASSIC, GameModeType.INFECTION,
                GameModeType.FREEZE, GameModeType.CROWN,
                GameModeType.BOMB
            ),
            GameModeType.playableModes
        )
        assertEquals(GameModeType.CROWN, GameModeType.fromOrdinal(3))
        assertEquals(GameModeType.BOMB, GameModeType.fromOrdinal(4))
        assertEquals(GameModeType.PARTY, GameModeType.fromOrdinal(5))
        assertEquals(GameModeType.CLASSIC, GameModeType.fromOrdinal(99))
        assertEquals(GameModeType.CROWN, crownGame().modeType)
        assertEquals(GameModeType.BOMB, bombGame().first.modeType)
    }
}
