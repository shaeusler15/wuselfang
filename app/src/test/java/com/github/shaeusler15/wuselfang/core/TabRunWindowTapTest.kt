package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.25.2 (Simon): wide two-page tabs, the cute run
 * between Home and Wusel, and tapping the window to
 * cycle day part and weather.
 */
class TabRunWindowTapTest {

    @Test
    fun `wide pages pair home wusel and album options`() {
        assertEquals(2, WideTabPages.PAGE_COUNT)
        assertEquals(
            listOf(MainTab.HOME, MainTab.FIGURE),
            WideTabPages.tabsForPage(0)
        )
        assertEquals(
            listOf(MainTab.ALBUM, MainTab.SETTINGS),
            WideTabPages.tabsForPage(1)
        )
        assertEquals(0, WideTabPages.pageForTab(MainTab.HOME))
        assertEquals(0, WideTabPages.pageForTab(MainTab.FIGURE))
        assertEquals(1, WideTabPages.pageForTab(MainTab.ALBUM))
        assertEquals(
            1, WideTabPages.pageForTab(MainTab.SETTINGS)
        )
        // Panorama sits between the paired areas.
        assertEquals(0.5f, WideTabPages.roomPosition(0f), 0.001f)
        assertEquals(2.5f, WideTabPages.roomPosition(1f), 0.001f)
        assertEquals(1.5f, WideTabPages.roomPosition(0.5f), 0.001f)
    }

    @Test
    fun `two tab pages only on wide tall screens`() {
        // Foldable opened, almost square.
        assertTrue(ResponsiveLogic.useTwoTabPages(800, 780))
        assertTrue(ResponsiveLogic.useTwoTabPages(600, 600))
        // Phone portrait and foldable closed stay single.
        assertFalse(ResponsiveLogic.useTwoTabPages(360, 800))
        assertFalse(ResponsiveLogic.useTwoTabPages(344, 882))
        // Landscape phone: wide but too short.
        assertFalse(ResponsiveLogic.useTwoTabPages(800, 360))
    }

    @Test
    fun `run only between home and wusel`() {
        assertTrue(
            WuselRunLogic.shouldRun(MainTab.HOME, MainTab.FIGURE)
        )
        assertTrue(
            WuselRunLogic.shouldRun(MainTab.FIGURE, MainTab.HOME)
        )
        assertFalse(
            WuselRunLogic.shouldRun(MainTab.HOME, MainTab.ALBUM)
        )
        assertFalse(
            WuselRunLogic.shouldRun(
                MainTab.FIGURE, MainTab.SETTINGS
            )
        )
        assertFalse(
            WuselRunLogic.shouldRun(MainTab.HOME, MainTab.HOME)
        )
        assertEquals(
            1,
            WuselRunLogic.direction(MainTab.HOME, MainTab.FIGURE)
        )
        assertEquals(
            -1,
            WuselRunLogic.direction(MainTab.FIGURE, MainTab.HOME)
        )
    }

    @Test
    fun `run pose eases lands and ghosts fade`() {
        assertEquals(0f, WuselRunLogic.eased(0f), 0.001f)
        assertEquals(1f, WuselRunLogic.eased(1f), 0.001f)
        // Fast start: half time is already most of the way.
        assertTrue(WuselRunLogic.eased(0.5f) > 0.8f)
        assertEquals(0f, WuselRunLogic.ghostAlpha(0f), 0.001f)
        assertEquals(1f, WuselRunLogic.ghostAlpha(0.5f), 0.001f)
        assertEquals(0f, WuselRunLogic.ghostAlpha(1f), 0.001f)
        assertEquals(
            0f, WuselRunLogic.landingSquash(0.5f), 0.001f
        )
        assertTrue(WuselRunLogic.landingSquash(0.91f) > 0.1f)
        assertTrue(WuselRunLogic.footPhase(1f) >= 8f)
    }

    @Test
    fun `window tap cycles day part and weather`() {
        var atmosphere = SeasonalAtmosphere(
            season = Season.WINTER,
            dayPart = DayPart.DAWN,
            weather = WindowWeather.CLEAR,
            birds = false,
            holiday = SeasonalHoliday.NONE
        )
        val seenParts = mutableListOf<DayPart>()
        val seenWeather = mutableListOf<WindowWeather>()
        repeat(5) {
            atmosphere = WindowTapLogic.tapped(atmosphere)
            seenParts += atmosphere.dayPart
            seenWeather += atmosphere.weather
        }
        assertEquals(
            listOf(
                DayPart.DAY, DayPart.DUSK, DayPart.NIGHT,
                DayPart.DAWN, DayPart.DAY
            ),
            seenParts
        )
        // Winter cycle includes snow, then wraps around.
        assertEquals(
            listOf(
                WindowWeather.SNOW, WindowWeather.CLOUDY,
                WindowWeather.FOG, WindowWeather.RAIN,
                WindowWeather.CLEAR
            ),
            seenWeather
        )
        // Summer never cycles into snow or fog.
        assertEquals(
            listOf(
                WindowWeather.CLEAR, WindowWeather.CLOUDY,
                WindowWeather.RAIN
            ),
            WindowTapLogic.weatherCycle(Season.SUMMER)
        )
        // Unknown weather for the season restarts safely.
        assertEquals(
            WindowWeather.CLEAR,
            WindowTapLogic.nextWeather(
                Season.SUMMER, WindowWeather.SNOW
            )
        )
    }

    @Test
    fun `window tap label is friendly`() {
        val label = WindowTapLogic.label(
            SeasonalAtmosphere(
                season = Season.SPRING,
                dayPart = DayPart.DUSK,
                weather = WindowWeather.RAIN,
                birds = false,
                holiday = SeasonalHoliday.NONE
            )
        )
        assertTrue(label.contains("Abend"))
        assertTrue(label.contains("Regen"))
    }
}
