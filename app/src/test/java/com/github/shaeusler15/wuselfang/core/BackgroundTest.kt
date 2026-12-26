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
    fun `Parallax Hintergrund faehrt Dreiviertel der Strecke`() {
        // v0.17.0 (Simon): Hintergrund-Offset = 75 % des
        // Inhalts-Offsets, auch in Zwischenständen.
        assertEquals(0.75f, RoomParallax.FACTOR, 0.0001f)
        assertEquals(0f, RoomParallax.offsetForPage(0f), 0.0001f)
        assertEquals(0.375f, RoomParallax.offsetForPage(0.5f), 0.0001f)
        assertEquals(0.75f, RoomParallax.offsetForPage(1f), 0.0001f)
        assertEquals(1.5f, RoomParallax.offsetForPage(2f), 0.0001f)
        assertEquals(2.25f, RoomParallax.offsetForPage(3f), 0.0001f)
        // Außerhalb 0..3 wird geklemmt (Pager-Überschwingen).
        assertEquals(0f, RoomParallax.offsetForPage(-0.4f), 0.0001f)
        assertEquals(2.25f, RoomParallax.offsetForPage(3.4f), 0.0001f)
        // Pixel-Offset: eine Seite wischen bewegt den
        // Hintergrund um 75 % der Breite, Inhalt um 100 %.
        val width = 400f
        val before = RoomParallax.roomOffsetPx(1, 0f, width)
        val after = RoomParallax.roomOffsetPx(1, 1f, width)
        assertEquals(0.75f * width, before - after, 0.01f)
        // Zwischenstand: halbe Seite -> 37,5 % Breite.
        val mid = RoomParallax.roomOffsetPx(1, 0.5f, width)
        assertEquals(0.375f * width, before - mid, 0.01f)
    }

    @Test
    fun `Panorama Ausschnitt je Tab Bereich erkennbar`() {
        // Hochformat Handy (400x800): schmale Scheibe in
        // voller Höhe, Schwenk links (Bett) nach rechts
        // (Spielkonsole), Fortschritt folgt Parallax 75 %.
        val crops = (0..3).map { page ->
            RoomAssetCamera.cropForPage(page.toFloat(), 0.5f)
        }
        assertEquals(0f, crops[0].left, 0.001f)
        assertEquals(1f, crops[0].height, 0.001f)
        assertTrue(crops[0].width in 0.20f..0.28f)
        for (i in 1..3) {
            assertTrue(crops[i].left > crops[i - 1].left)
        }
        assertEquals(
            1f, crops[3].left + crops[3].width, 0.001f
        )
        // Fokus-Mitten wandern über die vier Bereiche.
        val centers = crops.map { it.left + it.width / 2f }
        assertTrue(centers[0] < 0.25f)
        assertTrue(centers[1] in 0.25f..0.5f)
        assertTrue(centers[2] in 0.5f..0.75f)
        assertTrue(centers[3] > 0.75f)
        // Zwischenstand liegt zwischen den Bereichen.
        val mid = RoomAssetCamera.cropForPage(0.5f, 0.5f)
        assertTrue(mid.left > crops[0].left)
        assertTrue(mid.left < crops[1].left)
        // Quer/Foldable/OPA: Ausschnitt bleibt im Bild.
        for (aspect in listOf(2.0f, 1.11f, 0.57f, 0.86f)) {
            for (page in listOf(0f, 1.5f, 3f)) {
                val crop = RoomAssetCamera.cropForPage(page, aspect)
                assertTrue(crop.left >= 0f)
                assertTrue(crop.top >= 0f)
                assertTrue(crop.left + crop.width <= 1.001f)
                assertTrue(crop.top + crop.height <= 1.001f)
            }
        }
    }

    @Test
    fun `transparente Karten bleiben lesbar`() {
        // Sweet Spot v0.17.0: Karte/Tab-Leiste über dem
        // dunkelsten UND hellsten Pixel des Panoramas
        // (gemessen: #130200 / #FEFAF9, ohne Schleier) – auch die
        // leisere MUTED-Schrift hält >= 4.5 (WCAG AA).
        for (roomTone in listOf(
            WarmPalette.ROOM_DARKEST_WALL,
            WarmPalette.ROOM_LIGHTEST_WALL
        )) {
            val cardOverRoom = WarmPalette.compositeOver(
                WarmPalette.CARD,
                WarmPalette.CARD_ALPHA.toDouble(),
                roomTone
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    WarmPalette.INK, cardOverRoom
                ) >= 4.5
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    WarmPalette.MUTED, cardOverRoom
                ) >= 4.5
            )
            val tabOverRoom = WarmPalette.compositeOver(
                WarmPalette.CARD,
                WarmPalette.TAB_BAR_ALPHA.toDouble(),
                roomTone
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    WarmPalette.INK, tabOverRoom
                ) >= 4.5
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    WarmPalette.MUTED, tabOverRoom
                ) >= 4.5
            )
            // Knopf (Simon v0.17.4: 0.85): Weiß auf dem
            // dunklen Wiesen-Grün, große fette Schrift –
            // WCAG-AA-Großtext >= 3.0 über beiden Extremen
            // (hellstes 3.81, dunkelstes 6.4).
            val buttonOverRoom = WarmPalette.compositeOver(
                WarmPalette.MEADOW_DARK,
                WarmPalette.BUTTON_ALPHA.toDouble(),
                roomTone
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    0xFFFFFFFF, buttonOverRoom
                ) >= 3.0
            )
            // Wusel-Gruppen 0.85 wie Tab-Leiste: MUTED
            // hält >= 4.5 über beiden Extremen.
            val wuselOverRoom = WarmPalette.compositeOver(
                WarmPalette.CARD,
                WarmPalette.WUSEL_GROUP_ALPHA.toDouble(),
                roomTone
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    WarmPalette.MUTED, wuselOverRoom
                ) >= 4.5
            )
            // Album-Karten 0.96: Schrift klar lesbar.
            val albumOverRoom = WarmPalette.compositeOver(
                0xFFFFFFFF,
                WarmPalette.ALBUM_CARD_ALPHA.toDouble(),
                roomTone
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    WarmPalette.INK, albumOverRoom
                ) >= 4.5
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    WarmPalette.MUTED, albumOverRoom
                ) >= 4.5
            )
        }
        // Simons Werte v0.17.4 exakt festgehalten.
        assertTrue(WarmPalette.SURFACE_ALPHA == 0.85f)
        assertTrue(WarmPalette.DENSE_SURFACE_ALPHA == 0.96f)
        assertTrue(WarmPalette.CARD_ALPHA == 0.85f)
        assertTrue(WarmPalette.TAB_BAR_ALPHA == 0.85f)
        assertTrue(WarmPalette.BUTTON_ALPHA == 0.85f)
        assertTrue(WarmPalette.WUSEL_GROUP_ALPHA == 0.85f)
        assertTrue(WarmPalette.ALBUM_CARD_ALPHA == 0.96f)
    }
}
