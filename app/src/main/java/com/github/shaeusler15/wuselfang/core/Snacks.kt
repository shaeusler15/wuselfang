package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Extra „Naschen 🍓“ (v0.9.0, Simons Idee nach slither.io):
 * Überall in der Arena spawnen laufend kleine Leckereien,
 * Darüberlaufen gibt Punkte. Seltene besondere Items
 * (Goldbeere/Torte) geben 10 Punkte und werden sichtbar
 * getragen – wird der Träger gefangen/berührt, fällt das
 * Item zu Boden und andere können es klauen (5 Punkte).
 *
 * Regeln (kindgerecht einfach, siehe docs/SPEC.md):
 * - Normale Leckereien: Punkte sofort beim Einsammeln.
 * - Besonderes Item: 10 Punkte sofort beim Aufheben vom
 *   Feld, danach trägt man es sichtbar (goldener Ring).
 *   Verlieren kostet keine Punkte, aber wer das gefallene
 *   Item aufhebt, bekommt 5 Klau-Punkte und trägt es dann.
 * - Nur ein besonderes Item gleichzeitig pro Spieler und
 *   höchstens eins in der ganzen Arena (getragen oder auf
 *   dem Feld), damit alle wissen, worum es geht.
 * - Auf dem Freimal geschützt und Versteinerte naschen nicht.
 * - Doppelpunkte verdoppeln auch Nasch-Punkte.
 * - Fang bleibt 15 Punkte wert: Naschen ist Zusatz.
 *
 * Ordinalzahlen werden im Protokoll übertragen – neue
 * Arten hinten anhängen, Reihenfolge nicht ändern.
 */
enum class SnackKind(
    val label: String,
    val emoji: String,
    /** Punkte beim Einsammeln vom Feld. */
    val points: Double,
    /** Besonderes, tragbares/klaubares Item? */
    val special: Boolean = false
) {
    BERRY("Beere", "🍓", 1.0),
    APPLE("Apfel", "🍎", 2.0),
    COOKIE("Keks", "🍪", 3.0),
    GOLD_BERRY("Goldbeere", "✨", 10.0, special = true),
    CAKE("Torte", "🎂", 10.0, special = true);

    val displayName: String get() = "$label $emoji"

    companion object {
        val normalKinds: List<SnackKind> =
            entries.filter { !it.special }
        val specialKinds: List<SnackKind> =
            entries.filter { it.special }

        /** Kaputte/alte Werte fallen auf die Beere zurück. */
        fun fromOrdinal(ordinal: Int?): SnackKind =
            entries.getOrElse(ordinal ?: 0) { BERRY }
    }
}

/** Eine Leckerei auf dem Feld. */
data class FieldSnack(
    val id: Int,
    var pos: Vec2,
    val kind: SnackKind,
    val spawnedAt: Double,
    val expiresAt: Double,
    /**
     * true, wenn ein besonderes Item gerade gefallen ist
     * (Klau-Punkte statt voller Punkte, kurze Lebensdauer).
     */
    val dropped: Boolean = false,
    /** Dieser Spieler darf erst ab [pickupBlockedUntil] aufheben. */
    val pickupBlockedId: Int = -1,
    val pickupBlockedUntil: Double = 0.0
) {
    fun remainingSeconds(now: Double): Double =
        (expiresAt - now).coerceAtLeast(0.0)

    fun canPickUp(playerId: Int, now: Double): Boolean =
        !(playerId == pickupBlockedId && now < pickupBlockedUntil)
}

object SnackLogic {

    /**
     * Ziel-Anzahl normaler Leckereien: Dichte wächst mit
     * Spielerzahl/Arena, bleibt aber übersichtlich.
     * 2 Spieler → 12, 6 → 20, 12 → 32 (Rechteck-Arena).
     */
    fun targetCount(playerCount: Int): Int =
        (8 + 2 * playerCount.coerceAtLeast(1)).coerceIn(10, 32)

    /** Gewichtete Art: Beeren oft, Kekse selten. */
    fun randomNormalKind(random: Random): SnackKind {
        val roll = random.nextDouble()
        return when {
            roll < 0.55 -> SnackKind.BERRY
            roll < 0.85 -> SnackKind.APPLE
            else -> SnackKind.COOKIE
        }
    }

    fun randomSpecialKind(random: Random): SnackKind =
        SnackKind.specialKinds[
            random.nextInt(SnackKind.specialKinds.size)
        ]

    /** Lebensdauer normaler Leckereien (zufällig, slither-artig). */
    fun normalLifetime(random: Random): Double =
        Balance.SNACK_LIFETIME_MIN_SECONDS + random.nextDouble() *
            (Balance.SNACK_LIFETIME_MAX_SECONDS -
                Balance.SNACK_LIFETIME_MIN_SECONDS)

    /**
     * Freie Spawn-Position: im aktuellen Feld, nicht auf dem
     * Freimal, nicht in Hindernissen, nicht direkt auf einer
     * Figur. [clusterCenter] für kleine Häufchen: Position
     * streut um das Zentrum, sonst gleichmäßig über die Fläche
     * (sqrt-Verteilung wie bei Power-ups).
     */
    fun randomSnackPosition(
        fieldRadius: Double,
        obstacles: List<Obstacle>,
        island: SafeIsland?,
        playerPositions: List<Vec2>,
        random: Random,
        clusterCenter: Vec2? = null,
        arenaForm: ArenaForm = ArenaForm.DEFAULT
    ): Vec2? {
        val margin = Balance.PLAYER_RADIUS

        fun ok(pos: Vec2): Boolean {
            if (!ArenaShape.contains(pos, fieldRadius, margin, arenaForm)) {
                return false
            }
            if (island != null && island.contains(pos)) return false
            if (obstacles.any {
                    pos.distanceTo(it.pos) < it.radius + 1.5
                }
            ) {
                return false
            }
            return playerPositions.all {
                pos.distanceTo(it) >= Balance.SNACK_PLAYER_GAP
            }
        }

        repeat(120) {
            val pos = if (clusterCenter != null) {
                val angle = random.nextDouble() * 2.0 * Math.PI
                val dist = random.nextDouble() *
                    Balance.SNACK_CLUSTER_RADIUS
                clusterCenter + Vec2(
                    cos(angle) * dist, sin(angle) * dist
                )
            } else {
                Vec2(
                    (random.nextDouble() * 2 - 1) *
                        (ArenaShape.halfWidth(fieldRadius, arenaForm) - margin),
                    (random.nextDouble() * 2 - 1) *
                        (ArenaShape.halfHeight(fieldRadius, arenaForm) - margin)
                )
            }
            if (ok(pos)) return pos
        }
        return null
    }

    /** Punkte fürs Aufheben (gefallen = Klau-Punkte). */
    fun pickupPoints(snack: FieldSnack): Double =
        if (snack.kind.special && snack.dropped) {
            Balance.TREAT_STEAL_POINTS
        } else {
            snack.kind.points
        }
}
