package com.github.shaeusler15.wuselfang.core

import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Lifetime-Punkte (Simons Wunsch, 2026-12-24): Nach jeder
 * Runde zählen die eigenen verdienten Punkte dauerhaft auf
 * ein Lebenszeit-Konto – egal wie viele, nichts geht
 * verloren. Reines Sammel-Gefühl wie bei Magic Sort:
 * keine Shop-Währung, keine Monetarisierung, Bots sammeln
 * nicht aufs eigene Konto.
 */
object LifetimeLogic {

    /** Meilensteine für Sticker-Anbindung. */
    val MILESTONES = listOf(100L, 1_000L, 10_000L)

    /** Verdiente Punkte addieren (nie negativ, nie Abzug). */
    fun add(current: Long, earnedPoints: Int): Long =
        current.coerceAtLeast(0L) + earnedPoints.coerceAtLeast(0)

    /** Neu erreichte Meilensteine zwischen alt und neu. */
    fun newMilestones(before: Long, after: Long): List<Long> =
        MILESTONES.filter { it in (before + 1)..after }

    /**
     * Hochzähl-Animation: Wert bei Fortschritt 0..1 mit
     * sanftem Auslaufen (ease-out), exakt Ziel bei 1.
     */
    fun countUpValue(
        from: Long,
        to: Long,
        progress: Double
    ): Long {
        val p = progress.coerceIn(0.0, 1.0)
        val eased = 1.0 - (1.0 - p).pow(3)
        return from + ((to - from) * eased).roundToLong()
    }

    /** Wie viele Sterne fliegen (mehr Punkte = mehr Sterne). */
    fun flyingStars(earnedPoints: Int): Int = when {
        earnedPoints <= 0 -> 0
        earnedPoints < 30 -> 6
        earnedPoints < 80 -> 10
        else -> 14
    }

    /** Deutsche Tausender-Schreibweise, z. B. 12.345. */
    fun format(points: Long): String =
        "%,d".format(java.util.Locale.GERMANY, points)
}
