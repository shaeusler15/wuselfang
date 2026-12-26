package com.github.shaeusler15.wuselfang.core

/**
 * Soundpakete (v0.13.0, Simons Wunsch): weniger künstlich,
 * mehr kindlich-lustig – wie Kinder, die im selben Raum
 * echt Fangen spielen („hui!“, „wow!“, „hihihi“).
 *
 * - [REAL_KIDS]: echte, kurze Kinderaufnahmen (CC0, Quellen
 *   in docs/SOUNDS.md) für Fang/Jubel/Kichern & Co., der
 *   Rest als stimmähnliche Synthese darunter.
 * - [KIDS_VOICE]: komplett synthetisierte Kinderstimmen
 *   (Formant-Synthese, keine Aufnahmen).
 * - [CLASSIC]: die bisherigen Piep-/Glitzer-Sounds.
 * - [ANIMALS]: tierisch – Miau, Wuff, Vogelzwitschern,
 *   Frosch-Quak als Formant-/Glissando-Synthese.
 *
 * Raum-Tauglichkeit (viele Geräte in einem Raum): eigene
 * Ereignisse klar, fremde leiser (FeedbackPlayer), dazu
 * Rate-Limits pro Sound und keine Dauer-Sounds.
 */
enum class SoundPack(val label: String, val emoji: String) {
    REAL_KIDS("Echte Kinderstimmen", "🎈"),
    KIDS_VOICE("Hui & Wow", "🗣️"),
    CLASSIC("Klassisch", "🔊"),
    ANIMALS("Tierisch", "🐾");

    val displayName: String get() = "$emoji $label"

    companion object {
        val DEFAULT = REAL_KIDS

        /** Gespeicherter Name → Paket, kaputt = Standard. */
        fun fromStored(name: String?): SoundPack =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/** Vokal für die Formant-Synthese (Stimmklang statt Piepton). */
enum class Vowel(val formant1: Double, val formant2: Double) {
    // Formanten ungefähr wie bei Kinderstimmen (hoch, hell).
    A(900.0, 1400.0),
    E(600.0, 2200.0),
    I(350.0, 2800.0),
    O(550.0, 950.0),
    U(350.0, 750.0)
}

private fun voice(
    freq: Double,
    start: Double,
    dur: Double,
    vowel: Vowel,
    volume: Double = 0.62,
    endFreq: Double = freq
) = SoundNote(
    freqHz = freq,
    startSeconds = start,
    durationSeconds = dur,
    volume = volume,
    waveform = Waveform.VOICE,
    freqEndHz = endFreq,
    vowel = vowel
)

private fun noise(
    freq: Double,
    start: Double,
    dur: Double,
    volume: Double,
    endFreq: Double = freq
) = SoundNote(freq, start, dur, volume, Waveform.NOISE, endFreq)

/** „Hui!“ – Stimme gleitet fröhlich nach oben. */
private fun hui(base: Double = 420.0, volume: Double = 0.62) =
    listOf(voice(base, 0.0, 0.38, Vowel.U, volume, base * 2.15))

/** „Wow!“ – erst hoch staunen, dann runter. */
private fun wow(base: Double = 520.0, volume: Double = 0.62) =
    listOf(
        voice(base * 1.25, 0.0, 0.16, Vowel.O, volume, base * 1.45),
        voice(base * 1.55, 0.15, 0.34, Vowel.O, volume, base * 1.0)
    )

/** „Hihihi!“ – drei kurze Kicher-Silben. */
private fun hihihi(base: Double = 640.0, volume: Double = 0.58) =
    listOf(
        voice(base, 0.00, 0.11, Vowel.I, volume, base * 1.25),
        voice(base * 1.08, 0.13, 0.11, Vowel.I, volume, base * 1.35),
        voice(base * 1.16, 0.26, 0.18, Vowel.I, volume, base * 1.5)
    )

/** „Juhu!“ – zwei Silben, zweite höher und länger. */
private fun juhu(base: Double = 460.0, volume: Double = 0.62) =
    listOf(
        voice(base, 0.0, 0.16, Vowel.U, volume, base * 1.15),
        voice(base * 1.4, 0.17, 0.42, Vowel.U, volume, base * 1.75)
    )

/** „Hab dich!“-Gefühl: kurze Silbe + triumphierendes Hui. */
private fun habDich(base: Double = 500.0) = listOf(
    voice(base, 0.0, 0.13, Vowel.A, 0.64, base * 1.1),
    voice(base * 1.2, 0.14, 0.30, Vowel.I, 0.64, base * 1.9)
)

/**
 * Synthetisierte Kinderstimmen je Ereignis. Bewusst kurz
 * und nicht schrill (Grundton 380–700 Hz wie Kinder,
 * Lautstärke moderat), damit es im Raum mit mehreren
 * Geräten nicht nervt.
 */
val KIDS_VOICE_EVENT_SOUNDS: Map<SoundId, SoundDef> = mapOf(
    // Versteinern: erschrockenes „Oh!“ sackt ab + weiches
    // Stein-Knocken darunter (nicht schrill, Simon v0.18.4).
    SoundId.FROZEN to SoundDef(
        "Oh! Versteinert (Stimme)",
        listOf(
            voice(620.0, 0.0, 0.34, Vowel.O, 0.56, 380.0),
            noise(380.0, 0.08, 0.30, 0.18, 160.0),
            voice(420.0, 0.30, 0.30, Vowel.U, 0.42, 300.0)
        ),
        minIntervalSeconds = 0.35
    ),
    SoundId.FREED to SoundDef("Frei! (Stimme)", juhu(480.0)),
    SoundId.CROWN to SoundDef("Krone! (Stimme)", wow(560.0) +
        voice(760.0, 0.42, 0.30, Vowel.A, 0.60, 920.0)),
    SoundId.BOMB_PASS to SoundDef(
        "Da, nimm! (Stimme)",
        listOf(voice(560.0, 0.0, 0.20, Vowel.A, 0.58, 760.0)),
        minIntervalSeconds = 0.25
    ),
    SoundId.BOMB_EXPLODE to SoundDef(
        "Bumm! (Stimme)",
        listOf(
            noise(320.0, 0.0, 0.55, 0.50, 70.0),
            voice(300.0, 0.05, 0.45, Vowel.U, 0.62, 150.0)
        ),
        minIntervalSeconds = 0.4
    ),
    SoundId.BOMB_TICK to SoundDef(
        "Tick (leise)",
        listOf(voice(900.0, 0.0, 0.05, Vowel.I, 0.16)),
        minIntervalSeconds = 0.18
    ),
    SoundId.DASH to SoundDef(
        "Hui! (Flitz)",
        hui(460.0, 0.50) + noise(700.0, 0.0, 0.20, 0.16, 1600.0),
        minIntervalSeconds = 0.3
    ),
    SoundId.COUNTDOWN_TICK to SoundDef(
        "Bereit? (Stimme)",
        listOf(voice(520.0, 0.0, 0.18, Vowel.E, 0.55, 600.0)),
        minIntervalSeconds = 0.3
    ),
    SoundId.COUNTDOWN_GO to SoundDef(
        "Los! (Stimme)",
        listOf(voice(620.0, 0.0, 0.38, Vowel.O, 0.66, 900.0)),
        minIntervalSeconds = 0.3
    ),
    SoundId.ROUND_END_WIN to SoundDef(
        "Gewonnen! (Stimme)",
        juhu(500.0) + hihihi(700.0).map {
            it.copy(startSeconds = it.startSeconds + 0.58)
        },
        minIntervalSeconds = 1.0
    ),
    SoundId.ROUND_END to SoundDef(
        "Gut gespielt! (Stimme)",
        listOf(
            voice(560.0, 0.0, 0.22, Vowel.A, 0.55, 640.0),
            voice(500.0, 0.24, 0.34, Vowel.E, 0.55, 560.0)
        ),
        minIntervalSeconds = 1.0
    ),
    SoundId.TIME_TICK to SoundDef(
        "Tick (leise)",
        listOf(voice(840.0, 0.0, 0.05, Vowel.I, 0.15)),
        minIntervalSeconds = 0.5
    ),
    SoundId.CLICK to SoundDef(
        "Tipp (Stimme)",
        listOf(voice(700.0, 0.0, 0.07, Vowel.I, 0.20, 820.0)),
        minIntervalSeconds = 0.08
    ),
    SoundId.POWERUP_TURBO to SoundDef("Huiii! (Turbo)", hui(500.0)),
    SoundId.POWERUP_SHIELD to SoundDef(
        "Wow (Schild)", wow(480.0)
    ),
    SoundId.POWERUP_DOUBLE to SoundDef(
        "Juhu (Doppelpunkte)", juhu(540.0)
    ),
    SoundId.SHIELD_BLOCK to SoundDef(
        "Nö! (Stimme)",
        listOf(voice(640.0, 0.0, 0.24, Vowel.O, 0.60, 420.0)),
        minIntervalSeconds = 0.25
    ),
    SoundId.SAFE_ISLAND to SoundDef(
        "Puh! (Freimal)",
        listOf(voice(480.0, 0.0, 0.30, Vowel.U, 0.52, 420.0)),
        minIntervalSeconds = 0.3
    ),
    SoundId.SAFE_ISLAND_END to SoundDef(
        "Hopp! (Stimme)",
        listOf(voice(520.0, 0.0, 0.22, Vowel.O, 0.56, 760.0)),
        minIntervalSeconds = 0.3
    ),
    SoundId.FIELD_SHRINK to SoundDef(
        "Oh-oh (Stimme)",
        listOf(
            voice(600.0, 0.0, 0.20, Vowel.O, 0.52, 540.0),
            voice(540.0, 0.22, 0.30, Vowel.O, 0.52, 440.0)
        ),
        minIntervalSeconds = 1.0
    ),
    SoundId.CHEER to SoundDef(
        "Juhu! (Jubel)",
        juhu(520.0) + wow(600.0).map {
            it.copy(startSeconds = it.startSeconds + 0.55)
        },
        minIntervalSeconds = 0.8
    ),
    SoundId.GIGGLE to SoundDef(
        "Hihihi!", hihihi(),
        minIntervalSeconds = 0.35
    ),
    SoundId.SNACK to SoundDef(
        "Mjam! (Stimme)",
        listOf(
            voice(440.0, 0.0, 0.18, Vowel.A, 0.42, 560.0),
            voice(560.0, 0.17, 0.22, Vowel.A, 0.40, 500.0)
        ),
        minIntervalSeconds = 0.18
    ),
    SoundId.TREAT to SoundDef("Wow! (Goldbeere)", wow(580.0)),
    SoundId.TREAT_DROP to SoundDef(
        "Oh nein (Stimme)",
        listOf(voice(620.0, 0.0, 0.34, Vowel.O, 0.55, 400.0)),
        minIntervalSeconds = 0.3
    ),
    SoundId.START_CALL to SoundDef(
        "Auf die Plätze … Los! (Stimme)",
        listOf(
            voice(480.0, 0.00, 0.18, Vowel.A, 0.58, 540.0),
            voice(480.0, 0.24, 0.18, Vowel.A, 0.58, 540.0),
            voice(640.0, 0.50, 0.42, Vowel.O, 0.66, 920.0)
        ),
        minIntervalSeconds = 1.0
    )
)

/**
 * Fang-Sounds der Kinderstimmen: je Effekt eine andere
 * Reaktion, alle wie echte Kinder beim Fangen. Reihenfolge
 * wie [CATCH_EFFECT_EMOJIS].
 */
val KIDS_VOICE_CATCH_SOUNDS: List<SoundDef> = listOf(
    SoundDef("Hab dich! ⭐", habDich(520.0)),
    SoundDef("Juhu! 🎉", juhu(540.0)),
    SoundDef("Hihihi 💖", hihihi(660.0)),
    SoundDef("Blubb-Hui 🫧", hui(380.0)),
    SoundDef("Wow 🍀", wow(540.0)),
    SoundDef("Wusch-Hui 🔥", hui(480.0) +
        noise(600.0, 0.0, 0.30, 0.20, 1400.0)),
    SoundDef("Brrr-Hihi ❄️", hihihi(760.0, 0.50)),
    SoundDef("Huiii 🎈", hui(420.0)),
    SoundDef("Wow-Juhu 🌟", wow(560.0)),
    SoundDef("Bumm-Hab-dich 💥", habDich(460.0)),
    SoundDef("Hihihi-Herz 😍", hihihi(620.0)),
    SoundDef(
        "Bumm! 💣",
        listOf(
            noise(300.0, 0.0, 0.60, 0.55, 60.0),
            voice(320.0, 0.04, 0.42, Vowel.U, 0.62, 160.0)
        ),
        minIntervalSeconds = 0.25
    )
)

/** Tierisch: Miau, Wuff, Zwitschern, Quak – Synthese. */
private fun miau(base: Double = 620.0) = listOf(
    voice(base, 0.0, 0.16, Vowel.I, 0.58, base * 1.35),
    voice(base * 1.35, 0.15, 0.28, Vowel.A, 0.58, base * 0.85)
)

private fun wuff(base: Double = 300.0) = listOf(
    voice(base, 0.00, 0.14, Vowel.O, 0.66, base * 0.75),
    voice(base, 0.18, 0.16, Vowel.O, 0.66, base * 0.72)
)

private fun zwitscher(base: Double = 1800.0) = listOf(
    SoundNote(base, 0.00, 0.11, 0.32, Waveform.SINE, base * 1.3),
    SoundNote(base * 1.15, 0.12, 0.11, 0.32, Waveform.SINE, base * 0.92),
    SoundNote(base, 0.24, 0.16, 0.34, Waveform.SINE, base * 1.35)
)

private fun quak(base: Double = 220.0) = listOf(
    voice(base, 0.0, 0.20, Vowel.A, 0.62, base * 0.8)
)

val ANIMAL_EVENT_SOUNDS: Map<SoundId, SoundDef> = mapOf(
    SoundId.FROZEN to SoundDef(
        "Miau-oh Stein",
        miau(520.0) + listOf(noise(340.0, 0.10, 0.28, 0.16, 150.0)),
        minIntervalSeconds = 0.35
    ),
    SoundId.FREED to SoundDef("Miau frei", miau()),
    SoundId.CROWN to SoundDef("Wuff-Wuff Krone", wuff(340.0)),
    SoundId.BOMB_PASS to SoundDef(
        "Quak weiter", quak(), minIntervalSeconds = 0.25
    ),
    SoundId.BOMB_EXPLODE to SoundDef(
        "Bumm (Tier)",
        listOf(noise(300.0, 0.0, 0.60, 0.55, 60.0)) + wuff(260.0),
        minIntervalSeconds = 0.4
    ),
    SoundId.BOMB_TICK to SoundDef(
        "Piep (leise)",
        listOf(SoundNote(1900.0, 0.0, 0.05, 0.15)),
        minIntervalSeconds = 0.18
    ),
    SoundId.DASH to SoundDef(
        "Zwitscher-Flitz", zwitscher(),
        minIntervalSeconds = 0.3
    ),
    SoundId.COUNTDOWN_TICK to SoundDef(
        "Piep bereit",
        listOf(SoundNote(1500.0, 0.0, 0.14, 0.42, Waveform.SINE, 1700.0)),
        minIntervalSeconds = 0.3
    ),
    SoundId.COUNTDOWN_GO to SoundDef(
        "Wuff los!", wuff(360.0), minIntervalSeconds = 0.3
    ),
    SoundId.ROUND_END_WIN to SoundDef(
        "Tier-Jubel", wuff(340.0) + zwitscher().map {
            it.copy(startSeconds = it.startSeconds + 0.40)
        },
        minIntervalSeconds = 1.0
    ),
    SoundId.ROUND_END to SoundDef(
        "Miau vorbei", miau(560.0), minIntervalSeconds = 1.0
    ),
    SoundId.TIME_TICK to SoundDef(
        "Piep (leise)",
        listOf(SoundNote(1700.0, 0.0, 0.05, 0.14)),
        minIntervalSeconds = 0.5
    ),
    SoundId.CLICK to SoundDef(
        "Piep-Tipp",
        listOf(SoundNote(1600.0, 0.0, 0.06, 0.18, Waveform.SINE, 1900.0)),
        minIntervalSeconds = 0.08
    ),
    SoundId.POWERUP_TURBO to SoundDef("Zwitscher-Turbo", zwitscher(2000.0)),
    SoundId.POWERUP_SHIELD to SoundDef("Miau-Schild", miau(580.0)),
    SoundId.POWERUP_DOUBLE to SoundDef("Quak-Quak", quak(260.0) +
        quak(300.0).map { it.copy(startSeconds = it.startSeconds + 0.24) }),
    SoundId.SHIELD_BLOCK to SoundDef(
        "Wuff abprallt", wuff(300.0), minIntervalSeconds = 0.25
    ),
    SoundId.SAFE_ISLAND to SoundDef(
        "Quak Freimal", quak(240.0), minIntervalSeconds = 0.3
    ),
    SoundId.SAFE_ISLAND_END to SoundDef(
        "Miau hopp", miau(640.0), minIntervalSeconds = 0.3
    ),
    SoundId.FIELD_SHRINK to SoundDef(
        "Uhu schrumpft",
        listOf(
            voice(420.0, 0.0, 0.24, Vowel.U, 0.55, 380.0),
            voice(420.0, 0.30, 0.34, Vowel.U, 0.55, 340.0)
        ),
        minIntervalSeconds = 1.0
    ),
    SoundId.CHEER to SoundDef(
        "Tier-Juhu", zwitscher() + wuff(340.0).map {
            it.copy(startSeconds = it.startSeconds + 0.38)
        },
        minIntervalSeconds = 0.8
    ),
    SoundId.GIGGLE to SoundDef(
        "Zwitscher-Kichern", zwitscher(2100.0),
        minIntervalSeconds = 0.35
    ),
    SoundId.SNACK to SoundDef(
        "Mjam-Quak",
        listOf(voice(240.0, 0.0, 0.22, Vowel.A, 0.40, 192.0)),
        minIntervalSeconds = 0.18
    ),
    SoundId.TREAT to SoundDef("Miau-Gold", miau(660.0)),
    SoundId.TREAT_DROP to SoundDef(
        "Miau-oh", miau(520.0), minIntervalSeconds = 0.3
    ),
    SoundId.START_CALL to SoundDef(
        "Wuff-Wuff-Los",
        wuff(320.0) + listOf(
            voice(380.0, 0.44, 0.36, Vowel.O, 0.64, 300.0)
        ),
        minIntervalSeconds = 1.0
    )
)

val ANIMAL_CATCH_SOUNDS: List<SoundDef> = listOf(
    SoundDef("Miau ⭐", miau(640.0)),
    SoundDef("Wuff-Wuff 🎉", wuff(340.0)),
    SoundDef("Zwitscher 💖", zwitscher()),
    SoundDef("Quak 🫧", quak(260.0)),
    SoundDef("Miau 🍀", miau(600.0)),
    SoundDef("Wuff 🔥", wuff(300.0)),
    SoundDef("Piep-Piep ❄️", zwitscher(2300.0)),
    SoundDef("Zwitscher 🎈", zwitscher(1900.0)),
    SoundDef("Miau-Wuff 🌟", miau(660.0)),
    SoundDef("Wuff-Bumm 💥", wuff(280.0)),
    SoundDef("Miau-Herz 😍", miau(620.0)),
    SoundDef(
        "Bumm-Wuff 💣",
        listOf(noise(300.0, 0.0, 0.60, 0.55, 60.0)) + wuff(260.0),
        minIntervalSeconds = 0.25
    )
)

/** Ereignis-Sound eines Pakets (REAL_KIDS: Synth-Unterbau). */
fun eventSound(id: SoundId, pack: SoundPack): SoundDef = when (pack) {
    SoundPack.CLASSIC -> EVENT_SOUNDS.getValue(id)
    SoundPack.KIDS_VOICE, SoundPack.REAL_KIDS ->
        KIDS_VOICE_EVENT_SOUNDS.getValue(id)
    SoundPack.ANIMALS -> ANIMAL_EVENT_SOUNDS.getValue(id)
}

/** Fang-Sound eines Pakets (REAL_KIDS: Synth-Unterbau). */
fun catchEffectSound(emojiIndex: Int, pack: SoundPack): SoundDef {
    val index = emojiIndex.coerceIn(0, CATCH_EFFECT_SOUNDS.lastIndex)
    return when (pack) {
        SoundPack.CLASSIC -> CATCH_EFFECT_SOUNDS[index]
        SoundPack.KIDS_VOICE, SoundPack.REAL_KIDS ->
            KIDS_VOICE_CATCH_SOUNDS[index]
        SoundPack.ANIMALS -> ANIMAL_CATCH_SOUNDS[index]
    }
}

/**
 * Echte Kinder-Clips (CC0) je Ereignis im Paket
 * [SoundPack.REAL_KIDS]; null = synthetisierte Stimme.
 * Clips liegen als Base64-Ogg in RealKidClips.kt, Quellen
 * und Lizenzen in docs/SOUNDS.md.
 */
fun realKidClipFor(id: SoundId): String? = when (id) {
    SoundId.CHEER, SoundId.ROUND_END_WIN -> "kid_jubel"
    SoundId.GIGGLE -> "kid_hihihi"
    SoundId.COUNTDOWN_GO, SoundId.START_CALL -> "kid_yay"
    SoundId.FREED, SoundId.TREAT -> "kid_wow"
    SoundId.CROWN -> "kid_jubel"
    SoundId.DASH, SoundId.POWERUP_TURBO -> "kid_hui"
    SoundId.SAFE_ISLAND_END -> "kid_hopp"
    SoundId.ROUND_END -> "kid_lachen"
    else -> null
}

/** Echte Fang-Reaktion je Effekt (rotiert die Clips). */
fun realKidCatchClip(emojiIndex: Int): String =
    REAL_KID_CATCH_CLIPS[
        emojiIndex.coerceIn(0, REAL_KID_CATCH_CLIPS.lastIndex)
    ]

val REAL_KID_CATCH_CLIPS: List<String> = listOf(
    "kid_fang", "kid_jubel", "kid_hihihi", "kid_hui",
    "kid_wow", "kid_hui", "kid_hihihi", "kid_hui",
    "kid_wow", "kid_fang", "kid_lachen", "kid_fang"
)
