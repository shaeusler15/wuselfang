package com.github.shaeusler15.wuselfang.core

import kotlin.random.Random

/**
 * Party-Mix (Sprint 4): Jede Runde ein anderer der fünf Modi,
 * Punkte zählen zur Gesamtrangliste zusammen. Die Reihenfolge
 * ist zufällig ohne direkte Wiederholung (entschieden Sprint 4).
 * Kein festes Party-Ende – gespielt wird, bis man zur Lobby
 * zurückgeht (dann wird die Party zurückgesetzt).
 *
 * Reines Kotlin, damit Training, Host und Tests dieselbe Logik
 * nutzen. Spieler werden über ihre ID geführt (Bots haben in
 * Training und LAN stabile IDs).
 */
class PartySession(
    private val random: Random = Random.Default
) {
    /** Laufende Rundennummer (1-basiert). */
    var roundNumber: Int = 1
        private set

    /** Modus der laufenden Runde. */
    var currentMode: GameModeType =
        GameModeType.playableModes.random(random)
        private set

    /** Modus der nächsten Runde (nach Rundenende angekündigt). */
    var nextMode: GameModeType? = null
        private set

    private val totals = mutableMapOf<Int, Double>()

    /** Gesamtpunkte aller Party-Spieler (Kopie). */
    fun totals(): Map<Int, Double> = totals.toMap()

    fun totalFor(playerId: Int): Double = totals[playerId] ?: 0.0

    /** Gesamtrangliste: (Spieler-ID, Gesamtpunkte), beste zuerst. */
    fun totalRanking(): List<Pair<Int, Double>> =
        totals.entries
            .map { it.key to it.value }
            .sortedByDescending { it.second }

    /**
     * Spieler zur Party aufnehmen (Start oder Späteinsteiger).
     * Neue Spieler starten mit den Median-Gesamtpunkten, damit
     * es fair bleibt; bekannte Spieler behalten ihre Punkte.
     */
    fun ensurePlayer(playerId: Int) {
        if (playerId in totals) return
        val scores = totals.values.sorted()
        totals[playerId] = if (scores.isEmpty()) {
            0.0
        } else {
            scores[scores.size / 2]
        }
    }

    /** Spieler verlässt die Party: fällt aus der Gesamtrangliste. */
    fun removePlayer(playerId: Int) {
        totals.remove(playerId)
    }

    /**
     * Rundenpunkte zur Gesamtrangliste addieren und den nächsten
     * Modus wählen (zufällig, nie derselbe wie gerade).
     * Rückgabe: der angekündigte nächste Modus.
     *
     * Noch unbekannte Spieler starten mit dem Median der
     * Gesamtpunkte VOR dieser Runde (erste Runde: 0) – wie
     * Späteinsteiger über [ensurePlayer]. Der Median wird einmal
     * vor dem Addieren bestimmt: Würde man jeden neuen Spieler
     * einzeln per [ensurePlayer] aufnehmen, bekäme schon der
     * zweite Spieler den Median inklusive der gerade addierten
     * Rundenpunkte des ersten und die Gesamtpunkte liefen davon.
     */
    fun recordRound(scores: Map<Int, Double>): GameModeType {
        val knownScores = totals.values.sorted()
        val startForNew = if (knownScores.isEmpty()) {
            0.0
        } else {
            knownScores[knownScores.size / 2]
        }
        scores.forEach { (id, score) ->
            totals[id] = (totals[id] ?: startForNew) + score
        }
        val next = GameModeType.playableModes
            .filter { it != currentMode }
            .random(random)
        nextMode = next
        return next
    }

    /** Nächste Party-Runde starten (Modus wechselt). */
    fun advance() {
        currentMode = nextMode ?: GameModeType.playableModes
            .filter { it != currentMode }
            .random(random)
        nextMode = null
        roundNumber++
    }
}
