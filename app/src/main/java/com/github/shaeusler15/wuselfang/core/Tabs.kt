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

/**
 * Wide screens (v0.25.2, Simon): a foldable opened up
 * shows two tab pages side by side instead of four
 * single pages - Home + Wusel, then Album + Optionen
 * after one swipe. Pure mapping, easy to revert: the
 * narrow pager keeps using [TabLogic] unchanged.
 */
object WideTabPages {
    const val PAGE_COUNT = 2

    fun tabsForPage(page: Int): List<MainTab> =
        if (page <= 0) {
            listOf(MainTab.HOME, MainTab.FIGURE)
        } else {
            listOf(MainTab.ALBUM, MainTab.SETTINGS)
        }

    fun pageForTab(tab: MainTab): Int =
        if (tab == MainTab.HOME || tab == MainTab.FIGURE) 0 else 1

    /** Background panorama position of a wide page. */
    fun roomPosition(page: Float): Float =
        page.coerceIn(0f, 1f) * 2f + 0.5f
}

/**
 * Cute run between Home and Wusel (v0.25.2, Simon):
 * switching between the two tabs that both show the
 * own Wusel lets a duplicate dash across with fast
 * little feet and take its place on the other side.
 * Pure timing/pose logic; drawing in ui/WuselRun.kt.
 */
object WuselRunLogic {
    const val DURATION_MS = 680

    fun shouldRun(from: MainTab, to: MainTab): Boolean =
        (from == MainTab.HOME && to == MainTab.FIGURE) ||
            (from == MainTab.FIGURE && to == MainTab.HOME)

    /** +1 runs right (Home to Wusel), -1 runs left. */
    fun direction(from: MainTab, to: MainTab): Int =
        if (to == MainTab.FIGURE) 1 else -1

    /** Fast start, soft landing (ease-out cubic). */
    fun eased(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        val inv = 1f - p
        return 1f - inv * inv * inv
    }

    /** Foot alternation phase, many quick little steps. */
    fun footPhase(progress: Float): Float =
        progress.coerceIn(0f, 1f) * 9f

    /** Ghost copies fade in quickly and out at landing. */
    fun ghostAlpha(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return when {
            p < 0.12f -> p / 0.12f
            p > 0.78f -> (1f - p) / 0.22f
            else -> 1f
        }.coerceIn(0f, 1f)
    }

    /** Little squash when the runner arrives. */
    fun landingSquash(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return if (p < 0.82f) {
            0f
        } else {
            kotlin.math.sin((p - 0.82f) / 0.18f * Math.PI)
                .toFloat() * 0.16f
        }
    }
}
