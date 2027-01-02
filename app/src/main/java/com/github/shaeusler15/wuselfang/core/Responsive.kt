package com.github.shaeusler15.wuselfang.core

/**
 * Responsive Layout, Mobile First (v0.7.3, Regeln in
 * docs/LAYOUT.md). Reine Logik, damit die wenigen Breakpoints
 * unit-testbar sind. Es gibt genau drei Modi:
 *
 * - MOBILE: Handy hoch / Foldable zugeklappt. Referenzfall:
 *   eine Spalte, Inhalt scrollt, Aktionen unten beim Daumen.
 * - LANDSCAPE: Handy quer (breiter als hoch, aber schmal in
 *   der Höhe). Gleiche Logik wie MOBILE, Arena volle Höhe,
 *   Steuerung unten links/rechts, HUD oben nur Anzeige.
 * - LARGE: Tablet / Foldable aufgeklappt (beide Seiten
 *   >= 600 dp). Zwei-Daumen-Bedienung: Aktionen unten links
 *   und unten rechts in den Ecken, Inhalt zentriert mit
 *   Maximalbreite, zwei Spalten nur wo natürlich.
 */
enum class LayoutMode { MOBILE, LANDSCAPE, LARGE }

object ResponsiveLogic {

    /** Beide Fensterseiten ab hier = Tablet/Foldable offen. */
    const val LARGE_MIN_DP = 600

    /** Zwei Spalten im Handy-Querformat erst ab dieser Breite. */
    const val LANDSCAPE_TWO_COLUMN_MIN_DP = 720

    /** Maximale Inhaltsbreite einspaltig (lesbar, zentriert). */
    const val SINGLE_COLUMN_MAX_DP = 720

    /** Maximale Inhaltsbreite zweispaltig. */
    const val TWO_COLUMN_MAX_DP = 1040

    fun layoutMode(widthDp: Int, heightDp: Int): LayoutMode =
        when {
            minOf(widthDp, heightDp) >= LARGE_MIN_DP ->
                LayoutMode.LARGE
            widthDp > heightDp -> LayoutMode.LANDSCAPE
            else -> LayoutMode.MOBILE
        }

    fun isLandscape(widthDp: Int, heightDp: Int): Boolean =
        widthDp > heightDp

    /**
     * Schlanke Spiel-Steuerung (v0.12.4, Papas Handy): kleines
     * Display oder große System-Schrift. Dann nur Icon-Knöpfe
     * in der Kopfzeile, kleiner Flitz/Hinweis, Joystick-Fläche
     * unten maximal frei statt gestapelter Pillen.
     */
    /** Große Schrift/Anzeige (v0.18.0): gekürztes Wording. */
    fun largeText(widthDp: Int, fontScale: Float): Boolean =
        widthDp < 370 || fontScale > 1.15f

    fun compactGameHud(
        widthDp: Int,
        heightDp: Int,
        fontScale: Float
    ): Boolean =
        widthDp < 370 || heightDp < 640 || fontScale > 1.15f

    /**
     * Zwei Spalten (z. B. Figur links, Aktionen rechts) nur,
     * wo es natürlich ist: auf LARGE immer, im Handy-
     * Querformat nur mit genug Breite, sonst eine Spalte.
     */
    /**
     * Two tab pages side by side (v0.25.2, Simon):
     * foldable opened / wide screen with enough height.
     * A landscape phone stays on single pages, its
     * height is too small for two full tab columns.
     */
    fun useTwoTabPages(widthDp: Int, heightDp: Int): Boolean =
        widthDp >= LARGE_MIN_DP && heightDp >= 480

    fun useTwoColumns(widthDp: Int, heightDp: Int): Boolean =
        when (layoutMode(widthDp, heightDp)) {
            LayoutMode.LARGE -> true
            LayoutMode.LANDSCAPE ->
                widthDp >= LANDSCAPE_TWO_COLUMN_MIN_DP
            LayoutMode.MOBILE -> false
        }

    /**
     * Inhaltsbreite in dp: nie breiter als das Fenster,
     * einspaltig max. 720 dp, zweispaltig max. 1040 dp
     * (Rest wird zentriert mit Rand gefüllt statt gestreckt).
     * Die untere Aktionsleiste ist davon ausgenommen, sie
     * spannt immer die volle Breite (Daumen-Ecken auf LARGE).
     */
    fun contentMaxWidthDp(widthDp: Int, twoColumn: Boolean): Int =
        minOf(
            widthDp,
            if (twoColumn) TWO_COLUMN_MAX_DP
            else SINGLE_COLUMN_MAX_DP
        )

    /** Minimaler Rand links/rechts der Arena (fast randlos). */
    const val ARENA_EDGE_MARGIN_DP = 4

    /** Kompakte Spiel-Kopfzeile oben (eine Zeile + Hinweis). */
    const val ARENA_HEADER_RESERVE_DP = 76

    /** Daumenzone unten (Steuerung + Abbrechen-Pille). */
    const val ARENA_CONTROLS_RESERVE_DP = 132

    /**
     * Arena-Durchmesser in dp (v0.7.4, Simons Screenshot-
     * Feedback): maximaler Platz, auf kleinen Displays sonst
     * schwer zu sehen.
     *
     * Hochformat: volle Fensterbreite minus minimalem Rand,
     * Arena direkt unter der kompakten Kopfzeile (nicht
     * vertikal mittig), unten bleibt die Daumenzone frei.
     * Nur wenn das Fenster dafür zu niedrig ist, begrenzt
     * die Höhe (Kopfzeile + Daumenzone bleiben frei).
     * Querformat/Foldable: kleinere Fensterseite maximal,
     * Kopfzeile/Steuerung liegen als Overlay in den Ecken.
     * Nie negativ.
     */
    fun arenaDiameterDp(
        widthDp: Int,
        heightDp: Int,
        landscape: Boolean
    ): Int {
        val byWidth = widthDp - 2 * ARENA_EDGE_MARGIN_DP
        val byHeight = if (landscape) {
            heightDp - 2 * ARENA_EDGE_MARGIN_DP
        } else {
            heightDp - ARENA_HEADER_RESERVE_DP -
                ARENA_CONTROLS_RESERVE_DP
        }
        return minOf(byWidth, byHeight).coerceAtLeast(0)
    }
}

/** Gekürztes Wording bei großer Schrift (v0.18.0). */
object CompactLabels {
    fun update(large: Boolean) = if (large) "Update 🔄" else "Auf neueste Version prüfen 🔄"
    fun checking(large: Boolean) = if (large) "Prüfe … 🔍" else "Ich schaue kurz nach … 🔍"
    fun install(large: Boolean, latest: String?) =
        if (large) "Installieren ⬇️" else "Neue Version v$latest – jetzt installieren ⬇️"
    /** Lange Erklärtexte hinter ⓘ statt Scrollwand. */
    fun needsInfo(text: String) = text.length > 90
}
