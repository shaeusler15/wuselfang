package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Responsive Layout, Mobile First (v0.7.3, docs/LAYOUT.md):
 * genau drei Modi – MOBILE (Handy hoch, Referenzfall),
 * LANDSCAPE (Handy quer), LARGE (Tablet/Foldable offen,
 * Zwei-Daumen-Bedienung). Fenstergrößen in dp, wie Compose
 * sie liefert (Magic V3: außen schmal ~360, innen fast
 * quadratisch ~800, normales Handy quer ~800x360).
 */
class ResponsiveTest {

    @Test
    fun `MOBILE ist der Referenzfall Handy hoch`() {
        assertEquals(
            LayoutMode.MOBILE,
            ResponsiveLogic.layoutMode(360, 800)
        )
        assertEquals(
            LayoutMode.MOBILE,
            ResponsiveLogic.layoutMode(412, 915)
        )
        // Foldable zugeklappt (schmales Außendisplay).
        assertEquals(
            LayoutMode.MOBILE,
            ResponsiveLogic.layoutMode(344, 882)
        )
        // Quadratisch-klein bleibt Mobile First, eine Spalte.
        assertEquals(
            LayoutMode.MOBILE,
            ResponsiveLogic.layoutMode(500, 500)
        )
    }

    @Test
    fun `LANDSCAPE ist Handy quer`() {
        assertEquals(
            LayoutMode.LANDSCAPE,
            ResponsiveLogic.layoutMode(800, 360)
        )
        assertEquals(
            LayoutMode.LANDSCAPE,
            ResponsiveLogic.layoutMode(640, 360)
        )
        assertTrue(ResponsiveLogic.isLandscape(800, 360))
        assertFalse(ResponsiveLogic.isLandscape(360, 800))
        assertFalse(ResponsiveLogic.isLandscape(800, 800))
    }

    @Test
    fun `LARGE ist Tablet oder Foldable aufgeklappt`() {
        // Foldable aufgeklappt, fast quadratisch.
        assertEquals(
            LayoutMode.LARGE,
            ResponsiveLogic.layoutMode(800, 780)
        )
        // Tablet hoch und quer.
        assertEquals(
            LayoutMode.LARGE,
            ResponsiveLogic.layoutMode(800, 1280)
        )
        assertEquals(
            LayoutMode.LARGE,
            ResponsiveLogic.layoutMode(1280, 800)
        )
        // Breakpoint: beide Seiten >= 600 dp.
        assertEquals(
            LayoutMode.LARGE,
            ResponsiveLogic.layoutMode(600, 600)
        )
        assertEquals(
            LayoutMode.LANDSCAPE,
            ResponsiveLogic.layoutMode(800, 599)
        )
    }

    @Test
    fun `Zwei Spalten nur wo natuerlich`() {
        // Handy hoch: eine Spalte.
        assertFalse(ResponsiveLogic.useTwoColumns(360, 800))
        // Handy quer breit genug: zwei Spalten, sonst eine.
        assertTrue(ResponsiveLogic.useTwoColumns(800, 360))
        assertFalse(ResponsiveLogic.useTwoColumns(640, 360))
        // LARGE: zwei Spalten (Start, Editor, Eltern-Bereich).
        assertTrue(ResponsiveLogic.useTwoColumns(800, 780))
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
    fun `Arena nutzt maximalen Platz schmal und hoch`() {
        // Foldable-Außendisplay (Simons Screenshot): fast
        // volle Breite statt wie vorher (344-28)/1,07 = 295 dp.
        assertEquals(
            336,
            ResponsiveLogic.arenaDiameterDp(344, 882, false)
        )
        // Normales Handy hoch.
        assertEquals(
            352,
            ResponsiveLogic.arenaDiameterDp(360, 800, false)
        )
        assertEquals(
            404,
            ResponsiveLogic.arenaDiameterDp(412, 915, false)
        )
        // Tablet hoch: Breite begrenzt, nicht die Höhe.
        assertEquals(
            792,
            ResponsiveLogic.arenaDiameterDp(800, 1280, false)
        )
    }

    @Test
    fun `Arena quer und aufgeklappt nutzt kleinere Seite`() {
        // Handy quer: Höhe maximal ausnutzen.
        assertEquals(
            352,
            ResponsiveLogic.arenaDiameterDp(800, 360, true)
        )
        // Foldable aufgeklappt, fast quadratisch.
        assertEquals(
            772,
            ResponsiveLogic.arenaDiameterDp(800, 780, true)
        )
        // Tablet quer.
        assertEquals(
            792,
            ResponsiveLogic.arenaDiameterDp(1280, 800, true)
        )
    }

    @Test
    fun `Schlanke Spiel-Steuerung auf kleinem Display`() {
        // Papas Handy: schmal + große Schrift (v0.12.4).
        assertTrue(
            ResponsiveLogic.compactGameHud(320, 560, 1.35f)
        )
        assertTrue(
            ResponsiveLogic.compactGameHud(320, 800, 1.0f)
        )
        assertTrue(
            ResponsiveLogic.compactGameHud(400, 800, 1.3f)
        )
        // Normales Handy bleibt normal.
        assertFalse(
            ResponsiveLogic.compactGameHud(400, 800, 1.0f)
        )
    }

    @Test
    fun `Grosse Schrift oder Anzeige kuerzt Wording`() {
        assertTrue(ResponsiveLogic.largeText(320, 1.0f))
        assertTrue(ResponsiveLogic.largeText(400, 1.35f))
        assertFalse(ResponsiveLogic.largeText(400, 1.0f))
        assertEquals("Update 🔄", CompactLabels.update(true))
        assertTrue(CompactLabels.update(false).contains("Version"))
        assertTrue(CompactLabels.needsInfo("x".repeat(91)))
        assertFalse(CompactLabels.needsInfo("kurz"))
    }

    @Test
    fun `Arena bleibt bei niedrigen Fenstern spielbar`() {
        // Niedriges Hochformat: Kopfzeile + Daumenzone
        // bleiben frei, Arena schrumpft statt zu überlappen.
        assertEquals(
            292,
            ResponsiveLogic.arenaDiameterDp(360, 500, false)
        )
        // Winzige/degenerierte Fenster: nie negativ.
        assertEquals(
            0,
            ResponsiveLogic.arenaDiameterDp(0, 0, false)
        )
        assertEquals(
            0,
            ResponsiveLogic.arenaDiameterDp(100, 100, false)
        )
        assertEquals(
            0,
            ResponsiveLogic.arenaDiameterDp(4, 4, true)
        )
    }
}
