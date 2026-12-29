package com.github.shaeusler15.wuselfang.core

import kotlin.math.abs

/**
 * Arena form chosen by the host in the game options (v0.21.0).
 * [RECTANGULAR] is the current full-screen portrait rectangle;
 * [ROUND] is the former circle. The choice is persisted on the
 * host device and synced to every client, so simulation and
 * rendering agree everywhere.
 */
enum class ArenaForm(val label: String, val emoji: String) {
    RECTANGULAR("Eckig", "▭"),
    ROUND("Rund", "⭕");

    val displayName: String get() = "$label $emoji"

    companion object {
        val DEFAULT = RECTANGULAR

        /** Unknown or missing values fall back to rectangular. */
        fun fromStored(name: String?): ArenaForm =
            entries.firstOrNull { it.name == name } ?: DEFAULT

        /** Protocol ordinal; unknown values fall back safely. */
        fun fromOrdinal(ordinal: Int?): ArenaForm =
            entries.getOrNull(ordinal ?: -1) ?: DEFAULT
    }
}

/**
 * Arena geometry. [fieldRadius] stays the size unit (it grows
 * with the player count; shrinking scales the whole form):
 * rectangular half-width 0.80xR and half-height 1.20xR, round
 * radius R in every direction, exactly like the former arena.
 */
object ArenaShape {
    const val HALF_WIDTH_FACTOR = 0.80
    const val HALF_HEIGHT_FACTOR = 1.20

    fun halfWidth(
        fieldRadius: Double,
        form: ArenaForm = ArenaForm.RECTANGULAR
    ): Double = fieldRadius.coerceAtLeast(0.0) *
        if (form == ArenaForm.ROUND) 1.0 else HALF_WIDTH_FACTOR

    fun halfHeight(
        fieldRadius: Double,
        form: ArenaForm = ArenaForm.RECTANGULAR
    ): Double = fieldRadius.coerceAtLeast(0.0) *
        if (form == ArenaForm.ROUND) 1.0 else HALF_HEIGHT_FACTOR

    /** Is the point inside the arena, keeping [margin]? */
    fun contains(
        pos: Vec2,
        fieldRadius: Double,
        margin: Double = 0.0,
        form: ArenaForm = ArenaForm.RECTANGULAR
    ): Boolean = if (form == ArenaForm.ROUND) {
        pos.length <= fieldRadius - margin + 1e-9
    } else {
        abs(pos.x) <= halfWidth(fieldRadius) - margin + 1e-9 &&
            abs(pos.y) <= halfHeight(fieldRadius) - margin + 1e-9
    }

    /** Clamp a point into the arena (wall sliding included). */
    fun clamp(
        pos: Vec2,
        fieldRadius: Double,
        margin: Double = 0.0,
        form: ArenaForm = ArenaForm.RECTANGULAR
    ): Vec2 {
        if (form == ArenaForm.ROUND) {
            val maxLength = (fieldRadius - margin).coerceAtLeast(0.0)
            return if (pos.length > maxLength && pos.length > 0.0) {
                pos.normalized() * maxLength
            } else {
                pos
            }
        }
        val maxX = (halfWidth(fieldRadius) - margin).coerceAtLeast(0.0)
        val maxY = (halfHeight(fieldRadius) - margin).coerceAtLeast(0.0)
        return Vec2(
            pos.x.coerceIn(-maxX, maxX),
            pos.y.coerceIn(-maxY, maxY)
        )
    }

    /**
     * How close to the edge (0 = centre, 1 = edge), used by
     * bots that do not want to be pushed into a corner.
     */
    fun edgeProximity(
        pos: Vec2,
        fieldRadius: Double,
        form: ArenaForm = ArenaForm.RECTANGULAR
    ): Double {
        if (form == ArenaForm.ROUND) {
            return pos.length / fieldRadius.coerceAtLeast(1e-9)
        }
        val hw = halfWidth(fieldRadius).coerceAtLeast(1e-9)
        val hh = halfHeight(fieldRadius).coerceAtLeast(1e-9)
        return maxOf(abs(pos.x) / hw, abs(pos.y) / hh)
    }
}
