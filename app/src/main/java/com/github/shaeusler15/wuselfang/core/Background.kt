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
    MEADOW("🌿", "Wiese"),

    /**
     * Räume (v0.14.0, Simons Wunsch nach den Magic-Sort-
     * Screenshots): Jede Menüseite ist ein eigener Raum,
     * beim Durchschalten der Tabs betritt man ihn und der
     * Hintergrund wechselt sanft mit (siehe [RoomKind]).
     * Eigene Canvas-Zeichnung, keine fremden Assets.
     */
    ROOMS("🏠", "Räume");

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

/**
 * Die Räume des Räume-Hintergrunds (v0.14.0): Home ist
 * die gemütliche Bühne für die Figur, Figur die Ankleide
 * mit Spiegel, Album das Sammelzimmer mit Regal und
 * Albumtisch, Optionen die Werkstatt/Schaltzentrale.
 * Spiel-Einstellungen und Elternbereich gehören zur
 * Werkstatt, Lobby/Spiel bleiben ruhig auf der Bühne.
 */
enum class RoomKind {
    STAGE, DRESSING, COLLECTION, WORKSHOP;

    companion object {
        /** Raum zu einem Tab (Durchschalten = Raum betreten). */
        fun forTab(tab: MainTab): RoomKind = when (tab) {
            MainTab.HOME -> STAGE
            MainTab.FIGURE -> DRESSING
            MainTab.ALBUM -> COLLECTION
            MainTab.SETTINGS -> WORKSHOP
        }
    }
}
