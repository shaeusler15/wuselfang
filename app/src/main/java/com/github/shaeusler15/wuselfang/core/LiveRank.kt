package com.github.shaeusler15.wuselfang.core

/**
 * Live-Platzierung während der Runde (Simons Wunsch, v0.5.0:
 * „der aktuelle Platz soll während des Spiels auch zu sehen sein“).
 * Reine Logik, lokal aus den Punkten aller Spieler berechnet –
 * Snapshots enthalten bereits alle Punktestände, kein Protokoll-
 * Zusatz nötig.
 *
 * Gleichstand = gleicher Platz (kein Tiebreaker, wie auf dem
 * Podium): Platz = 1 + Anzahl Spieler mit echt mehr Punkten.
 */
data class LiveRank(
    /** Eigener Platz, 1 = vorne (bei Gleichstand geteilt). */
    val rank: Int,
    /** Spieler insgesamt in der Wertung. */
    val totalPlayers: Int,
    /** Eigene Punkte (Runden- bzw. Gesamtpunkte). */
    val ownScore: Double
) {
    val isFirst: Boolean get() = rank == 1
}

/** Platz von [ownId] in [scores] (Spieler-ID → Punkte). */
fun liveRank(scores: Map<Int, Double>, ownId: Int): LiveRank {
    val ownScore = scores[ownId] ?: 0.0
    val ahead = scores.values.count { it > ownScore }
    return LiveRank(
        rank = ahead + 1,
        totalPlayers = scores.size.coerceAtLeast(1),
        ownScore = ownScore
    )
}

/**
 * Gesamtpunkte für die Party-Live-Anzeige: bisherige Gesamtpunkte
 * plus aktuelle Rundenpunkte. Wer neu dazukommt (Späteinsteiger,
 * nicht in [previousTotals]), startet mit dem Median der bisherigen
 * Gesamtpunkte – gleiche Regel wie in der PartySession. Ohne
 * bisherige Punkte (erste Party-Runde) zählen nur die Rundenpunkte.
 */
fun partyLiveTotals(
    previousTotals: Map<Int, Double>,
    roundScores: Map<Int, Double>
): Map<Int, Double> {
    val sortedPrevious = previousTotals.values.sorted()
    val median = if (sortedPrevious.isEmpty()) {
        0.0
    } else {
        sortedPrevious[sortedPrevious.size / 2]
    }
    return roundScores.mapValues { (id, roundScore) ->
        (previousTotals[id] ?: median) + roundScore
    }
}

/** Gesamt-Platz im Party-Mix (bisherige Gesamt- + Rundenpunkte). */
fun partyLiveRank(
    previousTotals: Map<Int, Double>,
    roundScores: Map<Int, Double>,
    ownId: Int
): LiveRank = liveRank(partyLiveTotals(previousTotals, roundScores), ownId)
