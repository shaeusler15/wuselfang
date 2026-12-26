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
        // Simon v0.18.0: 0.55 Standard / 0.96 deckend,
        // voll bleibt voll. Ehrlich gegen dunkelsten UND
        // hellsten Panorama-Pixel (#130200 / #FEFAF9):
        // INK (abgedunkelt) hält >= 4.5 auf Karte/Tab/
        // Wusel-Gruppe, MUTED (abgedunkelt) >= 4.0 –
        // über dem extremen dunklen Einzelpixel unter
        // AA-Kleinschrift 4.5, das ist der Preis der
        // 55 %; Album gesammelt 0.96 hält >= 4.5,
        // Album offen (❓) 0.55 wie Standard.
        for (roomTone in listOf(
            WarmPalette.ROOM_DARKEST_WALL,
            WarmPalette.ROOM_LIGHTEST_WALL
        )) {
            for (alpha in listOf(
                WarmPalette.CARD_ALPHA,
                WarmPalette.TAB_BAR_ALPHA,
                WarmPalette.WUSEL_GROUP_ALPHA,
                WarmPalette.ALBUM_OPEN_ALPHA
            )) {
                val overRoom = WarmPalette.compositeOver(
                    WarmPalette.CARD, alpha.toDouble(), roomTone
                )
                assertTrue(
                    WarmPalette.contrastRatio(
                        WarmPalette.INK, overRoom
                    ) >= 4.5
                )
                assertTrue(
                    WarmPalette.contrastRatio(
                        WarmPalette.MUTED, overRoom
                    ) >= 4.0
                )
            }
            // Knopf 0.55: Weiß auf dunklem Grün, große
            // fette Schrift mit Schatten (Schatten nicht
            // im Verhältnis) – ohne Schatten über
            // hellstem Pixel ~2.3, dunkelstem ~10.6.
            val buttonOverRoom = WarmPalette.compositeOver(
                WarmPalette.MEADOW_DARK,
                WarmPalette.BUTTON_ALPHA.toDouble(),
                roomTone
            )
            assertTrue(
                WarmPalette.contrastRatio(
                    0xFFFFFFFF, buttonOverRoom
                ) >= 2.2
            )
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
        // Simons Werte v0.18.0 exakt festgehalten.
        assertTrue(WarmPalette.SURFACE_ALPHA == 0.55f)
        assertTrue(WarmPalette.DENSE_SURFACE_ALPHA == 0.96f)
        assertTrue(WarmPalette.CARD_ALPHA == 0.55f)
        assertTrue(WarmPalette.TAB_BAR_ALPHA == 0.55f)
        assertTrue(WarmPalette.BUTTON_ALPHA == 0.55f)
        assertTrue(WarmPalette.WUSEL_GROUP_ALPHA == 0.55f)
        assertTrue(WarmPalette.ALBUM_CARD_ALPHA == 0.96f)
        assertTrue(WarmPalette.ALBUM_OPEN_ALPHA == 0.55f)
    }
}
