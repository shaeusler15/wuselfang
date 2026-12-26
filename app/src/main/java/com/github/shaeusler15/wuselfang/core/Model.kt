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
 * Aussehen einer Figur – und NUR das Aussehen.
 * [bodyColorArgb] ist ein ARGB-Wert als Long, damit die
 * Kernlogik keine Android-Farbklassen braucht.
 *
 * [accessories] darf mehrere Accessoires gleichzeitig enthalten
 * (Simons Wunsch, 2026-12-20); leer bedeutet „keins“.
 * [Accessory.NONE] gehört nie in die Menge.
 *
 * Die Persönlichkeit steht bewusst NICHT hier, sondern am
 * Profil ([PlayerProfile.personality]): Sie steuert nur
 * Sprüche/Animationen/Verhalten und darf das Aussehen nie
 * ändern (Korrektur Simon, 2026-12-25). Ein
 * Persönlichkeitswechsel lässt diese Konfiguration und
 * damit alle Zeichenparameter unverändert.
 */
data class FigureConfig(
    val bodyColorArgb: Long = 0xFFFFB84D,
    val bodyShape: BodyShape = BodyShape.ROUND,
    val ears: Ears = Ears.POINTY,
    val eyes: Eyes = Eyes.DOTS,
    val mouth: Mouth = Mouth.SMILE,
    val accessories: Set<Accessory> = emptySet()
)

/** Körperfarben für den Figur-Editor und den Zufalls-Wusel (ARGB). */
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

/**
 * Emojis für den Fang-Effekt (Index = Effekt-ID, wird übertragen/
 * gespeichert, deshalb neue Emojis immer hinten anhängen).
 * 😍 und 💣 auf Simons Wunsch ergänzt (2026-12-21). Jedes Emoji hat
 * seine eigene Signatur-Animation (siehe CatchParticles.kt) –
 * eine generische Stil-Auswahl gibt es nicht mehr.
 */
val CATCH_EFFECT_EMOJIS: List<String> = listOf(
    "⭐", "🎉", "💖", "🫧", "🍀", "🔥", "❄️", "🎈", "🌟", "💥", "😍", "💣"
)

/** Namen der Fang-Effekte, gleiche Reihenfolge wie die Emojis. */
val CATCH_EFFECT_NAMES: List<String> = listOf(
    "Sternenblitz", "Konfetti-Kanone", "Herz-Umarmung",
    "Blasenparty", "Glücks-Regenbogen", "Feuerwerk der Flammen",
    "Eiskristall", "Ballon-Aufstieg", "Großer Stern",
    "Comic-Knall", "Verliebte Umarmung", "Bombe!"
)

/**
 * Persönlicher Fang-Effekt (Simons Wunsch, 2026-12-21): Wenn dieser
 * Spieler jemanden fängt, spielt seine Emoji-Signatur-Animation an
 * der Position des Gefangenen (💣 explodiert wirklich, 😍/💖 umarmt
 * mit Herzen). Jeder stellt seinen Effekt selbst ein; er bleibt
 * über App-Starts gespeichert (anders als der Zufalls-Wusel)
 * und wird im Multiplayer übertragen.
 */
data class CatchEffect(
    val emojiIndex: Int = 0
) {
    val emoji: String
        get() = CATCH_EFFECT_EMOJIS.getOrElse(emojiIndex) { CATCH_EFFECT_EMOJIS[0] }

    val name: String
        get() = CATCH_EFFECT_NAMES.getOrElse(emojiIndex) { CATCH_EFFECT_NAMES[0] }

    /** Auf gültige Werte bringen (kaputte/alte Daten). */
    fun sanitized(): CatchEffect = CatchEffect(
        emojiIndex = emojiIndex.coerceIn(0, CATCH_EFFECT_EMOJIS.lastIndex)
    )
}

data class PlayerProfile(
    val name: String = "Wusel",
    /** Aussehen: vollständig nutzerkonfiguriert. */
    val figure: FigureConfig = FigureConfig(),
    val catchEffect: CatchEffect = CatchEffect(),
    /**
     * Persönlichkeit: nur Sprüche/Tricks/Reaktionen/
     * Verhalten, niemals Aussehen (siehe [Personality]).
     */
    val personality: Personality = Personality.DEFAULT,
    /** Aktive Cheats (v0.18.5, immer nutzbar). */
    val cheats: Set<Cheat> = emptySet()
)

/** Rollen aller Modi (CROWN/BOMB kommen in Sprint 4 dazu). */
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
    val isBot: Boolean = false,
    /** Persönlicher Fang-Effekt dieses Spielers. */
    val catchEffect: CatchEffect = CatchEffect(),
    /** Persönlichkeit (nur Verhalten, kein Aussehen). */
    val personality: Personality = Personality.DEFAULT,
    /** Aktive Cheats des Spielers (v0.18.5). */
    val cheats: Set<Cheat> = emptySet()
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

    /**
     * Automatischer Letzten-Cheat (v0.18.5): zufälliger
     * vorteilhafter Cheat, solange allein Letzter.
     * Host-autoritativ, nicht auswählbar.
     */
    var lastPlaceCheat: Cheat? = null

    /** Alle gerade wirkenden Cheats (eigene + Letzten-Cheat). */
    val effectiveCheats: Set<Cheat>
        get() = if (lastPlaceCheat == null) {
            cheats
        } else {
            cheats + lastPlaceCheat!!
        }

    /** Spur/Schweif-Positionen (Cheat, Host rechnet). */
    val trailTracker = TrailTracker()

    // ---------- Modifier-Zustände (siehe Modifiers.kt) ----------

    /** Steht die Figur gerade physisch auf dem Freimal? */
    var onSafeIsland: Boolean = false

    /**
     * Freimal-Schutz aktiv (max. 3 s): nicht fangbar/infizierbar/
     * versteinbar, Krone nicht klaubar, keine Punkte, keine
     * Bomben-Weitergabe. Danach Schutz weg + sanft rausgeschubst.
     */
    var islandProtected: Boolean = false

    /** Spielzeit, bis zu der der Freimal-Schutz noch gilt. */
    var islandProtectionUntil: Double = 0.0

    /** Spielzeit, ab der das Freimal wieder Schutz geben darf. */
    var islandCooldownUntil: Double = 0.0

    /** Spielzeit, bis zu der der Turbo-Schuh wirkt (+25 %). */
    var turboUntil: Double = 0.0

    /** Spielzeit, bis zu der Doppelpunkte wirken. */
    var doublePointsUntil: Double = 0.0

    /** Schutzschild bereit (prallt den nächsten Fang o. ä. ab). */
    var hasShield: Boolean = false

    /** Kronenklau-Statistik: Sekunden mit Krone / Klau-Aktionen. */
    var crownSeconds: Double = 0.0
    var crownSteals: Int = 0

    /** Bombenfangen-Statistik: erfolgreiche Weitergaben. */
    var bombPasses: Int = 0

    /** Rundenstatistik für Sticker/Titel (v0.8.0). */
    var catches: Int = 0
    /** Wie oft dieser Spieler jemanden versteinert hat (v0.18.4). */
    var freezes: Int = 0
    var frees: Int = 0
    var bombExplosions: Int = 0
    var dashes: Int = 0

    /** Naschen 🍓 (v0.9.0): Statistik + getragenes Item. */
    var snacksEaten: Int = 0
    var snackPoints: Double = 0.0
    var treatsCollected: Int = 0
    var treatsStolen: Int = 0

    /** Besonderes Item, das die Figur sichtbar trägt. */
    var carriedTreat: SnackKind? = null

    /** Rest-Schutzzeit auf dem Freimal in Sekunden (0 = kein Schutz). */
    fun islandProtectionLeft(now: Double): Double =
        if (islandProtected) {
            (islandProtectionUntil - now).coerceAtLeast(0.0)
        } else {
            0.0
        }

    /** Rest-Abklingzeit, bis das Freimal wieder schützt (0 = bereit). */
    fun islandCooldownLeft(now: Double): Double =
        (islandCooldownUntil - now).coerceAtLeast(0.0)

    fun turboLeft(now: Double): Double =
        (turboUntil - now).coerceAtLeast(0.0)

    fun doublePointsLeft(now: Double): Double =
        (doublePointsUntil - now).coerceAtLeast(0.0)

    fun isTurboActive(now: Double): Boolean = now < turboUntil

    fun isDoublePointsActive(now: Double): Boolean =
        now < doublePointsUntil

    /**
     * Aktive Power-up-Effekte mit Restzeiten (für die UI).
     * Schutzschild ohne Restzeit (null), weil er erst beim
     * Abprallen verbraucht wird.
     */
    fun activePowerUps(now: Double): List<ActivePowerUpEffect> {
        val result = mutableListOf<ActivePowerUpEffect>()
        if (isTurboActive(now)) {
            result += ActivePowerUpEffect(
                PowerUpKind.TURBO, turboLeft(now)
            )
        }
        if (hasShield) {
            result += ActivePowerUpEffect(PowerUpKind.SHIELD, null)
        }
        if (isDoublePointsActive(now)) {
            result += ActivePowerUpEffect(
                PowerUpKind.DOUBLE_POINTS, doublePointsLeft(now)
            )
        }
        return result
    }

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
    /**
     * Fang (Klassisch), Infektion oder Versteinern.
     * [frozen] = Versteinern (eigene Stein-Animation +
     * eigener Sound statt Fang-Effekt, Simon v0.18.4).
     */
    data class Caught(
        val catcherId: Int,
        val caughtId: Int,
        val frozen: Boolean = false
    ) : GameEvent

    /** Versteinerter wurde durch Berührung befreit. */
    data class Freed(val rescuerId: Int, val freedId: Int) : GameEvent

    /** Krone geklaut: Effekt des Klauenden an der alten Träger-Figur. */
    data class CrownStolen(val thiefId: Int, val victimId: Int) : GameEvent

    /** Bombe weitergegeben: Effekt des Weitergebenden am Empfänger. */
    data class BombPassed(val fromId: Int, val toId: Int) : GameEvent

    /** Bombe explodiert: immer die 💣-Signatur-Animation. */
    data class BombExploded(val playerId: Int) : GameEvent

    /** Power-up-Sternchen eingesammelt (Art für Sound/Anzeige). */
    data class PowerUpCollected(
        val playerId: Int,
        val kind: PowerUpKind
    ) : GameEvent

    /**
     * Schutzschild hat einen Fang/eine Infektion/ein Versteinern/
     * einen Kronenklau abgeprallt: kein Rollenwechsel, Schild weg,
     * [victimId] hat kurzen Schutz danach.
     */
    data class ShieldBlocked(
        val attackerId: Int,
        val victimId: Int
    ) : GameEvent

    /** Leckerei genascht (Punkte-Popup + Plopp). */
    data class SnackEaten(
        val playerId: Int,
        val kind: SnackKind,
        val points: Double
    ) : GameEvent

    /** Besonderes Item aufgehoben (getragen, klaubar). */
    data class TreatPickedUp(
        val playerId: Int,
        val kind: SnackKind,
        val points: Double,
        /** true = gefallenes Item geklaut (5 statt 10). */
        val stolen: Boolean
    ) : GameEvent

    /** Besonderes Item verloren (fällt zu Boden, klaubar). */
    data class TreatDropped(
        val playerId: Int,
        val kind: SnackKind
    ) : GameEvent

    data object RoundOver : GameEvent
}

/** Warum eine Runde geendet ist (fürs Podium). */
enum class EndReason(val label: String) {
    TIME_UP("Zeit um! ⏰"),
    ALL_INFECTED("Alle infiziert! 🦠"),
    ALL_FROZEN("Alle versteinert! 🗿"),
    TOO_FEW("Zu wenige Wusel übrig! 👋")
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

    /** Versteinern: Punkte fürs Befreien durch Berührung. */
    const val POINTS_PER_RESCUE = 10.0

    /** Infektion: Bonus für den letzten Läufer. */
    const val LAST_RUNNER_BONUS = 30.0

    /** Versteinern: Bonus für Fänger, wenn alle versteinert sind. */
    const val ALL_FROZEN_BONUS = 30.0

    /**
     * Versteinern: Sind alle Läufer versteinert, endet die
     * Runde nicht abrupt, sondern nach dieser kurzen
     * Feier-Pause (v0.12.3, Familien-Feedback: „super schnell
     * zu Ende“). Ein Späteinsteiger kann in der Pause noch
     * befreien und die Runde retten.
     */
    const val ALL_FROZEN_END_DELAY_SECONDS = 2.5

    /** Versteinern: Bonus für Läufer, die bei Zeitablauf frei sind. */
    const val FREE_AT_TIME_UP_BONUS = 10.0

    /** Schutzzeit nach dem Befreien (Versteinern). */
    const val FREED_IMMUNE_SECONDS = 2.0

    /** Kronenklau: Träger sammelt 2/s, alle anderen 0/s. */
    const val CROWN_POINTS_PER_SECOND = 2.0

    /** Kronenklau: Bonus fürs Klauen der Krone. */
    const val POINTS_PER_CROWN_STEAL = 5.0

    /** Kronenklau: Klauschutz für den neuen Träger. */
    const val CROWN_PROTECT_SECONDS = 1.0

    /** Kronenklau-Ausgleich: Träger ist 4 % schneller. */
    const val CROWN_SPEED_FACTOR = 1.04

    /** Bombenfangen: Bonus fürs Weitergeben der Bombe. */
    const val POINTS_PER_BOMB_PASS = 5.0

    /** Bombenfangen: Punktabzug bei Explosion (nie unter 0). */
    const val BOMB_EXPLOSION_PENALTY = 20.0

    /** Bombenfangen: Countdown pro Bombe zufällig in diesem Bereich. */
    const val BOMB_FUSE_MIN_SECONDS = 20.0
    const val BOMB_FUSE_MAX_SECONDS = 35.0

    /** Bombenfangen: Schutz vor sofortiger Rückgabe. */
    const val BOMB_PASS_PROTECT_SECONDS = 0.8

    /** Bombenfangen: Träger ist wie ein Fänger 6 % schneller. */
    const val BOMB_SPEED_FACTOR = CATCHER_SPEED_FACTOR

    const val DEFAULT_ROUND_SECONDS = 90.0

    // ---------- Modifier (siehe Modifiers.kt) ----------

    /** Schrumpfen beginnt bei diesem Zeitanteil der Runde. */
    const val SHRINK_START_FRACTION = 0.5

    /** Feldradius-Faktor am Rundenende beim Schrumpfen (ca. 55 %). */
    const val SHRINK_END_FACTOR = 0.55

    /** Freimal-Insel: Radius (bei kleinem Feld bis zum Minimum). */
    const val SAFE_ISLAND_RADIUS = 11.0
    const val SAFE_ISLAND_MIN_RADIUS = 7.0

    /** Freimal: maximal so lange Schutz am Stück. */
    const val SAFE_ISLAND_MAX_SECONDS = 3.0

    /** Freimal: Abklingzeit, bevor es wieder Schutz gibt. */
    const val SAFE_ISLAND_COOLDOWN_SECONDS = 2.0

    /** Freimal: sanfter Schubs nach draußen bei Schutz-Ende. */
    const val SAFE_ISLAND_PUSH_SPEED = 18.0

    /** Hindernisse: Radius-Bereich (Baum/Stein, feldabhängig). */
    const val OBSTACLE_MIN_RADIUS = 4.5
    const val OBSTACLE_MAX_RADIUS = 7.0

    /** Bot-Steering: ab dieser Extra-Distanz um Hindernisse lenken. */
    const val OBSTACLE_STEER_RANGE = 12.0

    /** Platzierung: Mindestabstand zum Feldrand. */
    const val ARENA_PLACEMENT_MARGIN = 1.5

    /** Power-ups: alle so viele Sekunden ein neues Sternchen. */
    const val POWER_UP_INTERVAL_SECONDS = 15.0

    /** Gnadenfrist bei <2 Spielern (Reconnect, v0.12.1). */
    const val TOO_FEW_GRACE_SECONDS = 12.0

    /** Power-ups: Sternchen verschwindet nach so vielen Sekunden. */
    const val POWER_UP_LIFETIME_SECONDS = 10.0

    /** Power-ups: Einsammel-Distanz (Figurenmitte zum Sternchen). */
    const val POWER_UP_PICKUP_DISTANCE = PLAYER_RADIUS + 2.5

    /** Power-ups: Mindestabstand des Sternchens zu Figuren. */
    const val POWER_UP_PLAYER_GAP = 10.0

    /** Turbo-Schuh: Dauer und Geschwindigkeitsbonus (+25 %). */
    const val TURBO_SECONDS = 5.0
    const val TURBO_SPEED_FACTOR = 1.25

    /** Doppelpunkte: Dauer (Faktor ist fest 2). */
    const val DOUBLE_POINTS_SECONDS = 10.0

    // ---------- Naschen 🍓 (siehe Snacks.kt) ----------

    /** Einsammel-Distanz für Leckereien (Figurenmitte). */
    const val SNACK_PICKUP_DISTANCE = PLAYER_RADIUS + 1.8

    /** Mindestabstand neuer Leckereien zu Figuren. */
    const val SNACK_PLAYER_GAP = 7.0

    /** Streu-Radius kleiner Leckerei-Häufchen. */
    const val SNACK_CLUSTER_RADIUS = 7.0

    /** Lebensdauer normaler Leckereien (zufällig dazwischen). */
    const val SNACK_LIFETIME_MIN_SECONDS = 16.0
    const val SNACK_LIFETIME_MAX_SECONDS = 30.0

    /** Nachschub-Intervall, solange die Ziel-Anzahl fehlt. */
    const val SNACK_SPAWN_INTERVAL_SECONDS = 0.7

    /** Besonderes Item: Spawn-Intervall, wenn keins da ist. */
    const val TREAT_SPAWN_INTERVAL_SECONDS = 24.0

    /** Besonderes Item auf dem Feld verschwindet danach. */
    const val TREAT_LIFETIME_SECONDS = 18.0

    /** Gefallenes Item bleibt so lange klaubar liegen. */
    const val TREAT_DROPPED_LIFETIME_SECONDS = 14.0

    /** Klau-Punkte fürs Aufheben eines gefallenen Items. */
    const val TREAT_STEAL_POINTS = 5.0

    /** Verlierer darf sein Item erst danach wieder aufheben. */
    const val TREAT_DROPPER_BLOCK_SECONDS = 2.5

    /** Kurzer Schutz nach einem Schild-Abpraller. */
    const val SHIELD_PROTECT_SECONDS = 1.5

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
