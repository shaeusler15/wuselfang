package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Responsive Layouts (v0.7.1): Foldable zu-/aufgeklappt,
 * Handy hoch/quer, Tablet. Fenstergrößen in dp, wie Compose
 * sie liefert (Magic V3: außen schmal ~360, innen fast
 * quadratisch ~800, normales Handy quer ~800x360).
 */
class ResponsiveTest {

    @Test
    fun `Fenstergroessen-Klassen an den Breakpoints`() {
        assertEquals(
            WidthClass.COMPACT,
            ResponsiveLogic.widthClassForWidthDp(360)
        )
        assertEquals(
            WidthClass.COMPACT,
            ResponsiveLogic.widthClassForWidthDp(599)
        )
        assertEquals(
            WidthClass.MEDIUM,
            ResponsiveLogic.widthClassForWidthDp(600)
        )
        assertEquals(
            WidthClass.MEDIUM,
            ResponsiveLogic.widthClassForWidthDp(800)
        )
        assertEquals(
            WidthClass.EXPANDED,
            ResponsiveLogic.widthClassForWidthDp(840)
        )
        assertEquals(
            WidthClass.EXPANDED,
            ResponsiveLogic.widthClassForWidthDp(1280)
        )
    }

    @Test
    fun `Zwei Spalten ab 720 dp Breite`() {
        // Handy hoch / Foldable zugeklappt: eine Spalte.
        assertFalse(ResponsiveLogic.useTwoColumns(360, 800))
        assertFalse(ResponsiveLogic.useTwoColumns(412, 915))
        // Foldable aufgeklappt (fast quadratisch): zwei Spalten.
        assertTrue(ResponsiveLogic.useTwoColumns(800, 780))
        // Handy quer breit genug: zwei Spalten.
        assertTrue(ResponsiveLogic.useTwoColumns(800, 360))
        // Kleines Handy quer: eine scrollbare Spalte.
        assertFalse(ResponsiveLogic.useTwoColumns(640, 360))
        // Tablet: zwei Spalten.
        assertTrue(ResponsiveLogic.useTwoColumns(1280, 800))
    }

    @Test
    fun `Inhaltsbreite wird begrenzt statt gestreckt`() {
        // Schmal: volle Breite.
        assertEquals(360, ResponsiveLogic.contentMaxWidthDp(360, false))
        assertEquals(360, ResponsiveLogic.contentMaxWidthDp(360, true))
        // Aufgeklappt einspaltig: max. 720, zentriert.
        assertEquals(720, ResponsiveLogic.contentMaxWidthDp(800, false))
        // Zweispaltig darf breiter, aber gedeckelt.
        assertEquals(800, ResponsiveLogic.contentMaxWidthDp(800, true))
        assertEquals(1040, ResponsiveLogic.contentMaxWidthDp(1600, true))
        assertEquals(720, ResponsiveLogic.contentMaxWidthDp(1600, false))
    }

    @Test
    fun `Querformat und kompakte Spiel-HUD`() {
        assertTrue(ResponsiveLogic.isLandscape(800, 360))
        assertFalse(ResponsiveLogic.isLandscape(360, 800))
        assertFalse(ResponsiveLogic.isLandscape(800, 800))
        // Handy quer: kompakte HUD, Arena nutzt die Höhe.
        assertTrue(ResponsiveLogic.compactGameHud(800, 360))
        // Foldable-Außendisplay schmal: kompakt, Pillen umbrechen.
        assertTrue(ResponsiveLogic.compactGameHud(360, 800))
        // Aufgeklappt / Tablet hoch: normale HUD.
        assertFalse(ResponsiveLogic.compactGameHud(800, 780))
        assertFalse(ResponsiveLogic.compactGameHud(412, 915))
    }
}
