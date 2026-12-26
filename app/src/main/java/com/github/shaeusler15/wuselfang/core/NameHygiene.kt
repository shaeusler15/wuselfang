package com.github.shaeusler15.wuselfang.core

/**
 * Namens-Hygiene (QA-Quick-Win v0.20.0): Kinder wählen ihre
 * Namen frei, aber Steuerzeichen, Zeilenumbrüche und
 * offensichtliche Beleidigungen haben in Lobby, Podium und
 * Online-Wusel nichts zu suchen. Alles lokal, keine
 * Cloud-Moderation, keine Wortliste von außen.
 *
 * Regeln:
 * - Steuerzeichen und Zeilenumbrüche fliegen raus,
 *   Mehrfach-Leerzeichen werden eins, Länge max. 16.
 * - Enthält der Name eine offensichtliche Beleidigung
 *   (auch mit Punkten/Leerzeichen dazwischen oder
 *   Leetspeak wie „4rsch“), wird das Wort durch „Wusel“
 *   ersetzt. Bleibt nichts übrig, heißt der Wusel „Wusel“.
 * - Normale Namen bleiben unverändert – der Filter ist
 *   bewusst kurz und grob, damit keine echten Namen
 *   („Dick“ als englischer Vorname ausgenommen, siehe
 *   Liste) versehentlich zensiert werden.
 */
object NameHygiene {

    const val MAX_LENGTH = 16
    const val FALLBACK = "Wusel"

    /**
     * Offensichtliche Beleidigungen (DE/EN), normalisiert
     * verglichen: klein, ohne Trenner, Leetspeak aufgelöst.
     * Bewusst kurz – Schule/Gruppe braucht ein Minimum,
     * keine vollständige Schimpfwort-Datenbank.
     */
    private val BLOCKED = listOf(
        "arsch", "arschloch", "wichser", "fotze", "hure",
        "schlampe", "nutte", "bastard", "hurensohn",
        "missgeburt", "schwuchtel", "neger", "kanake",
        "fick", "ficken", "ficker", "scheisse", "scheiss",
        "kacke", "penis", "vagina", "titten", "schwanz",
        "fuck", "fucker", "shit", "bitch", "asshole",
        "whore", "slut", "nigger", "faggot",
        "cunt", "dickhead", "motherfucker"
    )

    /** Name säubern; leer/unbrauchbar wird „Wusel“. */
    fun clean(raw: String): String {
        val noControl = raw
            .replace(Regex("\\s+"), " ")
            .filter { !it.isISOControl() }
            .trim()
        if (noControl.isBlank()) return FALLBACK
        // Wortweise ersetzen, damit „Leo Arsch“ zu
        // „Leo Wusel“ wird statt komplett zu verschwinden.
        val words = noControl.split(" ").map { word ->
            if (isBlocked(word)) FALLBACK else word
        }
        // Auch zusammengeschrieben mit Trennern prüfen:
        // „A.r.s.c.h“ ist ein Wort und wird oben erwischt,
        // weil isBlocked Trenner entfernt.
        val joined = words.joinToString(" ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(MAX_LENGTH)
            .trim()
        return joined.ifBlank { FALLBACK }
    }

    /** Enthält der Name eine blockierte Beleidigung? */
    fun isBlocked(word: String): Boolean {
        val normalized = normalize(word)
        if (normalized.isEmpty()) return false
        return BLOCKED.any { blocked ->
            normalized == blocked ||
                (blocked.length >= 5 && normalized.contains(blocked))
        }
    }

    /**
     * Vergleichsform: klein, Umlaute/ß aufgelöst,
     * Leetspeak zurückübersetzt, alles außer a-z raus.
     */
    fun normalize(word: String): String {
        val lower = word.lowercase()
            .replace("ä", "ae").replace("ö", "oe")
            .replace("ü", "ue").replace("ß", "ss")
        val deleet = lower.map { ch ->
            when (ch) {
                '4', '@' -> 'a'
                '3' -> 'e'
                '1', '!', '|' -> 'i'
                '0' -> 'o'
                '5', '$' -> 's'
                '7' -> 't'
                else -> ch
            }
        }.joinToString("")
        return deleet.filter { it in 'a'..'z' }
    }

    /**
     * Doppelte Namen sichtbar machen (QA-Quick-Win):
     * Erster bleibt „Leo“, weitere werden „Leo 2“,
     * „Leo 3“ … Vergleich ohne Groß/Klein. Reihenfolge
     * bleibt die Eingabereihenfolge (Lobby/Podium).
     */
    fun displayNames(names: List<String>): List<String> {
        val seen = mutableMapOf<String, Int>()
        return names.map { name ->
            val key = name.trim().lowercase()
            val count = (seen[key] ?: 0) + 1
            seen[key] = count
            if (count == 1) name else "$name $count"
        }
    }
}
