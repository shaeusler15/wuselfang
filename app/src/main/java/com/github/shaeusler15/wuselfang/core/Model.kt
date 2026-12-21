package com.github.shaeusler15.wuselfang.core

import kotlin.math.sqrt

/** 2D-Vektor in Weltkoordinaten (Feldmittelpunkt = 0/0). Reines Kotlin. */
data class Vec2(val x: Double, val y: Double) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(factor: Double) = Vec2(x * factor, y * factor)

    val length: Double get() = sqrt(x * x + y * y)

    fun normalized(): Vec2 {
        val len = length
        return if (len < 1e-9) ZERO else Vec2(x / len, y / len)
    }

    /** Begrenzt die Länge auf [maxLength] (für analoge Joystick-Eingaben). */
    fun clamped(maxLength: Double): Vec2 {
        val len = length
        return if (len <= maxLength || len < 1e-9) this else this * (maxLength / len)
    }

    fun distanceTo(other: Vec2): Double = (this - other).length

    companion object {
        val ZERO = Vec2(0.0, 0.0)
    }
}

enum class BodyShape(val label: String) {
    ROUND("Kugelrund"),
    OVAL("Ei"),
    SQUARE("Würfelchen"),
    PEAR("Birne")
}

enum class Ears(val label: String) {
    NONE("Keine"),
    POINTY("Spitzohren"),
    ROUND("Rundohren"),
    HORNS("Hörnchen"),
    ANTENNA("Fühler")
}

enum class Eyes(val label: String) {
    DOTS("Knopfaugen"),
    HAPPY("Frohe Augen"),
    SLEEPY("Schlafaugen"),
    STARS("Sternaugen")
}

enum class Mouth(val label: String) {
    SMILE("Lächeln"),
    OPEN("Staunen"),
    GRIN("Grinsen"),
    CAT("Katzenmund")
}

enum class Accessory(val label: String) {
    NONE("Keins"),
    BOW("Schleife"),
    CAP("Käppi"),
    FLOWER("Blume"),
    GLASSES("Brille"),
    PARTY_HAT("Partyhut")
}

/**
 * Aussehen einer Figur. [bodyColorArgb] ist ein ARGB-Wert als Long,
 * damit die Kernlogik keine Android-Farbklassen braucht.
 *
 * [accessories] darf mehrere Accessoires gleichzeitig enthalten
 * (Simons Wunsch, 2026-12-20); leer bedeutet „keins“.
 * [Accessory.NONE] gehört nie in die Menge.
 */
data class FigureConfig(
    val bodyColorArgb: Long = 0xFFFFB84D,
    val bodyShape: BodyShape = BodyShape.ROUND,
    val ears: Ears = Ears.POINTY,
    val eyes: Eyes = Eyes.DOTS,
    val mouth: Mouth = Mouth.SMILE,
    val accessories: Set<Accessory> = emptySet()
)

/** Körperfarben für den Figur-Editor und den Zufalls-Charakter (ARGB). */
val FIGURE_BODY_COLORS: List<Long> = listOf(
    0xFFFFB84D, // Orange
    0xFFFF8FA3, // Rosa
    0xFF7ED6A5, // Mint
    0xFF6EC6E8, // Himmelblau
    0xFFB39DDB, // Flieder
    0xFFFFF176, // Zitrone
    0xFFFF7043, // Koralle
    0xFFA1887F, // Kakao
    0xFF90A4AE, // Mausgrau
    0xFF4DB6AC  // Türkis
)

data class PlayerProfile(
    val name: String = "Wusel",
    val figure: FigureConfig = FigureConfig()
)

/** Rollen aller Modi (FROZEN/CROWN/BOMB kommen in späteren Sprints dazu). */
enum class Role {
    RUNNER,
    CATCHER,
    FROZEN,
    CROWN,
    BOMB
}

enum class GamePhase {
    RUNNING,
    FINISHED
}

/** Veränderlicher Spielzustand eines Spielers während einer Runde. */
class PlayerState(
    val id: Int,
    val name: String,
    val figure: FigureConfig,
    val isBot: Boolean = false
) {
    var pos: Vec2 = Vec2.ZERO
    var vel: Vec2 = Vec2.ZERO
    var role: Role = Role.RUNNER
    var score: Double = 0.0

    /** Spielzeit (Sekunden), bis zu der der Spieler immun ist. */
    var immuneUntil: Double = 0.0

    /** Spielzeit, bis zu der der Spieler verlangsamt ist (Schrecksekunde). */
    var slowUntil: Double = 0.0

    /** Spielzeit, bis zu der der Dash aktiv ist. */
    var dashUntil: Double = 0.0

    /** Spielzeit, ab der der Dash wieder bereit ist. */
    var dashReadyAt: Double = 0.0

    var connected: Boolean = true

    fun isImmune(now: Double): Boolean = now < immuneUntil
    fun isSlowed(now: Double): Boolean = now < slowUntil
    fun isDashing(now: Double): Boolean = now < dashUntil
    fun dashReady(now: Double): Boolean = now >= dashReadyAt
}

/** Eingabe eines Spielers für einen Simulationsschritt. */
data class PlayerInput(
    val move: Vec2 = Vec2.ZERO,
    val dash: Boolean = false
)

/** Ereignisse, auf die die UI reagieren kann (Haptik, Sound, Hinweise). */
sealed interface GameEvent {
    data class Caught(val catcherId: Int, val caughtId: Int) : GameEvent
    data object RoundOver : GameEvent
}

/** Alle Balance-Werte zentral an einer Stelle (Spec: Konstanten pflegen). */
object Balance {
    /** Radius einer Figur in Weltkoordinaten. */
    const val PLAYER_RADIUS = 4.0

    /** Feldradius bei 4 Spielern; wächst mit sqrt(Spielerzahl / 4). */
    const val FIELD_RADIUS_AT_4_PLAYERS = 55.0

    /** Grundgeschwindigkeit in Weltkoordinaten pro Sekunde. */
    const val BASE_SPEED = 38.0

    /** Fänger sind 6 % schneller (verhindert Endlos-Kiten im Kreis). */
    const val CATCHER_SPEED_FACTOR = 1.06

    /** Berührungsdistanz, ab der ein Fang zählt (großzügig). */
    const val CATCH_DISTANCE = PLAYER_RADIUS * 2 + 0.8

    const val DASH_DURATION_SECONDS = 0.35
    const val DASH_COOLDOWN_SECONDS = 4.0
    const val DASH_SPEED_FACTOR = 1.9

    /** Schrecksekunde: neuer Fänger ist kurz langsam. */
    const val SLOW_SECONDS = 1.2
    const val SLOW_SPEED_FACTOR = 0.45

    /** Immunität des alten Fängers nach einem Fang. */
    const val IMMUNE_SECONDS = 3.0

    const val POINTS_PER_SURVIVAL_SECOND = 1.0
    const val POINTS_PER_CATCH = 15.0

    const val DEFAULT_ROUND_SECONDS = 90.0

    /** Rundendauer: Presets plus freie Einstellung in diesem Bereich. */
    const val MIN_ROUND_SECONDS = 30
    const val MAX_ROUND_SECONDS = 300
    const val ROUND_SECONDS_STEP = 5

    /** Bot-Anzahl im Training: einstellbar, 1 = Duell, 8 = 9 Spieler. */
    const val MIN_TRAINING_BOTS = 1
    const val MAX_TRAINING_BOTS = 8
    const val DEFAULT_TRAINING_BOTS = 5

    /** Bot-Anzahl auf den erlaubten Bereich bringen. */
    fun clampTrainingBots(count: Int): Int =
        count.coerceIn(MIN_TRAINING_BOTS, MAX_TRAINING_BOTS)

    /** Feste Dauer-Presets (bleiben neben der freien Einstellung). */
    val ROUND_SECONDS_PRESETS = listOf(60, 90, 120)

    /** Dauer auf den erlaubten Bereich und 5-Sekunden-Schritte bringen. */
    fun clampRoundSeconds(seconds: Int): Int {
        val clamped = seconds.coerceIn(MIN_ROUND_SECONDS, MAX_ROUND_SECONDS)
        val steps = (clamped - MIN_ROUND_SECONDS + ROUND_SECONDS_STEP / 2) /
            ROUND_SECONDS_STEP
        return MIN_ROUND_SECONDS + steps * ROUND_SECONDS_STEP
    }

    /** Feldradius für [playerCount] Spieler: Fläche pro Spieler konstant. */
    fun fieldRadiusFor(playerCount: Int): Double {
        val n = playerCount.coerceAtLeast(1)
        return FIELD_RADIUS_AT_4_PLAYERS * sqrt(n / 4.0)
    }

    /** Anzahl Fänger im Klassisch-Modus (Spec: ab 7 → 2, ab 13 → 3). */
    fun catcherCountFor(playerCount: Int): Int = when {
        playerCount >= 13 -> 3
        playerCount >= 7 -> 2
        else -> 1
    }
}
