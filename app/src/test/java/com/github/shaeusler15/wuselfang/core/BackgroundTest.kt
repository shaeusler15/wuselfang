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
    fun `vier Themen mit Sonnenuntergang als Standard`() {
        assertEquals(4, BackgroundTheme.entries.size)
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
}
