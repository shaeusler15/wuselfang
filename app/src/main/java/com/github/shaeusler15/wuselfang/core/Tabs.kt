package com.github.shaeusler15.wuselfang.core

/**
 * Tab-Navigation unten wie Magic Sort (v0.10.0; Reihenfolge
 * v0.13.0, Simons Wunsch): 🏠 Home, 🎨 Figur, 🏆 Album,
 * ⚙️ Optionen ganz rechts.
 * Wischen wechselt den Tab. Unterbereiche (Spiel-Einstellungen,
 * Eltern, Lobby, Spiel) bleiben eigene Seiten mit Zurück unten.
 * Reine Logik, gezeichnet wird in ui/TabNavigation.kt.
 */
enum class MainTab(val label: String, val emoji: String) {
    HOME("Home", "🏠"),
    FIGURE("Wusel", "🎨"),
    ALBUM("Album", "🏆"),
    SETTINGS("Einstellungen", "⚙️");

    val displayName: String get() = "$emoji $label"
}

object TabLogic {

    /** Reihenfolge der Tab-Leiste (Optionen ganz rechts). */
    val tabs: List<MainTab> = MainTab.entries

    fun tabAt(index: Int): MainTab =
        tabs[index.coerceIn(0, tabs.lastIndex)]

    fun indexOf(tab: MainTab): Int = tab.ordinal

    /** Wischen nach links/rechts, an den Rändern geklemmt. */
    fun swiped(current: MainTab, direction: Int): MainTab =
        tabAt(current.ordinal + direction.coerceIn(-1, 1))
}
