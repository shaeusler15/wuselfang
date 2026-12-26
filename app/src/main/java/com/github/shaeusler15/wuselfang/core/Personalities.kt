package com.github.shaeusler15.wuselfang.core

/**
 * Persönlichkeiten (Korrektur Simon, 2026-12-25):
 * Die Persönlichkeit bestimmt NUR Verhalten – Sprechblasen,
 * Sprüche, Lieblingstrick, Animationen und Reaktionen.
 * Sie bestimmt NIEMALS das Aussehen: Farbe, Körperform,
 * Ohren, Augen, Mund und Accessoires kommen allein aus der
 * nutzerkonfigurierten Wusel-Gestalt ([FigureConfig]) und
 * ändern sich beim Persönlichkeitswechsel nicht.
 *
 * Bis v0.15.0 hießen die acht Einträge „Charaktere“ und
 * waren Tiere (Wusel, Hase, Katze, Fuchs, Panda, Frosch,
 * Eule, Dino), die Ohren/Schnauze/Patches mitbestimmten.
 * Das war zu viel Interpretation. Die Reihenfolge (Ordinal)
 * bleibt deshalb exakt die alte, damit gespeicherte
 * Auswahlen und alte Protokoll-Felder (`c<ordinal>`) auf die
 * neue Persönlichkeit zeigen:
 *
 * WUSEL→FROEHLICH, HASE→SCHUECHTERN, KATZE→NEUGIERIG,
 * FUCHS→FRECH, PANDA→RUHIG, FROSCH→ALBERN,
 * EULE→VERTRAEUMT, DINO→MUTIG.
 *
 * Erweiterbar angelegt (docs/PERSOENLICHKEITEN.md): Neue
 * Persönlichkeiten sind ein Eintrag hier (Sprüche/Trick als
 * Daten), Zeichnung bleibt in ui/FigureDrawing.kt und
 * kennt keine Persönlichkeit.
 */

/** Wie der Lieblingstrick animiert wird (nur Bewegung). */
enum class TrickStyle {
    /** Voller Purzelbaum/Kreisel. */
    SPIN,

    /** Sanftes Wiegen hin und her. */
    SWAY,

    /** Fröhliches Hüpfen ohne Drehung. */
    BOUNCE
}

enum class Personality(
    val label: String,
    val emoji: String,
    /** Persönlichkeit in einem Satz (Wusel-Bereich). */
    val description: String,
    /** Lieblingstrick, wenn man ihn antippt/lange streichelt. */
    val trickName: String,
    val trickSaying: String,
    val trickStyle: TrickStyle,
    /** Streicheln macht schläfrig-glücklich. */
    val petSaying: String,
    /** Versteckte Reaktion (3× schnell antippen). */
    val hiddenSaying: String,
    val idleSayings: List<String>,
    val tapSayings: List<String>
) {
    // Ordinal 0 – alt: WUSEL.
    FROEHLICH(
        "Fröhlich", "🌼",
        "Flink, fröhlich und immer bereit zum Flitzen.",
        "Purzelbaum", "Wheee, Purzelbaum! 🤸✨",
        TrickStyle.SPIN,
        "Mmmh … Streicheln ist das Beste … 😌💖",
        "Hihi, du hast meinen Kitzelpunkt gefunden! 🤭",
        listOf(
            "Ich übe schon mal Flitzen … 💨",
            "Fang mich doch! 😜",
            "Heute fühle ich mich superschnell! 🚀",
            "🏹 Ich fliege wie ein Pfeil, doch hab ich Beine …"
        ),
        listOf("Hihi, das kitzelt! 💖", "Nochmal! Nochmal! 🎉")
    ),

    // Ordinal 1 – alt: HASE.
    SCHUECHTERN(
        "Schüchtern", "🌸",
        "Sanft und leise, braucht ein bisschen Mut – dann hoppelt er los.",
        "Kleiner Mut-Hopser", "Hopp … ich trau mich! 🌸✨",
        TrickStyle.BOUNCE,
        "Oh … so gemütlich … danke … 😌💖",
        "Psst … du bist mein Lieblingsmensch. 🌸💖",
        listOf(
            "Ob heute jemand mit mir spielt? 🌼",
            "Leise hopsen macht gute Laune … 🌸",
            "Ich höre alles, ganz leise … 👂",
            "🐜 Klein, kleiner, kaum zu fangen …"
        ),
        listOf(
            "Huch! Das kitzelt … hihi. 🌸",
            "Danke, dass du da bist. 💖"
        )
    ),

    // Ordinal 2 – alt: KATZE.
    NEUGIERIG(
        "Neugierig", "🔍",
        "Neugierig und wach, will alles entdecken und ausprobieren.",
        "Entdecker-Kreisel", "Schau mal! Ich dreh mich im Kreis! 🔍🌀",
        TrickStyle.SPIN,
        "Mmmh … nicht aufhören … 😌💖",
        "Geheimnis: Ich hab dich total lieb. 🔍💖",
        listOf(
            "Was ist denn da drüben? 🔍",
            "Ich übe mein leises Anschleichen … 🐾",
            "Heute entdecke ich was Neues! ✨",
            "🧲 Das Futter kommt zu mir geflogen …"
        ),
        listOf(
            "Hihi! Nochmal streicheln! 💖",
            "Du bist lieb. Erzähl mir was! 🌼"
        )
    ),

    // Ordinal 3 – alt: FUCHS.
    FRECH(
        "Frech", "😜",
        "Schlau und frech, kennt jedes Versteck.",
        "Frech-Wirbel", "Schau, wie ich wirble! 😜✨",
        TrickStyle.SPIN,
        "Mmmh, das mag ich … 😌💖",
        "Psst … du bist mein bester Freund. 😜🤫",
        listOf(
            "Ich kenne ein Versteck … 🌲",
            "Schlau und schnell, das bin ich! 😜",
            "Fang mich doch – wenn du kannst! 😏",
            "🫥 Man sieht mich erst, wenn ich mich rühre …"
        ),
        listOf(
            "Hihi, erwischt! 😜",
            "Du hast mich gefunden! 💖"
        )
    ),

    // Ordinal 4 – alt: PANDA.
    RUHIG(
        "Ruhig", "🌿",
        "Ruhig und knuddelig, liebt Pausen und Gemütlichkeit.",
        "Kuller-Rolle", "Kuller-kuller … Plumps! 🌿✨",
        TrickStyle.SPIN,
        "Brummm … sooo gemütlich … 🌿😌",
        "Du bist mein Lieblings-Knuddelmensch. 🌿💖",
        listOf(
            "Erst eine Pause, dann Flitzen. 🌿",
            "Gemütlich ist auch schnell genug. 😌",
            "Ich träume von einer Hängematte … 🌿",
            "🐌 Langsam, aber golden …"
        ),
        listOf(
            "Brummel-brummel, danke! 🌿",
            "Knuddeln geht immer! 💖"
        )
    ),

    // Ordinal 5 – alt: FROSCH.
    ALBERN(
        "Albern", "🤪",
        "Albern und sprungstark, lacht über jeden Quatsch.",
        "Albern-Sprung", "Hüpf-hüpf! Riesensprung! 🤪💦",
        TrickStyle.BOUNCE,
        "Hihi … sooo entspannt … 🤪😌",
        "Hahaha! Du bist mein Lieblingsmensch! 🤪💖",
        listOf(
            "Heute wird gehüpft und gelacht! 🤪",
            "Pfützen sind die besten Spielplätze! 💦",
            "Ich übe meinen Weitsprung … 🏅",
            "🦘 Die Burg, in der man springt …"
        ),
        listOf(
            "Hihi, das kitzelt! 🤪",
            "Hüpf-hüpf, nochmal! 💖"
        )
    ),

    // Ordinal 6 – alt: EULE.
    VERTRAEUMT(
        "Verträumt", "💭",
        "Verträumt und wachsam, denkt an Sterne und Geschichten.",
        "Traum-Wiegen", "Schau: Ich wiege mich wie im Traum … 💭🌀",
        TrickStyle.SWAY,
        "Mmmh … so schön ruhig … 💭😌",
        "Ich hab dich schon lange lieb. 💭💖",
        listOf(
            "Ich sehe dich … 👀",
            "Nachts träume ich am schönsten. 🌙",
            "Leise flitzen, schön träumen. 💭",
            "✨ Es regnet, doch wird nichts nass …"
        ),
        listOf(
            "Hihi, das kitzelt … 💭",
            "Danke, lieber Mensch. 💖"
        )
    ),

    // Ordinal 7 – alt: DINO.
    MUTIG(
        "Mutig", "⭐",
        "Stark, mutig und lieb, stampft fröhlich durch die Arena.",
        "Mut-Stampf-Tanz", "Stampf-stampf! Mut-Tanz! ⭐🎵",
        TrickStyle.BOUNCE,
        "Mmmh … mutig sein macht müde und glücklich. ⭐😌",
        "Das heißt: Ich mag dich! ⭐💖",
        listOf(
            "Ich bin mutig und lieb! ⭐",
            "Stampfen macht stark! 💪",
            "Zusammen schaffen wir alles! ✨",
            "🦣 Wer groß ist, wird leicht gesehen …"
        ),
        listOf(
            "Haha! Das kitzelt! ⭐",
            "Mutige Wusel mögen Streicheln! 💖"
        )
    );

    val displayName: String get() = "$label $emoji"

    /**
     * Name der alten Tier-Charaktere (bis v0.15.0) für
     * dieselbe Auswahl. Wird noch geschrieben, damit ein
     * Downgrade auf die alte Version die Auswahl wiederfindet.
     */
    val legacyName: String get() = LEGACY_NAMES[ordinal]

    companion object {
        val DEFAULT = FROEHLICH

        /**
         * Alte Charakter-Namen in Ordinal-Reihenfolge
         * (v0.15.0). Index = Ordinal der Persönlichkeit.
         */
        val LEGACY_NAMES: List<String> = listOf(
            "WUSEL", "HASE", "KATZE", "FUCHS",
            "PANDA", "FROSCH", "EULE", "DINO"
        )

        /**
         * Gespeicherte Auswahl lesen: neuer Name
         * („FROEHLICH“ …) oder alter Tier-Name („HASE“ …)
         * wird auf die Persönlichkeit migriert. Fehlend/
         * kaputt = Standard, nie Absturz.
         */
        fun fromStored(name: String?): Personality {
            if (name.isNullOrBlank()) return DEFAULT
            entries.firstOrNull { it.name == name }?.let {
                return it
            }
            val legacyIndex = LEGACY_NAMES.indexOf(name)
            return entries.getOrNull(legacyIndex) ?: DEFAULT
        }

        /**
         * Ordinal aus dem Protokoll: Alt (`c<ordinal>`,
         * Tier-Charakter) und neu (`p<ordinal>`,
         * Persönlichkeit) meinen dieselbe Auswahl, weil die
         * Reihenfolge gleich geblieben ist.
         */
        fun fromOrdinal(ordinal: Int?): Personality =
            entries.getOrNull(ordinal ?: -1) ?: DEFAULT
    }
}

object PersonalityLogic {

    /** Tageszeit-Begrüßung: Er merkt sich dich. */
    fun greeting(
        personality: Personality,
        name: String,
        hourOfDay: Int,
        returning: Boolean
    ): String {
        val clean = name.ifBlank { "Wusel" }
        val timePart = when (hourOfDay) {
            in 5..10 -> "Guten Morgen, $clean! ☀️"
            in 11..13 -> "Hallo, $clean! 🌼"
            in 14..17 -> "Schön, dich zu sehen, $clean! 🌈"
            in 18..21 -> "Guten Abend, $clean! 🌇"
            else -> "Noch wach, $clean? 🌙"
        }
        val joy = if (returning) {
            " Ich hab dich vermisst! ${personality.emoji}💖"
        } else {
            " Bereit zum Flitzen? 💨"
        }
        return timePart + joy
    }

    fun idleSaying(personality: Personality, seed: Long): String =
        personality.idleSayings[pick(seed, personality.idleSayings.size)]

    fun tapSaying(personality: Personality, seed: Long): String =
        personality.tapSayings[pick(seed, personality.tapSayings.size)]

    /**
     * Versteckte Reaktion: 3× schnell antippen (innerhalb
     * von [windowMs]) löst die Überraschung aus.
     */
    fun isTripleTap(tapTimesMs: List<Long>, windowMs: Long = 900): Boolean {
        if (tapTimesMs.size < 3) return false
        val lastThree = tapTimesMs.takeLast(3)
        return lastThree.last() - lastThree.first() <= windowMs
    }

    /**
     * Streicheln: genug Wisch-Strecke macht schläfrig-
     * glücklich; noch mehr löst den Lieblingstrick aus.
     */
    enum class PetLevel { NONE, HAPPY, TRICK }

    fun petLevel(strokeDistancePx: Double): PetLevel = when {
        strokeDistancePx >= 900.0 -> PetLevel.TRICK
        strokeDistancePx >= 260.0 -> PetLevel.HAPPY
        else -> PetLevel.NONE
    }

    private fun pick(seed: Long, size: Int): Int {
        val mod = (seed % size).toInt()
        return if (mod < 0) mod + size else mod
    }
}
