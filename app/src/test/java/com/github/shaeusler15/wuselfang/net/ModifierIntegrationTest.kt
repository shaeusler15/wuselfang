package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.net.ServerSocket

/**
 * Modifier über echtes TCP: Host-Auswahl erreicht den Client in
 * der Lobby, Änderung wird synchronisiert, Party-Mix-Runde mit
 * Modifiern liefert Insel/Hindernisse/Basisradius im Snapshot.
 */
class ModifierIntegrationTest {

    private val hosts = mutableListOf<HostSession>()
    private val clients = mutableListOf<ClientSession>()

    @After
    fun tearDown() {
        clients.forEach { runCatching { it.leave() } }
        hosts.forEach { runCatching { it.close() } }
        clients.clear()
        hosts.clear()
        Thread.sleep(500) // Executor/Sockets wirklich zu (v0.18.7)
    }

    private fun waitUntil(description: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(25)
        }
        fail("Timeout: $description")
    }

    @Test
    fun `Modifier Auswahl Lobby Sync und Party Runde ueber TCP`() {
        val port = ServerSocket(0).use { it.localPort }
        val host = HostSession(
            PlayerProfile("Hosti", FigureConfig()),
            port = port,
            initialMode = GameModeType.PARTY,
            countdownSeconds = 0.0,
            initialModifiers = ModifierSettings.ALL
        )
        hosts += host
        host.start()
        host.setBotCount(2)
        host.setRoundSeconds(60)

        val client = connectClient(port)
        runWithClient(host, client)
    }

    /** Verbinden mit Wiederholung, falls der Host noch nicht lauscht. */
    private fun connectClient(port: Int): ClientSession {
        val deadline = System.currentTimeMillis() + 10_000
        var attempt = 0
        while (true) {
            val client = ClientSession(
                PlayerProfile("Änna", FigureConfig())
            )
            clients += client
            client.connect(
                if (attempt % 2 == 0) "127.0.0.1" else "::1", port
            )
            attempt++
            val waitDeadline = System.currentTimeMillis() + 3_000
            while (client.state.phase == NetPhase.CONNECTING &&
                System.currentTimeMillis() < waitDeadline
            ) {
                Thread.sleep(25)
            }
            if (client.state.phase == NetPhase.LOBBY) return client
            clients.remove(client)
            runCatching { client.leave() }
            if (System.currentTimeMillis() > deadline) {
                fail("Client konnte sich nicht verbinden")
            }
            Thread.sleep(200)
        }
    }

    private fun runWithClient(host: HostSession, client: ClientSession) {
        waitUntil("Client in Lobby mit allen Modifiern") {
            client.state.phase == NetPhase.LOBBY &&
                client.state.modifiers == ModifierSettings.ALL
        }
        assertEquals(GameModeType.PARTY, client.state.mode)
        assertEquals(ModifierSettings.ALL, host.state.modifiers)

        // Host ändert die Auswahl: Client sieht es per Lobby-Update.
        val selection = ModifierSettings(
            safeIsland = true, obstacles = true, powerUps = true
        )
        host.setModifiers(selection)
        waitUntil("Client übernimmt Modifier-Auswahl") {
            client.state.modifiers == selection
        }

        host.startRound()
        waitUntil("Client läuft mit Snapshot") {
            client.state.phase == NetPhase.RUNNING &&
                client.state.snapshot != null
        }
        // Party-Mix: echter Modus, Modifier bleiben gleich.
        assertTrue(
            client.state.roundMode in GameModeType.playableModes
        )
        assertEquals(selection, client.state.modifiers)
        val snapshot = client.state.snapshot!!
        assertEquals(selection, snapshot.modifiers)
        assertNotNull(snapshot.safeIsland)
        assertTrue(snapshot.obstacles.isNotEmpty())
        assertTrue(snapshot.baseFieldRadius > 0.0)
        assertEquals(
            snapshot.baseFieldRadius, snapshot.fieldRadius, 0.01
        )
        // Arena auch im Client-State (für die UI).
        assertEquals(snapshot.safeIsland, client.state.safeIsland)
        assertEquals(snapshot.obstacles, client.state.obstacles)
        assertEquals(
            snapshot.baseFieldRadius,
            client.state.baseFieldRadius, 0.01
        )
        // Host sieht dieselbe Arena.
        assertEquals(selection, host.state.modifiers)
        assertNotNull(host.state.safeIsland)
        assertTrue(host.state.obstacles.isNotEmpty())
        assertEquals(
            snapshot.obstacles.size, host.state.obstacles.size
        )
        // Effekt-Felder pro Spieler sind da (noch keine aktiv).
        assertTrue(snapshot.players.isNotEmpty())
        assertTrue(snapshot.players.none { it.hasShield })
        assertTrue(snapshot.players.all { it.turboLeft == 0.0 })
    }
}
