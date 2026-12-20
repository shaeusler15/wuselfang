package com.github.shaeusler15.wuselfang.core

import kotlin.random.Random

/**
 * Zufälliger Charakter: Bei jedem App-Start bekommt man einen neuen
 * niedlichen Namen und eine zufällig gewürfelte Figur (Simons Wunsch,
 * 2026-12-20). Im Editor lässt sich alles anpassen oder neu würfeln.
 * Reines Kotlin mit injizierbarem [Random], damit per Test prüfbar.
 */
object RandomCharacter {

    /** Niedliche Namen – bewusst ohne die Bot-Namen (Mimi, Poldi, …). */
    val NAMES: List<String> = listOf(
        "Wuschel", "Knuffel", "Pummel", "Flocke", "Krümel",
        "Schnuffi", "Wölkchen", "Puschel", "Knuddel", "Muffin",
        "Keks", "Pudding", "Waffel", "Zimt", "Honig",
        "Nudel", "Bommel", "Flauschi", "Kuller", "Murmel",
        "Pieps", "Quietsch", "Rübe", "Schnurzel", "Stups",
        "Taps", "Wackel", "Zottel", "Brummel", "Hoppel",
        "Kringel", "Mops", "Püppi", "Schluffi", "Töffel",
        "Wirbel", "Zausel", "Knirps", "Pfötchen", "Schnuffel"
    )

    fun create(random: Random = Random.Default): PlayerProfile = PlayerProfile(
        name = NAMES[random.nextInt(NAMES.size)],
        figure = FigureConfig(
            bodyColorArgb = FIGURE_BODY_COLORS[random.nextInt(FIGURE_BODY_COLORS.size)],
            bodyShape = BodyShape.entries[random.nextInt(BodyShape.entries.size)],
            ears = Ears.entries[random.nextInt(Ears.entries.size)],
            eyes = Eyes.entries[random.nextInt(Eyes.entries.size)],
            mouth = Mouth.entries[random.nextInt(Mouth.entries.size)],
            accessory = Accessory.entries[random.nextInt(Accessory.entries.size)]
        )
    )
}
