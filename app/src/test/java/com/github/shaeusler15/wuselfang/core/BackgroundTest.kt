package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Wählbare Hintergründe (v0.7.5): vier Themen,
 * Sonnenuntergang als Standard, Fallback bei
 * unbekanntem gespeicherten Wert, Animation Default an.
 */
class BackgroundTest {

    @Test
    fun `fuenf Themen mit Sonnenuntergang als Standard`() {
        assertEquals(5, BackgroundTheme.entries.size)
        assertEquals(
            BackgroundTheme.SUNSET, BackgroundTheme.DEFAULT
        )
        assertEquals(
            BackgroundTheme.SUNSET,
            BackgroundSettings().theme
        )
        assertTrue(BackgroundSettings().animated)
    }

    @Test
    fun `gespeicherte Auswahl wird gelesen`() {
        for (theme in BackgroundTheme.entries) {
            assertEquals(
                theme, BackgroundTheme.fromStored(theme.name)
            )
            assertEquals(
                theme,
                BackgroundSettings.fromStored(theme.name, true).theme
            )
        }
    }

    @Test
    fun `unbekannter Wert faellt auf Standard zurueck`() {
        assertEquals(
            BackgroundTheme.SUNSET,
            BackgroundTheme.fromStored(null)
        )
        assertEquals(
            BackgroundTheme.SUNSET,
            BackgroundTheme.fromStored("")
        )
        assertEquals(
            BackgroundTheme.SUNSET,
            BackgroundTheme.fromStored("GALAXIE")
        )
    }

    @Test
    fun `Animations-Schalter bleibt erhalten`() {
        assertFalse(
            BackgroundSettings.fromStored("DESERT", false).animated
        )
        assertEquals(
            BackgroundTheme.DESERT,
            BackgroundSettings.fromStored("DESERT", false).theme
        )
        assertTrue(
            BackgroundSettings.fromStored("MEADOW", true).animated
        )
    }

    @Test
    fun `Raeume je Tab zugeordnet`() {
        // v0.14.0: Durchschalten = Raum betreten.
        assertEquals(
            RoomKind.STAGE, RoomKind.forTab(MainTab.HOME)
        )
        assertEquals(
            RoomKind.DRESSING, RoomKind.forTab(MainTab.FIGURE)
        )
        assertEquals(
            RoomKind.COLLECTION, RoomKind.forTab(MainTab.ALBUM)
        )
        assertEquals(
            RoomKind.WORKSHOP, RoomKind.forTab(MainTab.SETTINGS)
        )
        assertEquals(
            BackgroundTheme.ROOMS,
            BackgroundTheme.fromStored("ROOMS")
        )
    }

    @Test
    fun `transparente Karten bleiben lesbar`() {
        // v0.14.0: Karte mit CARD_ALPHA über dem dunkelsten
        // Raum-Ton – Tinte muss klar lesbar bleiben.
        val cardOverRoom = WarmPalette.compositeOver(
            WarmPalette.CARD,
            WarmPalette.CARD_ALPHA.toDouble(),
            WarmPalette.ROOM_DARKEST_WALL
        )
        assertTrue(
            WarmPalette.contrastRatio(
                WarmPalette.INK, cardOverRoom
            ) >= 4.5
        )
        val tabOverRoom = WarmPalette.compositeOver(
            WarmPalette.CARD,
            WarmPalette.TAB_BAR_ALPHA.toDouble(),
            WarmPalette.ROOM_DARKEST_WALL
        )
        assertTrue(
            WarmPalette.contrastRatio(
                WarmPalette.INK, tabOverRoom
            ) >= 4.5
        )
        // Transparenz ist echt, aber dezent.
        assertTrue(WarmPalette.CARD_ALPHA in 0.75f..0.92f)
        assertTrue(WarmPalette.TAB_BAR_ALPHA in 0.75f..0.92f)
        assertTrue(WarmPalette.BUTTON_ALPHA in 0.85f..0.98f)
    }
}
