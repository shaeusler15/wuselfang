package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Obstacle
import com.github.shaeusler15.wuselfang.core.ObstacleKind
import com.github.shaeusler15.wuselfang.core.PowerUpKind
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.SafeIsland
import com.github.shaeusler15.wuselfang.core.Vec2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Modifier im LAN-Protokoll: Zusatzfelder in Lobby/Start/
 * Snapshot, neue Events, alte Formate bleiben lesbar
 * (alter Host = keine Modifier, alter Client ignoriert sie).
 */
class ModifierProtocolTest {

    private val island = SafeIsland(Vec2(12.5, -8.25), 11.0)
    private val obstacles = listOf(
        Obstacle(Vec2(-20.0, 10.5), 7.0, ObstacleKind.TREE),
        Obstacle(Vec2(18.25, 22.0), 5.95, ObstacleKind.ROCK)
    )

    @Test
    fun `Lobby uebertraegt Modifier Auswahl`() {
        val lobby = Protocol.Message.Lobby(
            roundSeconds = 90,
            botCount = 2,
            players = listOf(
                Protocol.NetPlayer(
                    0, "Simon", FigureConfig(),
                    isBot = false, isHost = true
                )
            ),
            mode = GameModeType.PARTY,
            modifiers = ModifierSettings.ALL
        )
        assertEquals(lobby, Protocol.decode(Protocol.encode(lobby)))
    }

    @Test
    fun `Start uebertraegt Modifier Insel und Hindernisse`() {
        val start = Protocol.Message.Start(
            roundSeconds = 90,
            fieldRadius = 67.416,
            mode = GameModeType.BOMB,
            partyRound = 2,
            selectedMode = GameModeType.PARTY,
            countdownSeconds = 3.0,
            modifiers = ModifierSettings(
                shrinkingField = true, safeIsland = true,
                obstacles = true, powerUps = false
            ),
            baseFieldRadius = 67.416,
            safeIsland = island,
            obstacles = obstacles
        )
        assertEquals(start, Protocol.decode(Protocol.encode(start)))
    }

    @Test
    fun `Snapshot uebertraegt Arena Powerup und Effekte`() {
        val snapshot = Protocol.Snapshot(
            time = 50.0,
            timeLeft = 40.0,
            fieldRadius = 45.5,
            players = listOf(
                Protocol.SnapPlayer(
                    id = 0, x = 1.0, y = 2.0, vx = 0.0, vy = 0.0,
                    role = Role.RUNNER, score = 12.0,
                    immune = false, slowed = false, dashReadyIn = 0.0,
                    islandProtected = true,
                    islandProtectionLeft = 1.75,
                    islandCooldownLeft = 0.0,
                    turboLeft = 3.5,
                    doublePointsLeft = 8.25,
                    hasShield = true
                ),
                Protocol.SnapPlayer(
                    id = 1, x = -5.0, y = 0.0, vx = 0.0, vy = 0.0,
                    role = Role.CATCHER, score = 30.0,
                    immune = true, slowed = true, dashReadyIn = 1.5,
                    islandCooldownLeft = 1.25
                )
            ),
            modifiers = ModifierSettings.ALL,
            baseFieldRadius = 67.416,
            safeIsland = island,
            obstacles = obstacles,
            powerUp = Protocol.PowerUpSnapshot(
                Vec2(3.5, -14.75), PowerUpKind.SHIELD, 7.5
            )
        )
        val decoded = Protocol.decode(
            Protocol.encode(Protocol.Message.Snap(snapshot))
        ) as Protocol.Message.Snap
        assertEquals(snapshot, decoded.snapshot)
    }

    @Test
    fun `Snapshot ohne Arena uebertraegt leere Modifier Felder`() {
        val snapshot = Protocol.Snapshot(
            time = 1.0, timeLeft = 89.0, fieldRadius = 55.0,
            players = emptyList(),
            baseFieldRadius = 55.0
        )
        val decoded = Protocol.decode(
            Protocol.encode(Protocol.Message.Snap(snapshot))
        ) as Protocol.Message.Snap
        assertEquals(snapshot, decoded.snapshot)
        assertEquals(
            ModifierSettings.NONE, decoded.snapshot.modifiers
        )
        assertNull(decoded.snapshot.safeIsland)
        assertTrue(decoded.snapshot.obstacles.isEmpty())
        assertNull(decoded.snapshot.powerUp)
    }

    @Test
    fun `Alte Formate ohne Modifier bleiben lesbar`() {
        // Alter Host: Lobby ohne Maske, Start ohne Arena,
        // Snapshot ohne Zusatzfelder = keine Modifier.
        val lobby = Protocol.decode("LOBBY|90|2||1|0|0|0")
            as Protocol.Message.Lobby
        assertEquals(ModifierSettings.NONE, lobby.modifiers)

        val start = Protocol.decode("START|90|55.000|0|0|0|3.000")
            as Protocol.Message.Start
        assertEquals(ModifierSettings.NONE, start.modifiers)
        assertEquals(0.0, start.baseFieldRadius, 0.001)
        assertNull(start.safeIsland)
        assertTrue(start.obstacles.isEmpty())

        val snap = Protocol.decode(
            "SNAP|10.000|80.000|55.000|" +
                "1,0.000,0.000,0.000,0.000,0,5.000,0,0,0.000,0.500"
        ) as Protocol.Message.Snap
        assertEquals(ModifierSettings.NONE, snap.snapshot.modifiers)
        assertEquals(55.0, snap.snapshot.baseFieldRadius, 0.001)
        assertNull(snap.snapshot.safeIsland)
        assertTrue(snap.snapshot.obstacles.isEmpty())
        assertNull(snap.snapshot.powerUp)
        val player = snap.snapshot.players.single()
        assertFalse(player.islandProtected)
        assertFalse(player.hasShield)
        assertEquals(0.0, player.turboLeft, 0.001)
        assertEquals(0.0, player.doublePointsLeft, 0.001)
    }

    @Test
    fun `Kaputte Modifier Felder crashen nicht`() {
        // Unbekannte Masken-Bits werden ignoriert, negative Maske
        // bedeutet keine Modifier.
        val lobby = Protocol.decode("LOBBY|90|2||1|0|0|0|255")
            as Protocol.Message.Lobby
        assertEquals(ModifierSettings.ALL, lobby.modifiers)
        val negative = Protocol.decode("LOBBY|90|2||1|0|0|0|-1")
            as Protocol.Message.Lobby
        assertEquals(ModifierSettings.NONE, negative.modifiers)
        val broken = Protocol.decode("LOBBY|90|2||1|0|0|0|kaputt")
            as Protocol.Message.Lobby
        assertEquals(ModifierSettings.NONE, broken.modifiers)

        // Kaputte Arena-Felder: Snapshot bleibt lesbar, Insel/
        // Sternchen fallen weg, kaputte Hindernisse werden
        // übersprungen.
        val snap = Protocol.decode(
            "SNAP|10.000|80.000|55.000|" +
                "1,0.000,0.000,0.000,0.000,0,5.000,0,0,0.000" +
                "|31|kaputt|kaputt|1,2,3,0;kaputt;4,5,6,99|kaputt"
        ) as Protocol.Message.Snap
        assertEquals(ModifierSettings.ALL, snap.snapshot.modifiers)
        assertEquals(55.0, snap.snapshot.baseFieldRadius, 0.001)
        assertNull(snap.snapshot.safeIsland)
        assertEquals(2, snap.snapshot.obstacles.size)
        assertNull(snap.snapshot.powerUp)
    }

    @Test
    fun `Powerup und Schild Events Roundtrip`() {
        PowerUpKind.entries.forEach { kind ->
            val message = Protocol.Message.PowerUpCollected(3, kind)
            assertEquals(
                message, Protocol.decode(Protocol.encode(message))
            )
        }
        val shield = Protocol.Message.ShieldBlocked(1, 2)
        assertEquals(shield, Protocol.decode(Protocol.encode(shield)))
        // Unbekannte Power-up-Art (neuerer Host) wird ignoriert.
        assertNull(Protocol.decode("EVENT|POWERUP|1|99"))
        assertNull(Protocol.decode("EVENT|POWERUP|1|kaputt"))
    }

    @Test
    fun `Neue Zeilen behalten altes Praefix fuer alte Clients`() {
        // Alter Client liest nur die bisherigen Felder: Lobby-,
        // Start- und Snapshot-Anfang müssen gleich aussehen.
        val lobbyLine = Protocol.encode(
            Protocol.Message.Lobby(
                roundSeconds = 90, botCount = 2,
                players = emptyList(),
                modifiers = ModifierSettings.ALL
            )
        )
        assertTrue(lobbyLine.startsWith("LOBBY|90|2||"))
        // Modifier-Maske an alter Stelle, Cheat-Schalter
        // (v0.18.5) als neues Feld hinten dran – alter
        // Client liest nur bis zur Maske.
        assertTrue(lobbyLine.endsWith("|31|1|0|-1"))

        val startLine = Protocol.encode(
            Protocol.Message.Start(
                90, 55.0,
                modifiers = ModifierSettings.ALL,
                baseFieldRadius = 55.0,
                safeIsland = island,
                obstacles = obstacles
            )
        )
        assertTrue(startLine.startsWith("START|90|55.000|"))

        val snapLine = Protocol.encode(
            Protocol.Message.Snap(
                Protocol.Snapshot(
                    time = 1.0, timeLeft = 89.0, fieldRadius = 40.0,
                    players = listOf(
                        Protocol.SnapPlayer(
                            id = 1, x = 0.0, y = 0.0,
                            vx = 0.0, vy = 0.0, role = Role.RUNNER,
                            score = 0.0, immune = false,
                            slowed = false, dashReadyIn = 0.0,
                            hasShield = true
                        )
                    ),
                    modifiers = ModifierSettings.ALL,
                    baseFieldRadius = 55.0,
                    safeIsland = island,
                    obstacles = obstacles
                )
            )
        )
        // Aktueller (geschrumpfter) Radius steht an alter Stelle,
        // alte Clients zeichnen das kleinere Feld automatisch.
        assertTrue(snapLine.startsWith("SNAP|1.000|89.000|40.000|"))
    }
}
