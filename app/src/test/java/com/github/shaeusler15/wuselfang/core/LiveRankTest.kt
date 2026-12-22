package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Live-Platzierung während der Runde (v0.5.0). */
class LiveRankTest {

    @Test
    fun `Platz aus Punkten aller Spieler`() {
        val scores = mapOf(0 to 47.0, 1 to 60.0, 2 to 30.0, 3 to 47.5)
        val rank = liveRank(scores, ownId = 0)
        assertEquals(3, rank.rank)
        assertEquals(4, rank.totalPlayers)
        assertEquals(47.0, rank.ownScore, 0.001)
        assertFalse(rank.isFirst)
        assertEquals(1, liveRank(scores, ownId = 1).rank)
        assertTrue(liveRank(scores, ownId = 1).isFirst)
        assertEquals(4, liveRank(scores, ownId = 2).rank)
    }

    @Test
    fun `Gleichstand gleicher Platz kein Tiebreaker`() {
        val scores = mapOf(0 to 50.0, 1 to 50.0, 2 to 50.0, 3 to 10.0)
        assertEquals(1, liveRank(scores, ownId = 0).rank)
        assertEquals(1, liveRank(scores, ownId = 1).rank)
        assertEquals(1, liveRank(scores, ownId = 2).rank)
        // Hinter drei Gleichen kommt Platz 4.
        assertEquals(4, liveRank(scores, ownId = 3).rank)
    }

    @Test
    fun `Einzelspieler und fehlende eigene Punkte`() {
        val solo = liveRank(mapOf(0 to 0.0), ownId = 0)
        assertEquals(1, solo.rank)
        assertEquals(1, solo.totalPlayers)
        // Eigene ID (noch) nicht in der Liste: 0 Punkte, kein Crash.
        val missing = liveRank(mapOf(1 to 20.0, 2 to 5.0), ownId = 0)
        assertEquals(3, missing.rank)
        assertEquals(0.0, missing.ownScore, 0.001)
        val empty = liveRank(emptyMap(), ownId = 0)
        assertEquals(1, empty.rank)
        assertEquals(1, empty.totalPlayers)
    }

    @Test
    fun `Spaeteinsteiger startet mit Median-Punkten`() {
        // Wie im Spiel: Späteinsteiger bekommt Median der Punkte.
        val scores = mapOf(0 to 80.0, 1 to 40.0, 2 to 20.0, 3 to 40.0)
        assertEquals(2, liveRank(scores, ownId = 3).rank)
        assertEquals(2, liveRank(scores, ownId = 1).rank)
    }

    @Test
    fun `Party Gesamtplatz aus bisherigen plus Rundenpunkten`() {
        val previous = mapOf(0 to 100.0, 1 to 120.0, 2 to 60.0)
        val round = mapOf(0 to 50.0, 1 to 10.0, 2 to 80.0)
        // Gesamt: 150 / 130 / 140 -> eigener Platz 1.
        val rank = partyLiveRank(previous, round, ownId = 0)
        assertEquals(1, rank.rank)
        assertEquals(150.0, rank.ownScore, 0.001)
        assertEquals(3, partyLiveRank(previous, round, ownId = 1).rank)
    }

    @Test
    fun `Party erste Runde und Spaeteinsteiger Median`() {
        // Erste Runde: keine bisherigen Punkte.
        val first = partyLiveRank(
            emptyMap(), mapOf(0 to 30.0, 1 to 45.0), ownId = 0
        )
        assertEquals(2, first.rank)
        assertEquals(30.0, first.ownScore, 0.001)

        // Späteinsteiger (ID 9) startet mit Median (60) + Runde.
        val previous = mapOf(0 to 100.0, 1 to 60.0, 2 to 20.0)
        val totals = partyLiveTotals(
            previous, mapOf(0 to 0.0, 1 to 0.0, 2 to 0.0, 9 to 10.0)
        )
        assertEquals(70.0, totals[9]!!, 0.001)
        assertEquals(100.0, totals[0]!!, 0.001)
    }
}
