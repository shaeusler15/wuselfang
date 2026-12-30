package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Release log and window glass (v0.24.0, Simon): the
 * in-app "Was ist neu?" always starts with the running
 * version, and the glass pane fogs, frosts and carries
 * raindrops exactly when the season says so.
 */
class ReleaseLogGlassTest {

    @Test
    fun `release log starts with running version`() {
        val newest = ReleaseLog.entries.first()
        assertEquals(AppVersion.NAME, newest.version)
        assertTrue(ReleaseLog.isCurrent(newest))
        assertNotNull(ReleaseLog.entryFor(AppVersion.NAME))
        assertNull(ReleaseLog.entryFor("9.9.9"))
    }

    @Test
    fun `release log entries are complete and unique`() {
        val versions = ReleaseLog.entries.map { it.version }
        assertEquals(versions.size, versions.toSet().size)
        for (entry in ReleaseLog.entries) {
            assertTrue(entry.title.isNotBlank())
            assertTrue(entry.date.isNotBlank())
            assertTrue(entry.highlights.isNotEmpty())
            for (highlight in entry.highlights) {
                assertTrue(highlight.isNotBlank())
            }
        }
        // Recent milestones stay readable in the app.
        for (version in listOf(
            "0.23.0", "0.22.0", "0.20.0", "0.17.0"
        )) {
            assertNotNull(ReleaseLog.entryFor(version))
        }
    }

    private fun atmosphere(
        season: Season,
        dayPart: DayPart,
        weather: WindowWeather
    ) = SeasonalAtmosphere(
        season = season,
        dayPart = dayPart,
        weather = weather,
        birds = false,
        holiday = SeasonalHoliday.NONE
    )

    @Test
    fun `winter night fogs and frosts the pane`() {
        val glass = WindowGlassLogic.forAtmosphere(
            atmosphere(
                Season.WINTER, DayPart.NIGHT,
                WindowWeather.SNOW
            )
        )
        assertTrue(glass.condensation >= 0.8f)
        assertTrue(glass.frost)
        assertTrue(glass.snowOnSill)
        assertFalse(glass.raindrops)
        assertTrue(glass.warmReflection)
        assertTrue(glass.reflection < 0.5f)
    }

    @Test
    fun `rain puts droplets on the glass`() {
        val glass = WindowGlassLogic.forAtmosphere(
            atmosphere(
                Season.AUTUMN, DayPart.DAY,
                WindowWeather.RAIN
            )
        )
        assertTrue(glass.raindrops)
        assertFalse(glass.frost)
        assertFalse(glass.snowOnSill)
        assertTrue(glass.condensation > 0f)
    }

    @Test
    fun `summer day pane stays clear and reflective`() {
        val glass = WindowGlassLogic.forAtmosphere(
            atmosphere(
                Season.SUMMER, DayPart.DAY,
                WindowWeather.CLEAR
            )
        )
        assertEquals(0f, glass.condensation, 0.001f)
        assertFalse(glass.frost)
        assertFalse(glass.raindrops)
        assertFalse(glass.warmReflection)
        assertTrue(glass.reflection >= 0.7f)
    }

    @Test
    fun `chilly evening hazes gently`() {
        val glass = WindowGlassLogic.forAtmosphere(
            atmosphere(
                Season.SPRING, DayPart.DUSK,
                WindowWeather.CLEAR
            )
        )
        assertTrue(glass.condensation in 0.1f..0.5f)
        assertTrue(glass.warmReflection)
        assertFalse(glass.frost)
    }
}
