package com.github.shaeusler15.wuselfang.core

import kotlin.random.Random

/**
 * Cheats (Simon, v0.18.5): bewusst ohne Einschränkungen,
 * immer nutzbar – Feilen später. Kommandos stehen NICHT
 * offen in der App, nur Rätsel-Hinweise (Album, Sprech-
 * blasen, Cheats-Gruppe). Intern: docs/CHEATS.md.
 * Gleiches Kommando nochmal = wieder aus.
 */
enum class Cheat(
    val code: String,
    val emoji: String,
    /** Kurzer Name für die dezente Anzeige, wenn aktiv. */
    val label: String,
    /** Vorteilhaft? Für den automatischen Letzten-Cheat. */
    val beneficial: Boolean
) {
    SPEED("flitzebogen", "⚡", "Flitze", true),
    GIANT("riesenwusel", "🦣", "Riese", false),
    TRAIL("schweifspur", "🐾", "Spur", false),
    MINI("winzling", "🐜", "Mini", true),
    GLITTER("glitzerregen", "✨", "Glitzer", false),
    SLOWMO("schneckenzeit", "🐌", "Zeitlupe", true),
    HOP("huepfburg", "🦘", "Hüpfen", true),
    INVISIBLE("tarnkappe", "🫥", "Tarnung", true),
    MAGNET("futtermagnet", "🧲", "Magnet", true),
    GOLD_SNAIL("goldschnecke", "🐌", "Goldschnecke", true);

    companion object {
        fun fromMask(mask: Int?): Set<Cheat> {
            val m = mask ?: return emptySet()
            return entries.filter { m and (1 shl it.ordinal) != 0 }.toSet()
        }
    }

    fun toMaskBit(): Int = 1 shl ordinal
}

fun Set<Cheat>.toCheatMask(): Int =
    fold(0) { acc, cheat -> acc or cheat.toMaskBit() }

object CheatLogic {
    /** Eingabe normalisieren: klein, Umlaute, ohne Leer-/Satzzeichen. */
    fun normalize(input: String): String = input.lowercase()
        .replace("ä", "ae").replace("ö", "oe")
        .replace("ü", "ue").replace("ß", "ss")
        .filter { it.isLetterOrDigit() }

    /** Kommando erkennen (null = keins, dann nur Rätsel-Antwort). */
    fun parse(input: String): Cheat? {
        val normalized = normalize(input)
        if (normalized.isEmpty()) return null
        return Cheat.entries.firstOrNull { it.code == normalized }
    }

    /** An/aus schalten; Rückgabe: neuer Stand + geschalteter Cheat. */
    fun toggle(active: Set<Cheat>, input: String): Pair<Set<Cheat>, Cheat?> {
        val cheat = parse(input) ?: return active to null
        return (if (cheat in active) active - cheat else active + cheat) to cheat
    }

    /** Größenfaktor: Riese doppelt, Mini halb, beides = normal. */
    fun sizeFactor(cheats: Set<Cheat>): Double {
        var factor = 1.0
        if (Cheat.GIANT in cheats) factor *= 2.0
        if (Cheat.MINI in cheats) factor *= 0.5
        return factor
    }

    /** Geschwindigkeitsfaktor: Flitze doppelt, Goldschnecke halb. */
    fun speedFactor(cheats: Set<Cheat>): Double {
        var factor = 1.0
        if (Cheat.SPEED in cheats) factor *= 2.0
        if (Cheat.GOLD_SNAIL in cheats) factor *= 0.5
        return factor
    }

    /** Punktefaktor (Goldschnecke: doppelte Punkte). */
    fun pointsFactor(cheats: Set<Cheat>): Double =
        if (Cheat.GOLD_SNAIL in cheats) 2.0 else 1.0

    /**
     * Rätsel-Hinweise für die App – verraten nie das Kommando
     * selbst, nur Bilder/Reime zum Knobeln.
     */
    val RIDDLES: List<String> = listOf(
        "🏹 Ich fliege wie ein Pfeil, doch hab ich Beine …",
        "🦣 Wer groß ist, wird leicht gesehen …",
        "🐾 Hinter mir bleibt, wo ich war …",
        "🐜 Klein, kleiner, kaum zu fangen …",
        "✨ Es regnet, doch wird nichts nass …",
        "🐌 Die Zeit kriecht, wenn ich es will …",
        "🦘 Die Burg, in der man springt …",
        "🫥 Man sieht mich erst, wenn ich mich rühre …",
        "🧲 Das Futter kommt zu mir geflogen …",
        "🐌 Langsam, aber golden …"
    )

    /** Vorteilhafteste Cheats für den Letzten (keine Anti-Cheats). */
    val BENEFICIAL: List<Cheat> =
        Cheat.entries.filter { it.beneficial }

    /**
     * Letzter der Runde (Simon, v0.18.5): Wer allein die
     * wenigsten Punkte hat, bekommt automatisch einen
     * zufälligen vorteilhaften Cheat – nicht auswählbar.
     * Gleichstand unten = keiner (alle gleichauf).
     * [scores]: Spieler-ID -> Punkte.
     */
    fun lastPlaceId(scores: Map<Int, Double>): Int? {
        if (scores.size < 2) return null
        val min = scores.values.min()
        val lasts = scores.filterValues { it == min }.keys
        return if (lasts.size == 1) lasts.first() else null
    }

    /** Zufälliger vorteilhafter Cheat, möglichst nicht derselbe. */
    fun randomBeneficial(
        random: Random,
        avoid: Cheat? = null
    ): Cheat {
        val pool = BENEFICIAL.filter { it != avoid }
            .ifEmpty { BENEFICIAL }
        return pool[random.nextInt(pool.size)]
    }
}

/**
 * Spur/Schweif: letzte Positionen, Länge ca. 5 Wusel-
 * längen (5 × Durchmesser), älteste faden aus.
 * Reine Logik, testbar ohne Android.
 */
class TrailTracker(
    private val maxLength: Double =
        Balance.PLAYER_RADIUS * 2.0 * 5.0
) {
    private val points = mutableListOf<Vec2>()
    val trail: List<Vec2> get() = points.toList()

    fun update(pos: Vec2) {
        if (points.isEmpty() ||
            points.last().distanceTo(pos) >= 1.5
        ) {
            points += pos
        }
        // Von hinten kürzen, bis die Weglänge passt.
        while (points.size > 2 && pathLength() > maxLength) {
            points.removeAt(0)
        }
        if (points.size > 60) {
            points.subList(0, points.size - 60).clear()
        }
    }

    fun clear() = points.clear()

    private fun pathLength(): Double {
        var sum = 0.0
        for (i in 1 until points.size) {
            sum += points[i].distanceTo(points[i - 1])
        }
        return sum
    }
}
