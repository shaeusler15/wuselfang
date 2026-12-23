package com.github.shaeusler15.wuselfang.core

/**
 * Responsive Layouts für Foldables, Tablets und Querformat
 * (v0.7.1). Reine Logik, damit Breakpoints unit-testbar sind.
 *
 * Fenstergrößen-Klassen (Material-Standard):
 * - COMPACT  < 600 dp: normales Handy hoch, Foldable zugeklappt
 *   (schmales Außendisplay)
 * - MEDIUM   600–839 dp: Foldable aufgeklappt (fast quadratisch),
 *   kleines Tablet, Handy quer
 * - EXPANDED >= 840 dp: großes Tablet / aufgeklappt quer
 *
 * Zwei Spalten lohnen sich ab 720 dp Breite (aufgeklapptes
 * Foldable, Tablet, Handy quer mit genug Breite). Inhalte werden
 * sonst zentriert und auf eine lesbare Maximalbreite begrenzt,
 * statt endlos breit gezogen zu werden.
 */
enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

object ResponsiveLogic {

    const val MEDIUM_MIN_DP = 600
    const val EXPANDED_MIN_DP = 840
    const val TWO_COLUMN_MIN_DP = 720

    /** Maximale Inhaltsbreite einspaltig (lesbar, zentriert). */
    const val SINGLE_COLUMN_MAX_DP = 720

    /** Maximale Inhaltsbreite zweispaltig. */
    const val TWO_COLUMN_MAX_DP = 1040

    fun widthClassForWidthDp(widthDp: Int): WidthClass = when {
        widthDp < MEDIUM_MIN_DP -> WidthClass.COMPACT
        widthDp < EXPANDED_MIN_DP -> WidthClass.MEDIUM
        else -> WidthClass.EXPANDED
    }

    fun isLandscape(widthDp: Int, heightDp: Int): Boolean =
        widthDp > heightDp

    /**
     * Zwei-Spalten-Layout (z. B. Figur links, Aktionen rechts),
     * sobald genug Breite da ist – aufgeklapptes Foldable,
     * Tablet oder breites Handy-Querformat.
     */
    fun useTwoColumns(widthDp: Int, heightDp: Int): Boolean =
        widthDp >= TWO_COLUMN_MIN_DP

    /**
     * Inhaltsbreite in dp: nie breiter als das Fenster, einspaltig
     * max. 720 dp, zweispaltig max. 1040 dp (Rest wird zentriert
     * mit Rand gefüllt statt gestreckt).
     */
    fun contentMaxWidthDp(widthDp: Int, twoColumn: Boolean): Int =
        minOf(
            widthDp,
            if (twoColumn) TWO_COLUMN_MAX_DP else SINGLE_COLUMN_MAX_DP
        )

    /**
     * Kompakte Spiel-HUD (eine Zeile, Pillen dürfen umbrechen),
     * wenn die Höhe knapp ist (Handy quer) oder die Breite schmal
     * (Foldable-Außendisplay).
     */
    fun compactGameHud(widthDp: Int, heightDp: Int): Boolean =
        heightDp < 500 || widthDp < 400
}
