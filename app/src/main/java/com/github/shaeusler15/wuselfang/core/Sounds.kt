package com.github.shaeusler15.wuselfang.core

import kotlin.math.ceil

/**
 * Synthetisierte Sounds (Sprint 5): keine Audio-Dateien, keine
 * Dependencies. Hier stehen nur die reinen, testbaren Definitionen
 * (Notenfolgen pro Ereignis); die Android-Wiedergabe per AudioTrack
 * liegt in der UI-Schicht (ui/FeedbackPlayer.kt).
 *
 * Ton: niedlich, nicht schrill – Frequenzen bleiben im warmen
 * Bereich, Lautstärken moderat, alles kurz.
 */

/** Wellenform einer Note. NOISE = gefiltertes Rauschen (Boom, Wusch). */
/** VOICE = Formant-Synthese (Stimmklang, siehe SoundPacks.kt). */
enum class Waveform { SINE, TRIANGLE, NOISE, VOICE }

/**
 * Eine Note/Geräusch-Schicht eines Sounds.
 *
 * [freqHz] Startfrequenz, [freqEndHz] optionale Zielfrequenz für
 * einen weichen Glissando-Verlauf (z. B. Blubber steigt, Boom fällt).
 * Bei NOISE ist die Frequenz die ungefähre Rausch-Färbung (tief =
 * dunkles Grollen, hoch = helles Zischen), die Wiedergabe glättet
 * das Rauschen entsprechend.
 */
data class SoundNote(
    val freqHz: Double,
    val startSeconds: Double,
    val durationSeconds: Double,
    val volume: Double = 0.6,
    val waveform: Waveform = Waveform.SINE,
    val freqEndHz: Double = freqHz,
    /** Vokal bei [Waveform.VOICE], sonst null. */
    val vowel: Vowel? = null
) {
    val endSeconds: Double get() = startSeconds + durationSeconds
}

/**
 * Ein kompletter Sound: überlagerte Noten plus Mindestabstand, damit
 * schnelle Wiederholungen (z. B. viele Bot-Fänge) nicht zu Brei werden.
 */
data class SoundDef(
    val name: String,
    val notes: List<SoundNote>,
    val minIntervalSeconds: Double = 0.12
) {
    val durationSeconds: Double
        get() = notes.maxOfOrNull { it.endSeconds } ?: 0.0
}

/** Ereignisse mit eigenem Sound (Fang-Sounds hängen am Effekt). */
enum class SoundId {
    FROZEN,         // Versteinert worden (Stein-Knock, weich)
    FREED,          // Versteinerten befreit
    CROWN,          // Krone geklaut (Fanfare)
    BOMB_PASS,      // Bombe weitergegeben (Piep)
    BOMB_EXPLODE,   // Bombe explodiert (Boom)
    BOMB_TICK,      // Bombe tickt dringend (nur Träger, leise)
    DASH,           // Flitz! (Wusch)
    COUNTDOWN_TICK, // 3… 2… 1…
    COUNTDOWN_GO,   // Los!
    ROUND_END_WIN,  // Podium, eigener Sieg (Jingle)
    ROUND_END,      // Podium, kein Sieg (freundlicher Jingle)
    TIME_TICK,      // letzte 10 Sekunden (leises Ticken)
    CLICK,          // Button-Klick (dezent)
    // Modifier-Ereignisse (Wiedergabe verdrahtet die UI):
    POWERUP_TURBO,  // Turbo-Schuh eingesammelt (Flitz nach oben)
    POWERUP_SHIELD, // Schutzschild eingesammelt (warmer Gong)
    POWERUP_DOUBLE, // Doppelpunkte eingesammelt (Glitzer)
    SHIELD_BLOCK,   // Schild prallt einen Fang ab (Boing)
    SAFE_ISLAND,    // Freimal betreten (sanftes Plätschern)
    SAFE_ISLAND_END,// Freimal-Schutz endet (kleines „Hopp!“)
    FIELD_SHRINK,   // Feld beginnt zu schrumpfen (Wirbel)
    CHEER,          // Jubel (Aufgabe geschafft, Sticker, Geschenk)
    GIGGLE,         // Kichern beim Antippen der Figur
    START_CALL,     // Start-Ruf „Auf die Plätze … Los!“-Jingle
    // Naschen (v0.9.0):
    SNACK,          // Leckerei genascht (Plopp)
    TREAT,          // Besonderes Item aufgehoben (Fanfare)
    TREAT_DROP      // Besonderes Item verloren (Rutsch)
}

private fun note(
    freq: Double,
    start: Double,
    dur: Double,
    volume: Double = 0.6,
    wave: Waveform = Waveform.SINE,
    endFreq: Double = freq
) = SoundNote(freq, start, dur, volume, wave, endFreq)

/**
 * Signatur-Sound je Fang-Effekt, gleiche Reihenfolge wie
 * [CATCH_EFFECT_EMOJIS]: ⭐ 🎉 💖 🫧 🍀 🔥 ❄️ 🎈 🌟 💥 😍 💣.
 * Jeder Effekt klingt wie er aussieht – 💣 boomt, 😍/💖 steigt warm,
 * 🫧 blubbert, ❄️ glöckelt hell, 🔥 rauscht.
 */
val CATCH_EFFECT_SOUNDS: List<SoundDef> = listOf(
    // ⭐ Sternenblitz: Glitzer-Arpeggio nach oben.
    SoundDef(
        "Sternenblitz",
        listOf(
            note(1046.5, 0.00, 0.16, 0.50),
            note(1318.5, 0.06, 0.16, 0.50),
            note(1568.0, 0.12, 0.22, 0.55),
            note(2093.0, 0.18, 0.28, 0.45)
        )
    ),
    // 🎉 Konfetti-Kanone: Fanfaren-Arpeggio + Knall-Rauschen.
    SoundDef(
        "Konfetti-Kanone",
        listOf(
            note(900.0, 0.00, 0.12, 0.35, Waveform.NOISE, 300.0),
            note(523.25, 0.02, 0.18, 0.55, Waveform.TRIANGLE),
            note(659.25, 0.10, 0.18, 0.55, Waveform.TRIANGLE),
            note(783.99, 0.18, 0.18, 0.55, Waveform.TRIANGLE),
            note(1046.5, 0.26, 0.34, 0.60, Waveform.TRIANGLE)
        )
    ),
    // 💖 Herz-Umarmung: warme aufsteigende Terzen.
    SoundDef(
        "Herz-Umarmung",
        listOf(
            note(523.25, 0.00, 0.30, 0.50),
            note(659.25, 0.00, 0.30, 0.40),
            note(659.25, 0.16, 0.34, 0.50),
            note(783.99, 0.16, 0.34, 0.40),
            note(783.99, 0.32, 0.44, 0.52),
            note(1046.5, 0.32, 0.44, 0.38)
        )
    ),
    // 🫧 Blasenparty: Blubber, Frequenz steigt pro Blase.
    SoundDef(
        "Blasenparty",
        listOf(
            note(420.0, 0.00, 0.13, 0.55, endFreq = 760.0),
            note(500.0, 0.11, 0.13, 0.55, endFreq = 900.0),
            note(600.0, 0.22, 0.15, 0.55, endFreq = 1080.0),
            note(700.0, 0.34, 0.18, 0.50, endFreq = 1240.0)
        )
    ),
    // 🍀 Glücks-Regenbogen: sanftes Pentatonik-Gleiten.
    SoundDef(
        "Glücks-Regenbogen",
        listOf(
            note(587.33, 0.00, 0.20, 0.50, Waveform.TRIANGLE),
            note(739.99, 0.09, 0.20, 0.50, Waveform.TRIANGLE),
            note(880.0, 0.18, 0.20, 0.50, Waveform.TRIANGLE),
            note(1174.66, 0.27, 0.34, 0.52, Waveform.TRIANGLE)
        )
    ),
    // 🔥 Feuerwerk der Flammen: warmes Rauschen + Knistern.
    SoundDef(
        "Feuerwerk der Flammen",
        listOf(
            note(500.0, 0.00, 0.55, 0.45, Waveform.NOISE, 900.0),
            note(1800.0, 0.05, 0.06, 0.22, Waveform.NOISE),
            note(2200.0, 0.16, 0.06, 0.22, Waveform.NOISE),
            note(1600.0, 0.28, 0.06, 0.20, Waveform.NOISE),
            note(2000.0, 0.40, 0.07, 0.20, Waveform.NOISE)
        )
    ),
    // ❄️ Eiskristall: helle Glöckchen, fallend wie Schnee.
    SoundDef(
        "Eiskristall",
        listOf(
            note(2093.0, 0.00, 0.30, 0.38),
            note(1760.0, 0.10, 0.30, 0.36),
            note(1568.0, 0.20, 0.32, 0.36),
            note(1318.5, 0.30, 0.42, 0.34),
            note(2637.0, 0.05, 0.18, 0.20)
        )
    ),
    // 🎈 Ballon-Aufstieg: weiches Aufsteigen mit Wusch.
    SoundDef(
        "Ballon-Aufstieg",
        listOf(
            note(500.0, 0.00, 0.45, 0.22, Waveform.NOISE, 1100.0),
            note(392.0, 0.00, 0.50, 0.48, endFreq = 783.99),
            note(783.99, 0.38, 0.24, 0.45)
        )
    ),
    // 🌟 Großer Stern: strahlendes Arpeggio mit Nachhall-Ton.
    SoundDef(
        "Großer Stern",
        listOf(
            note(783.99, 0.00, 0.20, 0.52, Waveform.TRIANGLE),
            note(1046.5, 0.08, 0.20, 0.52, Waveform.TRIANGLE),
            note(1318.5, 0.16, 0.22, 0.52, Waveform.TRIANGLE),
            note(1568.0, 0.24, 0.46, 0.55, Waveform.TRIANGLE),
            note(2093.0, 0.30, 0.40, 0.28)
        )
    ),
    // 💥 Comic-Knall: kurzer Knall + fallender „POW“-Ton.
    SoundDef(
        "Comic-Knall",
        listOf(
            note(1400.0, 0.00, 0.10, 0.45, Waveform.NOISE, 250.0),
            note(700.0, 0.00, 0.28, 0.60, Waveform.TRIANGLE, 180.0)
        )
    ),
    // 😍 Verliebte Umarmung: noch wärmer, Herzschlag-Terzen.
    SoundDef(
        "Verliebte Umarmung",
        listOf(
            note(440.0, 0.00, 0.28, 0.52),
            note(554.37, 0.00, 0.28, 0.42),
            note(554.37, 0.20, 0.30, 0.52),
            note(659.25, 0.20, 0.30, 0.42),
            note(659.25, 0.40, 0.52, 0.55),
            note(880.0, 0.40, 0.52, 0.40),
            note(1108.73, 0.55, 0.40, 0.28)
        )
    ),
    // 💣 Bombe!: Zischen, dann tiefer Boom mit Rauschen.
    SoundDef(
        "Bombe!",
        listOf(
            note(2400.0, 0.00, 0.16, 0.18, Waveform.NOISE),
            note(120.0, 0.14, 0.70, 0.85, Waveform.SINE, 42.0),
            note(300.0, 0.14, 0.55, 0.55, Waveform.NOISE, 70.0),
            note(65.0, 0.14, 0.80, 0.70, Waveform.TRIANGLE, 38.0)
        ),
        minIntervalSeconds = 0.25
    )
)

/** Sound zum Fang-Effekt (Index wird sicher begrenzt). */
fun catchEffectSound(emojiIndex: Int): SoundDef =
    CATCH_EFFECT_SOUNDS[emojiIndex.coerceIn(0, CATCH_EFFECT_SOUNDS.lastIndex)]

/** Ereignis-Sounds (alles außer Fang-Effekten). */
val EVENT_SOUNDS: Map<SoundId, SoundDef> = mapOf(
    // Versteinern (Simon, v0.18.4): weiches Stein-Knocken,
    // Ton sackt ab wie erstarrend, Staub-Rauschen darunter.
    // Bewusst leise/tief statt aggressiv (Raum mit Handys).
    SoundId.FROZEN to SoundDef(
        "Versteinert",
        listOf(
            note(392.0, 0.00, 0.30, 0.42, Waveform.TRIANGLE, 261.63),
            note(261.63, 0.10, 0.38, 0.40, Waveform.TRIANGLE, 196.0),
            note(196.0, 0.24, 0.42, 0.34, endFreq = 146.83),
            note(420.0, 0.02, 0.34, 0.16, Waveform.NOISE, 180.0),
            note(130.81, 0.26, 0.30, 0.28, Waveform.TRIANGLE, 98.0)
        ),
        minIntervalSeconds = 0.35
    ),
    SoundId.FREED to SoundDef(
        "Befreit",
        listOf(
            note(659.25, 0.00, 0.16, 0.50, Waveform.TRIANGLE),
            note(880.0, 0.09, 0.16, 0.50, Waveform.TRIANGLE),
            note(1174.66, 0.18, 0.30, 0.52, Waveform.TRIANGLE)
        )
    ),
    SoundId.CROWN to SoundDef(
        "Kronenklau",
        listOf(
            note(783.99, 0.00, 0.16, 0.55, Waveform.TRIANGLE),
            note(1046.5, 0.10, 0.16, 0.55, Waveform.TRIANGLE),
            note(1318.5, 0.20, 0.36, 0.60, Waveform.TRIANGLE),
            note(1568.0, 0.20, 0.36, 0.32)
        )
    ),
    SoundId.BOMB_PASS to SoundDef(
        "Bombe weiter",
        listOf(
            note(1174.66, 0.00, 0.10, 0.45),
            note(1568.0, 0.08, 0.14, 0.45)
        ),
        minIntervalSeconds = 0.2
    ),
    SoundId.BOMB_EXPLODE to SoundDef(
        "Explosion",
        listOf(
            note(110.0, 0.00, 0.80, 0.90, Waveform.SINE, 40.0),
            note(320.0, 0.00, 0.65, 0.60, Waveform.NOISE, 65.0),
            note(60.0, 0.00, 0.90, 0.75, Waveform.TRIANGLE, 36.0)
        ),
        minIntervalSeconds = 0.4
    ),
    SoundId.BOMB_TICK to SoundDef(
        "Bomben-Ticken",
        listOf(note(1568.0, 0.00, 0.045, 0.16)),
        minIntervalSeconds = 0.18
    ),
    SoundId.DASH to SoundDef(
        "Flitz",
        listOf(
            note(700.0, 0.00, 0.22, 0.30, Waveform.NOISE, 1800.0),
            note(520.0, 0.00, 0.20, 0.28, endFreq = 980.0)
        ),
        minIntervalSeconds = 0.25
    ),
    SoundId.COUNTDOWN_TICK to SoundDef(
        "Countdown",
        listOf(note(659.25, 0.00, 0.16, 0.50, Waveform.TRIANGLE)),
        minIntervalSeconds = 0.3
    ),
    SoundId.COUNTDOWN_GO to SoundDef(
        "Los",
        listOf(
            note(1046.5, 0.00, 0.36, 0.58, Waveform.TRIANGLE),
            note(1318.5, 0.00, 0.36, 0.36),
            note(1568.0, 0.06, 0.40, 0.40, Waveform.TRIANGLE)
        ),
        minIntervalSeconds = 0.3
    ),
    SoundId.ROUND_END_WIN to SoundDef(
        "Sieg",
        listOf(
            note(523.25, 0.00, 0.20, 0.55, Waveform.TRIANGLE),
            note(659.25, 0.14, 0.20, 0.55, Waveform.TRIANGLE),
            note(783.99, 0.28, 0.20, 0.55, Waveform.TRIANGLE),
            note(1046.5, 0.42, 0.55, 0.62, Waveform.TRIANGLE),
            note(1318.5, 0.42, 0.55, 0.34),
            note(1200.0, 0.42, 0.30, 0.18, Waveform.NOISE, 500.0)
        ),
        minIntervalSeconds = 1.0
    ),
    SoundId.ROUND_END to SoundDef(
        "Runde vorbei",
        listOf(
            note(783.99, 0.00, 0.20, 0.48, Waveform.TRIANGLE),
            note(659.25, 0.16, 0.20, 0.48, Waveform.TRIANGLE),
            note(523.25, 0.32, 0.42, 0.50, Waveform.TRIANGLE)
        ),
        minIntervalSeconds = 1.0
    ),
    SoundId.TIME_TICK to SoundDef(
        "Zeit-Ticken",
        listOf(note(880.0, 0.00, 0.05, 0.18)),
        minIntervalSeconds = 0.5
    ),
    SoundId.CLICK to SoundDef(
        "Klick",
        listOf(note(740.0, 0.00, 0.06, 0.22, Waveform.TRIANGLE, 620.0)),
        minIntervalSeconds = 0.08
    ),
    // Turbo-Schuh 👟: schneller Aufstieg mit Wusch.
    SoundId.POWERUP_TURBO to SoundDef(
        "Turbo-Schuh",
        listOf(
            note(600.0, 0.00, 0.28, 0.26, Waveform.NOISE, 1600.0),
            note(523.25, 0.00, 0.16, 0.50, Waveform.TRIANGLE),
            note(783.99, 0.08, 0.16, 0.52, Waveform.TRIANGLE),
            note(1046.5, 0.16, 0.26, 0.55, Waveform.TRIANGLE)
        ),
        minIntervalSeconds = 0.25
    ),
    // Schutzschild 🛡️: warmer Gong, der stehen bleibt.
    SoundId.POWERUP_SHIELD to SoundDef(
        "Schutzschild",
        listOf(
            note(392.0, 0.00, 0.55, 0.55, Waveform.TRIANGLE),
            note(587.33, 0.00, 0.50, 0.36),
            note(783.99, 0.06, 0.44, 0.28)
        ),
        minIntervalSeconds = 0.25
    ),
    // Doppelpunkte ✨: doppeltes Glitzern.
    SoundId.POWERUP_DOUBLE to SoundDef(
        "Doppelpunkte",
        listOf(
            note(1046.5, 0.00, 0.14, 0.48),
            note(1318.5, 0.07, 0.14, 0.48),
            note(1046.5, 0.16, 0.14, 0.52),
            note(1568.0, 0.23, 0.30, 0.52),
            note(2093.0, 0.30, 0.26, 0.32)
        ),
        minIntervalSeconds = 0.25
    ),
    // Schild-Abpraller: federndes Boing, nicht erschreckend.
    SoundId.SHIELD_BLOCK to SoundDef(
        "Abgeprallt",
        listOf(
            note(320.0, 0.00, 0.30, 0.58, Waveform.TRIANGLE, 720.0),
            note(720.0, 0.16, 0.22, 0.42, Waveform.TRIANGLE, 480.0),
            note(1100.0, 0.02, 0.10, 0.24, Waveform.NOISE, 500.0)
        ),
        minIntervalSeconds = 0.25
    ),
    // Freimal 🏝️ betreten: sanftes Plätschern + warmer Ton.
    SoundId.SAFE_ISLAND to SoundDef(
        "Freimal",
        listOf(
            note(500.0, 0.00, 0.34, 0.20, Waveform.NOISE, 900.0),
            note(659.25, 0.02, 0.30, 0.44),
            note(880.0, 0.12, 0.36, 0.42)
        ),
        minIntervalSeconds = 0.3
    ),
    // Freimal-Schutz endet: kleines Hopp nach draußen.
    SoundId.SAFE_ISLAND_END to SoundDef(
        "Freimal vorbei",
        listOf(
            note(880.0, 0.00, 0.14, 0.42, Waveform.TRIANGLE, 659.25),
            note(659.25, 0.10, 0.20, 0.40, Waveform.TRIANGLE, 523.25)
        ),
        minIntervalSeconds = 0.3
    ),
    // Schrumpfendes Feld 🌀 beginnt: leiser Wirbel abwärts.
    SoundId.FIELD_SHRINK to SoundDef(
        "Feld schrumpft",
        listOf(
            note(900.0, 0.00, 0.70, 0.24, Waveform.NOISE, 350.0),
            note(783.99, 0.00, 0.34, 0.36, endFreq = 587.33),
            note(587.33, 0.30, 0.40, 0.34, endFreq = 440.0)
        ),
        minIntervalSeconds = 1.0
    ),
    // Jubel (v0.8.0): fröhliche Fanfare + Glitzer.
    SoundId.CHEER to SoundDef(
        "Jubel",
        listOf(
            note(523.25, 0.00, 0.22, 0.50, Waveform.TRIANGLE),
            note(659.25, 0.12, 0.22, 0.50, Waveform.TRIANGLE),
            note(783.99, 0.24, 0.22, 0.52, Waveform.TRIANGLE),
            note(1046.5, 0.36, 0.45, 0.58, Waveform.TRIANGLE),
            note(1318.5, 0.48, 0.40, 0.38),
            note(1568.0, 0.60, 0.45, 0.32)
        ),
        minIntervalSeconds = 0.8
    ),
    // Kichern: kurze hüpfende Töne nach oben.
    SoundId.GIGGLE to SoundDef(
        "Kichern",
        listOf(
            note(880.0, 0.00, 0.10, 0.42, endFreq = 1174.7),
            note(987.8, 0.12, 0.10, 0.42, endFreq = 1318.5),
            note(1174.7, 0.24, 0.16, 0.45, endFreq = 1568.0)
        ),
        minIntervalSeconds = 0.35
    ),
    // Naschen (v0.16.1): besonders weich-freudig statt
    // knallig – tiefer, leiser, länger, seltener (Raum!).
    SoundId.SNACK to SoundDef(
        "Naschen",
        listOf(
            note(392.0, 0.00, 0.20, 0.34, endFreq = 587.33),
            note(587.33, 0.09, 0.20, 0.18)
        ),
        minIntervalSeconds = 0.18
    ),
    // Besonderes Item: goldene Mini-Fanfare.
    SoundId.TREAT to SoundDef(
        "Goldbeere",
        listOf(
            note(783.99, 0.00, 0.16, 0.50, Waveform.TRIANGLE),
            note(1046.5, 0.10, 0.16, 0.52, Waveform.TRIANGLE),
            note(1318.5, 0.20, 0.30, 0.55, Waveform.TRIANGLE),
            note(1568.0, 0.30, 0.36, 0.40)
        ),
        minIntervalSeconds = 0.3
    ),
    // Item verloren: freundlicher Rutsch nach unten.
    SoundId.TREAT_DROP to SoundDef(
        "Item verloren",
        listOf(
            note(880.0, 0.00, 0.28, 0.44, Waveform.TRIANGLE, 440.0),
            note(587.33, 0.18, 0.22, 0.36, Waveform.TRIANGLE, 392.0)
        ),
        minIntervalSeconds = 0.3
    ),
    // Start-Ruf: zwei kurze Trompeten-Stöße + Los!
    SoundId.START_CALL to SoundDef(
        "Start-Ruf",
        listOf(
            note(392.0, 0.00, 0.16, 0.50, Waveform.TRIANGLE),
            note(392.0, 0.22, 0.16, 0.50, Waveform.TRIANGLE),
            note(523.25, 0.44, 0.20, 0.55, Waveform.TRIANGLE),
            note(783.99, 0.66, 0.50, 0.58, Waveform.TRIANGLE)
        ),
        minIntervalSeconds = 1.0
    )
)

/**
 * Leise Menü-Musik (v0.8.0): synthetisierte, fröhliche
 * Pentatonik-Schleife, keine Audiodatei. Wiedergabe als
 * Loop in ui/MusicPlayer.kt, nur im Menü (im Spiel aus),
 * Default dezent an und in den Einstellungen abschaltbar.
 */
val MENU_MUSIC: SoundDef = SoundDef(
    "Menü-Musik",
    listOf(
        // Melodie (C-Dur-Pentatonik, hüpfend, leise).
        note(523.25, 0.0, 0.42, 0.20, Waveform.TRIANGLE),
        note(659.25, 0.5, 0.42, 0.20, Waveform.TRIANGLE),
        note(783.99, 1.0, 0.42, 0.20, Waveform.TRIANGLE),
        note(659.25, 1.5, 0.42, 0.18, Waveform.TRIANGLE),
        note(880.0, 2.0, 0.42, 0.20, Waveform.TRIANGLE),
        note(783.99, 2.5, 0.42, 0.18, Waveform.TRIANGLE),
        note(659.25, 3.0, 0.42, 0.18, Waveform.TRIANGLE),
        note(587.33, 3.5, 0.42, 0.18, Waveform.TRIANGLE),
        note(523.25, 4.0, 0.42, 0.20, Waveform.TRIANGLE),
        note(659.25, 4.5, 0.42, 0.20, Waveform.TRIANGLE),
        note(783.99, 5.0, 0.42, 0.20, Waveform.TRIANGLE),
        note(1046.5, 5.5, 0.42, 0.18, Waveform.TRIANGLE),
        note(880.0, 6.0, 0.42, 0.18, Waveform.TRIANGLE),
        note(783.99, 6.5, 0.42, 0.16, Waveform.TRIANGLE),
        note(659.25, 7.0, 0.42, 0.16, Waveform.TRIANGLE),
        note(523.25, 7.5, 0.46, 0.18, Waveform.TRIANGLE),
        // Sanfte Bass-Grundtöne darunter.
        note(130.81, 0.0, 1.9, 0.14),
        note(174.61, 2.0, 1.9, 0.12),
        note(196.0, 4.0, 1.9, 0.12),
        note(130.81, 6.0, 1.9, 0.14)
    ),
    minIntervalSeconds = 0.0
)

/** Sound zu einem Ereignis. */
fun eventSound(id: SoundId): SoundDef = EVENT_SOUNDS.getValue(id)

/** Einsammel-Sound je Power-up-Art (für die UI-Verdrahtung). */
fun powerUpSoundId(kind: PowerUpKind): SoundId = when (kind) {
    PowerUpKind.TURBO -> SoundId.POWERUP_TURBO
    PowerUpKind.SHIELD -> SoundId.POWERUP_SHIELD
    PowerUpKind.DOUBLE_POINTS -> SoundId.POWERUP_DOUBLE
}

/**
 * Vibrationsmuster: abwechselnd Pause/Vibration in Millisekunden
 * (Android-Konvention, beginnt mit Pause) plus Stärke 0..1.
 * Reine Daten, damit testbar; Wiedergabe in der UI-Schicht.
 */
data class HapticPattern(
    val name: String,
    val timingsMs: LongArray,
    val strength: Double = 0.7
) {
    override fun equals(other: Any?): Boolean =
        other is HapticPattern && name == other.name &&
            timingsMs.contentEquals(other.timingsMs) &&
            strength == other.strength

    override fun hashCode(): Int =
        31 * (31 * name.hashCode() + timingsMs.contentHashCode()) +
            strength.hashCode()
}

/** Haptik zu Ereignissen – nur für eigene Ereignisse voll. */
object Haptics {
    /** Selbst jemanden gefangen: kurz doppelt. */
    val CAUGHT_OTHER = HapticPattern(
        "Gefangen", longArrayOf(0, 45, 60, 45), strength = 0.65
    )

    /** Selbst gefangen worden: stärker, länger. */
    val CAUGHT_SELF = HapticPattern(
        "Selbst gefangen", longArrayOf(0, 130, 70, 130), strength = 1.0
    )

    /** Versteinert: kurzes Zucken, dann starr (abklingend). */
    val FROZEN = HapticPattern(
        "Versteinert", longArrayOf(0, 70, 45, 45, 60, 28),
        strength = 0.8
    )

    /** Befreit/Befreier: sanft doppelt. */
    val FREED = HapticPattern(
        "Befreit", longArrayOf(0, 40, 50, 70), strength = 0.6
    )

    /** Krone geklaut oder verloren: kurz. */
    val CROWN = HapticPattern(
        "Krone", longArrayOf(0, 60, 50, 60), strength = 0.75
    )

    /** Bombe bekommen/weitergegeben: kurz, drängend. */
    val BOMB = HapticPattern(
        "Bombe", longArrayOf(0, 70, 45, 70), strength = 0.85
    )

    /** Explosion bei einem selbst: lang. */
    val EXPLOSION = HapticPattern(
        "Explosion", longArrayOf(0, 320, 80, 180), strength = 1.0
    )

    /** Dash: winziger Stups. */
    val DASH = HapticPattern(
        "Flitz", longArrayOf(0, 25), strength = 0.4
    )

    /** Dash wieder bereit: kaum spürbarer Stups (v0.7.1). */
    val DASH_READY = HapticPattern(
        "Flitz bereit", longArrayOf(0, 22), strength = 0.3
    )

    /** Countdown-Zahl: Mini-Tick, „Los!“ etwas mehr. */
    val COUNTDOWN_TICK = HapticPattern(
        "Countdown", longArrayOf(0, 30), strength = 0.45
    )
    val COUNTDOWN_GO = HapticPattern(
        "Los", longArrayOf(0, 80, 50, 80), strength = 0.8
    )

    /** Rundenende auf dem Podium. */
    val ROUND_END = HapticPattern(
        "Runde vorbei", longArrayOf(0, 70, 70, 70, 70, 140), strength = 0.8
    )

    /** Power-up eingesammelt: fröhlich doppelt. */
    val POWERUP = HapticPattern(
        "Power-up", longArrayOf(0, 40, 50, 60), strength = 0.65
    )

    /** Schild-Abpraller: federnd, deutlich spürbar. */
    val SHIELD_BLOCK = HapticPattern(
        "Abgeprallt", longArrayOf(0, 90, 60, 50), strength = 0.85
    )

    /** Freimal betreten: sanfter Stups. */
    val SAFE_ISLAND = HapticPattern(
        "Freimal", longArrayOf(0, 35), strength = 0.45
    )

    /** Leckerei genascht: Mini-Plopp. */
    val SNACK = HapticPattern(
        "Naschen", longArrayOf(0, 24), strength = 0.35
    )

    /** Besonderes Item: fröhlich doppelt wie Power-up. */
    val TREAT = HapticPattern(
        "Goldbeere", longArrayOf(0, 45, 50, 70), strength = 0.7
    )

    val ALL: List<HapticPattern> = listOf(
        CAUGHT_OTHER, CAUGHT_SELF, FROZEN, FREED, CROWN, BOMB, EXPLOSION,
        DASH, DASH_READY, COUNTDOWN_TICK, COUNTDOWN_GO, ROUND_END,
        POWERUP, SHIELD_BLOCK, SAFE_ISLAND, SNACK, TREAT
    )
}

/**
 * Rate-Limit pro Sound-Schlüssel, damit schnelle Wiederholungen
 * (viele Bot-Fänge, Ticken) nicht zu Sound-Brei werden.
 * Reine Logik mit injizierbarer Zeit (Millisekunden).
 */
class SoundRateLimiter {
    private val lastPlayedMs = HashMap<String, Long>()

    /** true = darf jetzt spielen (und merkt sich den Zeitpunkt). */
    fun tryAcquire(key: String, minIntervalSeconds: Double, nowMs: Long): Boolean {
        val minMs = (minIntervalSeconds * 1000.0).toLong()
        val last = lastPlayedMs[key]
        if (last != null && nowMs - last < minMs) return false
        lastPlayedMs[key] = nowMs
        return true
    }

    fun reset() {
        lastPlayedMs.clear()
    }
}

/** Sound/Vibration an-aus (persistiert, Default an). */
data class FeedbackSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    /**
     * Leise Menü-Musik (v0.8.0): seit v0.12.2 standardmäßig
     * AUS (Simons Wunsch), in Einstellungen einschaltbar;
     * im Spiel aus. Nur mit Sounds an.
     */
    val musicEnabled: Boolean = false,
    /** Soundpaket (v0.13.0), Standard echte Kinderstimmen. */
    val soundPack: SoundPack = SoundPack.DEFAULT
)

/**
 * Start-Countdown „3… 2… 1… Los!“ vor Rundenbeginn.
 * Reine Logik: Die UI/der Host zählt [remainingSeconds] herunter,
 * die Simulation startet erst bei 0. [step] meldet, welche Anzeige
 * neu erreicht wurde, damit Sound/Haptik genau einmal pro Zahl kommen.
 */
object RoundCountdown {
    const val DURATION_SECONDS = 3.0

    /**
     * Bereit-Phase vor dem Countdown (v0.15.0, Simon):
     * Alle bekommen „Bereit machen …“, müssen aber nichts
     * zurückmelden (kein Ready-Ack). Der Host setzt den
     * gemeinsamen Startzeitpunkt erst danach, alle erleben
     * den kompletten 3-2-1-Los-Countdown synchron und die
     * Runde startet gleichzeitig. Wer nicht antwortet,
     * blockiert nicht (Späteinsteiger/Reconnect wie bisher).
     */
    const val READY_SECONDS = 1.2
    const val TOTAL_SECONDS = READY_SECONDS + DURATION_SECONDS

    /** Anzeige: Bereit-Phase, dann 3/2/1, bei <= 0 „Los!“. */
    fun label(remainingSeconds: Double): String = when {
        remainingSeconds > DURATION_SECONDS ->
            "Bereit machen …"
        remainingSeconds > 2.0 -> "3"
        remainingSeconds > 1.0 -> "2"
        remainingSeconds > 0.0 -> "1"
        else -> "Los!"
    }

    /** Zahl, die gerade angezeigt wird (3/2/1), 0 = Los/fertig. */
    fun step(remainingSeconds: Double): Int = when {
        // 4 = Bereit-Phase (kein Tick, Tick kommt bei 3).
        remainingSeconds > DURATION_SECONDS -> 4
        remainingSeconds > 2.0 -> 3
        remainingSeconds > 1.0 -> 2
        remainingSeconds > 0.0 -> 1
        else -> 0
    }

    /**
     * Welche Schritte zwischen alter und neuer Restzeit neu erreicht
     * wurden (für Tick-Sounds), absteigend, 0 steht für „Los!“.
     * Beispiel: von 3,0 auf 0,9 → [2, 1]; von 0,9 auf -0,1 → [0].
     */
    fun crossedSteps(oldRemaining: Double, newRemaining: Double): List<Int> {
        if (newRemaining >= oldRemaining) return emptyList()
        val result = mutableListOf<Int>()
        var current = step(oldRemaining)
        val target = step(newRemaining)
        while (current > target) {
            current--
            result += current
        }
        return result
    }

    /** Restzeit nach [dt] Sekunden, nie unter -0,6 (Los!-Anzeige). */
    fun advance(remainingSeconds: Double, dt: Double): Double =
        (remainingSeconds - dt.coerceAtLeast(0.0)).coerceAtLeast(-0.6)

    /** true, solange die „Los!“-Anzeige noch stehen darf. */
    fun isShowing(remainingSeconds: Double): Boolean =
        remainingSeconds > -0.6

    /** Ganze Sekunden bis zum Start (fürs Protokoll gerundet). */
    fun wholeSeconds(remainingSeconds: Double): Int =
        ceil(remainingSeconds.coerceAtLeast(0.0)).toInt()
}
