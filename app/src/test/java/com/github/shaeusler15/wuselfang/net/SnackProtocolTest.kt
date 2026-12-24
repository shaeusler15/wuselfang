package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.SnackKind
import com.github.shaeusler15.wuselfang.core.Vec2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Naschen 🍓 im LAN-Protokoll (v0.9.0): Leckereien und
 * getragenes Item im Snapshot, neue Events, alte Formate
 * bleiben lesbar (alter Host = kein Futter, alter Client
 * ignoriert die Zusatzfelder/Events, Spiel läuft).
 */
class SnackProtocolTest {

    @Test
    fun `Snapshot uebertraegt Leckereien und getragenes Item`() {
        val snapshot = Protocol.Snapshot(
            time = 20.0, timeLeft = 70.0, fieldRadius = 67.0,
            players = listOf(
                Protocol.SnapPlayer(
                    id = 0, x = 1.0, y = 2.0, vx = 0.0, vy = 0.0,
                    role = Role.RUNNER, score = 12.0,
                    immune = false, slowed = false, dashReadyIn = 0.0,
                    carriedTreat = SnackKind.CAKE
                ),
                Protocol.SnapPlayer(
                    id = 1, x = -5.0, y = 0.0, vx = 0.0, vy = 0.0,
                    role = Role.CATCHER, score = 30.0,
                    immune = false, slowed = false, dashReadyIn = 0.0
                )
            ),
            modifiers = ModifierSettings(snacks = true),
            baseFieldRadius = 67.0,
            snacks = listOf(
                Protocol.SnackSnapshot(
                    1, Vec2(3.5, -4.25), SnackKind.BERRY, 12.5
                ),
                Protocol.SnackSnapshot(
                    2, Vec2(-10.0, 8.0), SnackKind.COOKIE, 20.0
                ),
                Protocol.SnackSnapshot(
                    3, Vec2(0.0, 15.0), SnackKind.GOLD_BERRY, 9.5,
                    dropped = true
                )
            )
        )
        val decoded = Protocol.decode(
            Protocol.encode(Protocol.Message.Snap(snapshot))
        ) as Protocol.Message.Snap
        assertEquals(snapshot, decoded.snapshot)
    }

    @Test
    fun `Naschen Events Roundtrip`() {
        val snack = Protocol.Message.SnackEaten(2, SnackKind.APPLE, 2.0)
        assertEquals(snack, Protocol.decode(Protocol.encode(snack)))
        val treat = Protocol.Message.TreatPickedUp(
            1, SnackKind.CAKE, 5.0, stolen = true
        )
        assertEquals(treat, Protocol.decode(Protocol.encode(treat)))
        val drop = Protocol.Message.TreatDropped(1, SnackKind.CAKE)
        assertEquals(drop, Protocol.decode(Protocol.encode(drop)))
    }

    @Test
    fun `Alter Host ohne Futter bleibt lesbar`() {
        // Snapshot wie vor v0.9.0 (ohne Snack-Feld, Spieler ohne
        // Item-Feld): kein Futter, kein getragenes Item.
        val snap = Protocol.decode(
            "SNAP|10.000|80.000|55.000|" +
                "1,0.000,0.000,0.000,0.000,0,5.000,0,0,0.000,0.500" +
                "|0|55.000|-|-|-"
        ) as Protocol.Message.Snap
        assertTrue(snap.snapshot.snacks.isEmpty())
        assertNull(snap.snapshot.players.single().carriedTreat)
    }

    @Test
    fun `Kaputte Snack Eintraege crashen nicht`() {
        val snap = Protocol.decode(
            "SNAP|10.000|80.000|55.000|" +
                "1,0.000,0.000,0.000,0.000,0,5.000,0,0,0.000" +
                "|16|55.000|-|-|-|" +
                "1,0,3.000,4.000,10.000,0;kaputt;2,99,0,0,5,0;" +
                "3,4,1.000,1.000,8.000,1"
        ) as Protocol.Message.Snap
        // Nur die zwei gültigen Leckereien bleiben.
        assertEquals(2, snap.snapshot.snacks.size)
        assertEquals(SnackKind.BERRY, snap.snapshot.snacks[0].kind)
        assertEquals(SnackKind.CAKE, snap.snapshot.snacks[1].kind)
        assertTrue(snap.snapshot.snacks[1].dropped)
        assertTrue(snap.snapshot.modifiers.snacks)
    }

    @Test
    fun `Rangliste uebertraegt Nasch-Statistik, alte bleibt lesbar`() {
        val end = Protocol.Message.End(
            ranking = listOf(
                Protocol.RankEntry(
                    id = 0, score = 100.0,
                    snacksEaten = 17, snackPoints = 31.0,
                    treatsCollected = 2, treatsStolen = 1
                )
            )
        )
        val decoded = Protocol.decode(Protocol.encode(end))
            as Protocol.Message.End
        assertEquals(end.ranking, decoded.ranking)
    }
}
