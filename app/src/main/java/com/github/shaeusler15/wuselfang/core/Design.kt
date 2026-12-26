package com.github.shaeusler15.wuselfang.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Warmes Design-System (v0.10.0, Simons Wunsch: „Magic Sort
 * fühlt sich wärmer an, Wuselfang wirkt noch etwas kalt“).
 *
 * Kinderpsychologie dahinter:
 * - Warme Farben (Creme, Pfirsich, Honig, Wiesen-Grün) statt
 *   kalter Grauflächen: wirkt wie ein Kinderzimmer, nicht wie
 *   ein Büro-Programm. Passt zu den gezeichneten Hintergründen.
 * - Große Touch-Ziele (mind. 56 dp hoch) in der Daumenzone:
 *   Kinder-Motorik ist grob, Fehl-Tipps frustrieren.
 * - Wiedererkennung durch Farben + Icons statt Text: Jede
 *   Aktion hat ihre eigene warme Farbe und ein Emoji.
 * - Runde Formen + weiche Schatten: nichts Spitzes, nichts
 *   Strenges. Knöpfe sehen „drückbar“ aus (3D-Kante unten).
 * - Sofortiges freundliches Feedback: Knöpfe federn beim
 *   Drücken, Tabs hüpfen, Sounds/Haptik bestätigen.
 * - Keine Sackgassen: Jede Seite hat einen klaren nächsten
 *   Schritt und einen sichtbaren Weg zurück (Tab/Zurück).
 * - Lesbarkeit bleibt: dunkle warme Tinte auf Creme, Kontrast
 *   per Test geprüft (WCAG-Verhältnis).
 */
object WarmPalette {
    /** Warme Tinte statt Schwarz/Grau. */
    const val INK: Long = 0xFF3B2F2F
    const val MUTED: Long = 0xFF6B5B4A

    /** Creme-Hintergrund wie warmes Papier. */
    const val CREAM: Long = 0xFFFFF6E8
    const val CARD: Long = 0xFFFFFCF4
    const val CARD_BORDER: Long = 0xFFF0DEC3

    /** Wiesen-Grün: Hauptaktion (Los geht's). */
    const val MEADOW: Long = 0xFF43A85C
    const val MEADOW_DARK: Long = 0xFF2E7D4F
    const val MEADOW_SOFT: Long = 0xFFE3F4DC

    /** Honig/Orange: zweite Aktion, Wärme. */
    const val HONEY: Long = 0xFFFFB84D
    const val HONEY_DARK: Long = 0xFFB26A00
    const val PEACH: Long = 0xFFFFE3C2
    const val PEACH_SOFT: Long = 0xFFFFF0DC

    /** Beeren-Rosa: Herz/Album, sparsam als Akzent. */
    const val BERRY: Long = 0xFFFF8FA3
    const val BERRY_SOFT: Long = 0xFFFFE4EA

    /** Himmel als ruhiger Gegenpol, nie kalt-grau. */
    const val SKY_SOFT: Long = 0xFFDFF2FB

    /**
     * Transparente Menü-Flächen (v0.14.0, Sweet Spot
     * v0.17.0, Simon: gut durchsehen, Text immer lesbar):
     * Karten/Tab-Leiste lassen den Raum durchscheinen,
     * bleiben aber hell genug, dass auch die leisere
     * MUTED-Schrift über der dunkelsten Stelle des
     * Kinderzimmer-Panoramas >= 4.5 Kontrast hält
     * (WCAG AA, ohne den hellen Schleier mitzuzählen).
     * Gemessen am Asset (2048x973): dunkelster Pixel
     * #130200, hellster #FEFAF9 – Karte 0.85 -> 4.52,
     * Tab 0.85 -> 4.52 über dem dunkelsten Pixel.
     * Darunter (z. B. 0.78) kippt MUTED auf ~3.9.
     * Simon v0.17.4: Nur zwei Deckkraft-Werte für alle
     * UI-Flächen der App – 0.85 Standard (Karten, Knöpfe,
     * Chips, Tab-Leiste, Gruppen der Wusel-Seite mit
     * Zufall/Dein Name/Persönlichkeit) und 0.96 deckend
     * (Album-Karten, Rang-/Sprechblasen-Pillen, Joystick-
     * Knopf); was schon voll deckend war, bleibt voll.
     * Deko/Animationen sind ausgenommen. Hinweis: Weiß
     * auf dem dunklen
     * Knopf-Grün hält bei 0.85 über dem hellsten Pixel
     * 3.81 (große fette Schrift, WCAG-AA-Großtext >= 3),
     * über dem dunkelsten 6.4; Karten-Schrift bei 0.85
     * hält MUTED 4.52, Album bei 0.96 deutlich mehr.
     * Kontrast per Test gegen dunkelste/hellste Stelle.
     */
    const val SURFACE_ALPHA = 0.85f
    const val DENSE_SURFACE_ALPHA = 0.96f
    const val CARD_ALPHA = SURFACE_ALPHA
    const val TAB_BAR_ALPHA = SURFACE_ALPHA
    const val BUTTON_ALPHA = SURFACE_ALPHA
    const val WUSEL_GROUP_ALPHA = SURFACE_ALPHA
    const val ALBUM_CARD_ALPHA = DENSE_SURFACE_ALPHA

    /** Dunkelster Pixel des Panoramas (gemessen, Test). */
    const val ROOM_DARKEST_WALL: Long = 0xFF130200

    /** Hellster Pixel des Panoramas (gemessen, Test). */
    const val ROOM_LIGHTEST_WALL: Long = 0xFFFEFAF9

    /** Farbe mit Alpha über einer Hintergrundfarbe mischen. */
    fun compositeOver(
        foregroundArgb: Long,
        alpha: Double,
        backgroundArgb: Long
    ): Long {
        fun channel(shift: Int): Long {
            val fg = (foregroundArgb shr shift) and 0xFF
            val bg = (backgroundArgb shr shift) and 0xFF
            return Math.round(fg * alpha + bg * (1.0 - alpha))
        }
        return (0xFFL shl 24) or (channel(16) shl 16) or
            (channel(8) shl 8) or channel(0)
    }

    /** Mindest-Höhe für Kinder-Touch-Ziele in dp. */
    const val MIN_TOUCH_DP = 56

    /** WCAG-Kontrastverhältnis zweier ARGB-Farben (1..21). */
    fun contrastRatio(firstArgb: Long, secondArgb: Long): Double {
        val l1 = relativeLuminance(firstArgb)
        val l2 = relativeLuminance(secondArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val value = ((argb shr shift) and 0xFF).toDouble() / 255.0
            return if (value <= 0.03928) {
                value / 12.92
            } else {
                ((value + 0.055) / 1.055).pow(2.4)
            }
        }
        return 0.2126 * channel(16) +
            0.7152 * channel(8) +
            0.0722 * channel(0)
    }
}
