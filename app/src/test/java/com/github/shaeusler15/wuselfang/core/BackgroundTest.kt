package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Room backgrounds (v0.24.0, Simon): twelve room variants
 * (winter morning added v0.25.0)
 * for target groups instead of the old landscapes,
 * children's room as default, migration of stored
 * landscape choices into the closest room, fallback for
 * unknown values, animation default on.
 */
class BackgroundTest {

    @Test
    fun `ten room variants with childrens room default`() {
        assertEquals(12, BackgroundTheme.entries.size)
        assertEquals(
            BackgroundTheme.CHILDREN, BackgroundTheme.DEFAULT
        )
        assertEquals(
            BackgroundTheme.CHILDREN,
            BackgroundSettings().theme
        )
        assertTrue(BackgroundSettings().animated)
        // Every target group Simon asked for is present.
        for (theme in listOf(
            BackgroundTheme.CHILDREN,
            BackgroundTheme.TEEN_BOY,
            BackgroundTheme.TEEN_GIRL,
            BackgroundTheme.ADULTS,
            BackgroundTheme.GRANDPARENTS,
            BackgroundTheme.GAMER,
            BackgroundTheme.NATURE,
            BackgroundTheme.BABY,
            BackgroundTheme.COOL,
            BackgroundTheme.WINTER_MORNING,
            BackgroundTheme.EASTER,
            BackgroundTheme.CHRISTMAS
        )) {
            assertTrue(theme.label.isNotBlank())
            assertTrue(theme.emoji.isNotBlank())
        }
    }

    @Test
    fun `stored room choice is read back`() {
        for (theme in BackgroundTheme.entries) {
            assertEquals(
                theme, BackgroundTheme.fromStored(theme.name)
            )
            assertEquals(
                theme,
                BackgroundSettings.fromStored(theme.name, true)
                    .theme
            )
        }
    }

    @Test
    fun `removed landscapes migrate to closest room`() {
        assertEquals(
            BackgroundTheme.CHILDREN,
            BackgroundTheme.fromStored("ROOMS")
        )
        assertEquals(
            BackgroundTheme.ADULTS,
            BackgroundTheme.fromStored("SUNSET")
        )
        assertEquals(
            BackgroundTheme.COOL,
            BackgroundTheme.fromStored("MOUNTAINS")
        )
        assertEquals(
            BackgroundTheme.GRANDPARENTS,
            BackgroundTheme.fromStored("DESERT")
        )
        assertEquals(
            BackgroundTheme.NATURE,
            BackgroundTheme.fromStored("MEADOW")
        )
    }

    @Test
    fun `unknown value falls back to childrens room`() {
        assertEquals(
            BackgroundTheme.CHILDREN,
            BackgroundTheme.fromStored(null)
        )
        assertEquals(
            BackgroundTheme.CHILDREN,
            BackgroundTheme.fromStored("")
        )
        assertEquals(
            BackgroundTheme.CHILDREN,
            BackgroundTheme.fromStored("GALAXIE")
        )
    }

    @Test
    fun `animation switch survives migration`() {
        assertFalse(
            BackgroundSettings.fromStored("DESERT", false)
                .animated
        )
        assertEquals(
            BackgroundTheme.GRANDPARENTS,
            BackgroundSettings.fromStored("DESERT", false).theme
        )
        assertTrue(
            BackgroundSettings.fromStored("MEADOW", true)
                .animated
        )
    }

    @Test
    fun `event rooms auto in season with opt out`() {
        val settings = BackgroundSettings(
            theme = BackgroundTheme.CHILDREN
        )
        assertTrue(settings.autoEventRooms)
        assertEquals(
            BackgroundTheme.EASTER,
            settings.effectiveTheme(SeasonalHoliday.EASTER)
        )
        assertEquals(
            BackgroundTheme.CHRISTMAS,
            settings.effectiveTheme(
                SeasonalHoliday.CHRISTMAS
            )
        )
        assertEquals(
            BackgroundTheme.CHILDREN,
            settings.effectiveTheme(SeasonalHoliday.NONE)
        )
        val optedOut = settings.copy(autoEventRooms = false)
        assertEquals(
            BackgroundTheme.CHILDREN,
            optedOut.effectiveTheme(SeasonalHoliday.EASTER)
        )
        assertEquals(
            BackgroundTheme.CHILDREN,
            optedOut.effectiveTheme(
                SeasonalHoliday.CHRISTMAS
            )
        )
        // Manual event choice works all year.
        assertEquals(
            BackgroundTheme.EASTER,
            BackgroundSettings(
                theme = BackgroundTheme.EASTER,
                autoEventRooms = false
            ).effectiveTheme(SeasonalHoliday.NONE)
        )
        assertFalse(
            BackgroundSettings.fromStored(
                "CHILDREN", true, false
            ).autoEventRooms
        )
    }

    @Test
    fun `room area per tab`() {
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
            RoomKind.WORKSHOP,
            RoomKind.forTab(MainTab.SETTINGS)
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
        // Simon: nur Deckkraft 0.55/0.96, Farben wie
        // vorher (keine Abdunklung, v0.18.1 zurück).
        // Ehrlich gegen dunkelsten/hellsten Pixel:
        // alte INK/MUTED auf 55-%-Karte über dunkelstem
        // Einzelpixel nur 3.9/2.0, über hellstem 12.5/6.3;
        // Album gesammelt 0.96 hält >= 4.5.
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
                    ) >= 3.8
                )
                assertTrue(
                    WarmPalette.contrastRatio(
                        WarmPalette.MUTED, overRoom
                    ) >= 1.9
                )
            }
            // Knopf 0.55: Weiß auf dunklem Grün, große
            // fette Schrift wie vorher – über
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
