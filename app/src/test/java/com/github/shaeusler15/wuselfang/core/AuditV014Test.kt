package com.github.shaeusler15.wuselfang.core

import com.github.shaeusler15.wuselfang.net.LineConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import kotlin.random.Random

/**
 * Multiplayer-Audit v0.14.0 (Simons Auftrag: alle Modi auf
 * Bugs/unvorhersehbare Probleme prüfen). Jeder Test hier
 * ist ein gefundener Fehler mit Regressionsschutz.
 */
class AuditV014Test {

    private fun players(count: Int): List<PlayerState> =
        (0 until count).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }

    private fun game(mode: GameModeType, count: Int): Game = Game(
        players = players(count),
        mode = mode.create(),
        roundSeconds = 90.0,
        random = Random(7)
    )

    @Test
    fun `Klassisch zu viele Faenger nach Laeufer-Abgang werden abgesetzt`() {
        // 7 Spieler = 2 Fänger. Gehen 4 Läufer, jagten vorher
        // 2 Fänger einen einzigen Läufer.
        val g = game(GameModeType.CLASSIC, 7)
        assertEquals(2, g.players.count { it.role == Role.CATCHER })
        g.players.filter { it.role == Role.RUNNER }
            .take(4)
            .forEach { g.removePlayer(it.id, Random(1)) }
        assertEquals(3, g.players.size)
        g.step(1.0 / 30.0, emptyMap())
        assertEquals(
            "genau ein Fänger bei 3 Spielern",
            1, g.players.count { it.role == Role.CATCHER }
        )
        assertEquals(
            2, g.players.count { it.role == Role.RUNNER }
        )
    }

    @Test
    fun `Infektion endet nicht wenn Faenger geht ohne Infektion`() {
        // 3 Spieler, Fänger geht: vorher sofortiges Ende mit
        // +30-Bonus, obwohl niemand gefangen wurde.
        val g = game(GameModeType.INFECTION, 3)
        val catcher = g.players.first { it.role == Role.CATCHER }
        g.removePlayer(catcher.id, Random(2))
        assertEquals(GamePhase.RUNNING, g.phase)
        assertEquals(
            1, g.players.count { it.role == Role.CATCHER }
        )
        assertEquals(
            1, g.players.count { it.role == Role.RUNNER }
        )
        // Kein Bonus verteilt.
        assertTrue(g.players.all { it.score < 30.0 })
        // Jetzt echte Infektion im Duell beendet die Runde.
        val newCatcher = g.players.first { it.role == Role.CATCHER }
        val runner = g.players.first { it.role == Role.RUNNER }
        runner.immuneUntil = 0.0
        newCatcher.slowUntil = 0.0
        newCatcher.pos = Vec2.ZERO
        runner.pos = Vec2(1.0, 0.0)
        g.step(1.0 / 30.0, emptyMap())
        assertEquals(GamePhase.FINISHED, g.phase)
        assertEquals(EndReason.ALL_INFECTED, g.endReason)
    }

    @Test
    fun `Infektion Laeufer-Abgang ohne Infektion beendet nicht`() {
        val g = game(GameModeType.INFECTION, 3)
        val runner = g.players.first { it.role == Role.RUNNER }
        g.removePlayer(runner.id, Random(3))
        assertEquals(GamePhase.RUNNING, g.phase)
    }

    @Test
    fun `Versteinern Faenger geht alle versteinert neuer Faenger taut auf`() {
        // Fänger geht, Rest versteinert: vorher Rundenende
        // ohne Fänger (kein Bonus, abruptes Podium).
        val g = game(GameModeType.FREEZE, 3)
        val catcher = g.players.first { it.role == Role.CATCHER }
        g.players.filter { it.role == Role.RUNNER }
            .forEach { it.role = Role.FROZEN }
        g.removePlayer(catcher.id, Random(4))
        g.step(1.0 / 30.0, emptyMap())
        assertEquals(
            "ein Versteinerter wird neuer Fänger",
            1, g.players.count { it.role == Role.CATCHER }
        )
        assertEquals(
            1, g.players.count { it.role == Role.FROZEN }
        )
    }

    @Test
    fun `Alle Modi Abgang jeder Rolle in jeder Phase bleibt stabil`() {
        // Matrix: Modus x Spielerzahl x Abgang des
        // Rolleninhabers/Läufers, danach Schritte laufen
        // lassen – Invarianten müssen halten, kein Crash,
        // keine NaN-Positionen/Punkte.
        for (mode in GameModeType.playableModes) {
            for (count in listOf(2, 3, 5, 7, 12)) {
                val g = game(mode, count)
                val leaving = g.players.last()
                g.removePlayer(leaving.id, Random(count))
                repeat(90) {
                    g.step(
                        1.0 / 30.0,
                        g.players.associate {
                            it.id to PlayerInput(
                                Vec2(0.5, -0.5), dash = it.id == 0
                            )
                        }
                    )
                }
                assertTrue(
                    "$mode/$count Positionen endlich",
                    g.players.all {
                        it.pos.x.isFinite() && it.pos.y.isFinite()
                    }
                )
                assertTrue(
                    "$mode/$count Punkte endlich und >= 0",
                    g.players.all {
                        it.score.isFinite() && it.score >= 0.0
                    }
                )
                if (g.phase == GamePhase.RUNNING &&
                    g.players.size >= 2
                ) {
                    val special = when (mode) {
                        GameModeType.CROWN -> Role.CROWN
                        GameModeType.BOMB -> Role.BOMB
                        else -> Role.CATCHER
                    }
                    assertTrue(
                        "$mode/$count Sonderrolle besetzt",
                        g.players.any { it.role == special }
                    )
                }
            }
        }
    }

    @Test
    fun `Party-Mix Moduswechsel ohne Wiederholung und Totals`() {
        val party = PartySession(Random(11))
        var last = party.currentMode
        repeat(20) { round ->
            party.ensurePlayer(0)
            party.ensurePlayer(1)
            val next = party.recordRound(
                mapOf(0 to 10.0, 1 to 5.0)
            )
            assertTrue(next != last)
            party.advance()
            assertEquals(next, party.currentMode)
            last = next
            assertEquals(round + 2, party.roundNumber)
        }
        assertEquals(200.0, party.totalFor(0), 0.001)
        assertEquals(100.0, party.totalFor(1), 0.001)
    }

    @Test
    fun `Protokoll-Zeile zu lang wird verworfen statt Speicher zu fuellen`() {
        val server = ServerSocket(0)
        // Timeouts: Blockiert die Umgebung Loopback, hängt
        // accept() sonst endlos – dann überspringen statt
        // rot/hängend (Umgebung, kein App-Fehler).
        server.soTimeout = 5_000
        val clientSocket = Socket()
        val serverSocket = try {
            clientSocket.connect(
                InetSocketAddress("127.0.0.1", server.localPort),
                5_000
            )
            server.accept()
        } catch (e: SocketTimeoutException) {
            assumeTrue(
                "TCP-Loopback in dieser Umgebung blockiert",
                false
            )
            throw e
        }
        val conn = LineConnection(serverSocket)
        val writer = clientSocket.getOutputStream()
        // Normale Zeile geht durch.
        writer.write("HALLO\n".toByteArray())
        writer.flush()
        assertEquals("HALLO", conn.readLine())
        // Endlose Zeile über dem Limit: Verbindung wird
        // geschlossen, kein unbegrenztes Wachstum.
        val big = ByteArray(LineConnection.MAX_LINE_CHARS + 100) {
            'A'.code.toByte()
        }
        writer.write(big)
        writer.flush()
        assertNull(conn.readLine())
        assertFalse(conn.open)
        clientSocket.close()
        server.close()
    }
}
