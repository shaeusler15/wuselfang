package com.github.shaeusler15.wuselfang.core

import kotlin.math.abs

/**
 * Rechteckige Arena (v0.18.5, Simon): Der Kreis verschenkte
 * auf dem Hochformat-Handy viel Platz. Jetzt ein festes
 * Hochformat-Rechteck (Breite:Höhe = 2:3) für alle Geräte –
 * Host und Clients spielen dieselbe Geometrie, unabhängig
 * vom Display. Oben bleibt die HUD-Leiste, unten die
 * Daumenzone; dazwischen füllt die Arena den Bildschirm.
 *
 * [fieldRadius] bleibt die Größen-Einheit (wächst mit der
 * Spielerzahl, Schrumpfen skaliert beide Achsen): Halb-
 * breite 0,80×R, Halbhöhe 1,20×R. Fläche damit ca. 22 %
 * größer als der alte Kreis, Ecken sind echte Spielfläche.
 */
object ArenaShape {
    const val HALF_WIDTH_FACTOR = 0.80
    const val HALF_HEIGHT_FACTOR = 1.20

    fun halfWidth(fieldRadius: Double): Double =
        fieldRadius.coerceAtLeast(0.0) * HALF_WIDTH_FACTOR

    fun halfHeight(fieldRadius: Double): Double =
        fieldRadius.coerceAtLeast(0.0) * HALF_HEIGHT_FACTOR

    /** Punkt in der Arena (mit Rand-Abstand [margin])? */
    fun contains(
        pos: Vec2,
        fieldRadius: Double,
        margin: Double = 0.0
    ): Boolean =
        abs(pos.x) <= halfWidth(fieldRadius) - margin + 1e-9 &&
            abs(pos.y) <= halfHeight(fieldRadius) - margin + 1e-9

    /** Punkt ins Rechteck klemmen (Rand-Gleiten, Ecken inklusive). */
    fun clamp(pos: Vec2, fieldRadius: Double, margin: Double = 0.0): Vec2 {
        val maxX = (halfWidth(fieldRadius) - margin).coerceAtLeast(0.0)
        val maxY = (halfHeight(fieldRadius) - margin).coerceAtLeast(0.0)
        return Vec2(
            pos.x.coerceIn(-maxX, maxX),
            pos.y.coerceIn(-maxY, maxY)
        )
    }

    /**
     * Wie nah am Rand (0 = Mitte, 1 = Rand) – für Bots, die
     * sich nicht in Ecken drängen lassen wollen.
     */
    fun edgeProximity(pos: Vec2, fieldRadius: Double): Double {
        val hw = halfWidth(fieldRadius).coerceAtLeast(1e-9)
        val hh = halfHeight(fieldRadius).coerceAtLeast(1e-9)
        return maxOf(abs(pos.x) / hw, abs(pos.y) / hh)
    }
}
