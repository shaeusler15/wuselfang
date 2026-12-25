package com.github.shaeusler15.wuselfang.core

/**
 * Charaktere (v0.15.0, Simon: „Alle Ideen mit einbauen“):
 * Jeder Wusel ist ein Charakter mit eigener Persönlichkeit,
 * eigenen Sprüchen und einem Lieblingstrick – wie ein
 * Lieblingskuscheltier, das einen wiedererkennt.
 *
 * Erweiterbar angelegt (docs/CHARAKTERE.md): Persönlichkeit
 * steht als Daten hier, Zeichnung in ui/FigureDrawing.kt
 * und ui/CharacterStage.kt, Kleidung/Zimmer später als
 * zusätzliche Felder, ohne die Auswahl zu brechen.
 * Charakterwahl ist bewusst (kein Zufall), Farben und
 * Accessoires bleiben frei kombinierbar.
 */
enum class CharacterKind(
    val label: String,
    val emoji: String,
    /** Persönlichkeit in einem Satz (Wusel-Bereich). */
    val personality: String,
    /** Lieblingstrick, wenn man ihn antippt/lange streichelt. */
    val trickName: String,
    val trickSaying: String,
    /** Streicheln macht schläfrig-glücklich. */
    val petSaying: String,
    /** Versteckte Reaktion (3× schnell antippen). */
    val hiddenSaying: String,
    val idleSayings: List<String>,
    val tapSayings: List<String>
) {
    WUSEL(
        "Wusel", "🐾",
        "Flink, fröhlich und immer bereit zum Flitzen.",
        "Purzelbaum", "Wheee, Purzelbaum! 🤸✨",
        "Mmmh … Streicheln ist das Beste … 😌💖",
        "Hihi, du hast meinen Kitzelpunkt gefunden! 🤭",
        listOf(
            "Ich übe schon mal Flitzen … 💨",
            "Fang mich doch! 😜",
            "Heute fühle ich mich superschnell! 🚀"
        ),
        listOf("Hihi, das kitzelt! 💖", "Nochmal! Nochmal! 🎉")
    ),
    HASE(
        "Hase", "🐰",
        "Sanft und hoppelig, liebt Möhren und Wiesen.",
        "Doppelhopser", "Hopp-hopp! Doppelhopser! 🐰🥕",
        "Schnurr … äh, mümmel … so gemütlich … 😌",
        "Meine Ohren wackeln vor Freude! 🐰💖",
        listOf(
            "Ob es heute Möhren gibt? 🥕",
            "Hoppsen macht gute Laune! 🌼",
            "Meine Ohren hören alles! 👂"
        ),
        listOf("Hopp! Das kitzelt an den Ohren! 🐰", "Mümmel-mümmel, danke! 💖")
    ),
    KATZE(
        "Katze", "🐱",
        "Neugierig und schnurrig, jagt am liebsten Bälle.",
        "Schnurr-Kreisel", "Miau! Ich dreh mich im Kreis! 🐱🌀",
        "Schnurrrrrr … nicht aufhören … 😻",
        "Miau! Geheimnis: Ich liebe dich. 🐱💖",
        listOf(
            "Miau. Hast du einen Ball gesehen? 🧶",
            "Ich übe mein leises Anschleichen … 🐾",
            "Sonne ist mein Lieblingsplatz. ☀️"
        ),
        listOf("Miau! Nochmal streicheln! 😻", "Schnurr … du bist lieb. 💖")
    ),
    FUCHS(
        "Fuchs", "🦊",
        "Schlau und flink, kennt jedes Versteck.",
        "Schwanz-Wirbel", "Schau, mein Schwanz wirbelt! 🦊✨",
        "Mmmh, das mag mein Fell … 😌🦊",
        "Psst … du bist mein bester Freund. 🦊🤫",
        listOf(
            "Ich kenne ein Versteck im Wald … 🌲",
            "Schlau und schnell, das bin ich! 🦊",
            "Fang mich doch – wenn du kannst! 😏"
        ),
        listOf("Hihi, mein Schwanz wedelt! 🦊", "Du hast mich erwischt! 💖")
    ),
    PANDA(
        "Panda", "🐼",
        "Ruhig und knuddelig, liebt Bambus und Pausen.",
        "Kuller-Rolle", "Kuller-kuller … Plumps! 🐼🎋",
        "Brummm … sooo gemütlich … 🐼😌",
        "Du bist mein Lieblings-Knuddelmensch. 🐼💖",
        listOf(
            "Erst Bambus, dann Flitzen. 🎋",
            "Gemütlich ist auch schnell genug. 🐼",
            "Ich träume von einer Hängematte … 🌿"
        ),
        listOf("Brummel-brummel, danke! 🐼", "Knuddeln geht immer! 💖")
    ),
    FROSCH(
        "Frosch", "🐸",
        "Fröhlich und sprungstark, liebt Pfützen.",
        "Quak-Sprung", "Quaaak! Riesensprung! 🐸💦",
        "Quak … sooo entspannt … 🐸😌",
        "Quak-quak! Du bist mein Lieblingsmensch! 🐸💖",
        listOf(
            "Quak! Heute wird gehüpft! 🐸",
            "Pfützen sind die besten Spielplätze! 💦",
            "Ich übe meinen Weitsprung … 🏅"
        ),
        listOf("Quak! Das kitzelt! 🐸", "Hüpf-hüpf, nochmal! 💖")
    ),
    EULE(
        "Eule", "🦉",
        "Weise und wachsam, sieht alles – auch nachts.",
        "Kopf-Dreher", "Schau: Kopf rundherum! 🦉🌀",
        "Huuu … so schön ruhig … 🦉😌",
        "Huuu … ich hab dich schon lange lieb. 🦉💖",
        listOf(
            "Huuu … ich sehe dich! 👀",
            "Nachts bin ich am muntersten. 🌙",
            "Weise Wusel flitzen leise. 🦉"
        ),
        listOf("Huuu, das kitzelt an den Federn! 🦉", "Danke, lieber Mensch. 💖")
    ),
    DINO(
        "Dino", "🦖",
        "Stark und lieb, stampft fröhlich durch die Arena.",
        "Stampf-Tanz", "Stampf-stampf! Dino-Tanz! 🦖🎵",
        "Grrr … äh, schnurr … Dino ist glücklich. 🦖😌",
        "Roaaar heißt: Ich mag dich! 🦖💖",
        listOf(
            "Ich bin ein lieber Dino! 🦖",
            "Stampfen macht stark! 💪",
            "Meine Stacheln sind nur Deko. ✨"
        ),
        listOf("Roaaar! Das kitzelt! 🦖", "Dino mag Streicheln! 💖")
    );

    val displayName: String get() = "$label $emoji"

    companion object {
        val DEFAULT = WUSEL

        fun fromStored(name: String?): CharacterKind =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

object CharacterLogic {

    /** Tageszeit-Begrüßung: Er merkt sich dich. */
    fun greeting(
        character: CharacterKind,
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
            " Ich hab dich vermisst! ${character.emoji}💖"
        } else {
            " Bereit zum Flitzen? 💨"
        }
        return timePart + joy
    }

    fun idleSaying(character: CharacterKind, seed: Long): String =
        character.idleSayings[pick(seed, character.idleSayings.size)]

    fun tapSaying(character: CharacterKind, seed: Long): String =
        character.tapSayings[pick(seed, character.tapSayings.size)]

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
