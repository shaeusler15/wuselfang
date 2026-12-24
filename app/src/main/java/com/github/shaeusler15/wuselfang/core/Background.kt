package com.github.shaeusler15.wuselfang.core

/**
 * Wählbare animierte Hintergründe (v0.7.5, Simons
 * Entscheidung „Alle vier Hintergründe wählbar bauen“):
 * per Canvas gezeichnet, keine Bilddateien. Reine Logik
 * für Tests; gezeichnet wird in ui/AppBackground.kt.
 */
enum class BackgroundTheme(val emoji: String, val label: String) {
    SUNSET("🌅", "Sonnenuntergang"),
    MOUNTAINS("🏔️", "Berge"),
    DESERT("🏜️", "Wüste"),
    MEADOW("🌿", "Wiese");

    companion object {
        /** Standard ist der Sonnenuntergang. */
        val DEFAULT = SUNSET

        /** Unbekannter/fehlender Wert fällt auf den Standard. */
        fun fromStored(name: String?): BackgroundTheme =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/**
 * Hintergrund-Auswahl plus Animations-Schalter (Default an).
 * Animation läuft nur im Vordergrund und wird im Spiel
 * stark reduziert (Arena bleibt Fokus).
 */
data class BackgroundSettings(
    val theme: BackgroundTheme = BackgroundTheme.DEFAULT,
    val animated: Boolean = true
) {
    companion object {
        fun fromStored(
            themeName: String?,
            animated: Boolean
        ): BackgroundSettings = BackgroundSettings(
            theme = BackgroundTheme.fromStored(themeName),
            animated = animated
        )
    }
}
