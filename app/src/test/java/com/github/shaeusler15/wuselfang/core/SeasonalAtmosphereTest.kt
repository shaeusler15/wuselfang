package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Seasonal window atmosphere (v0.23.0): season and
 * day-part boundaries, deterministic simulated weather,
 * birds only in spring/summer daytime, Christmas and
 * Easter decoration windows incl. the Easter computus.
 */
class SeasonalAtmosphereTest {

    @Test
    fun `seasons follow the calendar`() {
        assertEquals(Season.WINTER, SeasonalAtmosphereLogic.seasonFor(1))
        assertEquals(Season.WINTER, SeasonalAtmosphereLogic.seasonFor(2))
        assertEquals(Season.SPRING, SeasonalAtmosphereLogic.seasonFor(3))
        assertEquals(Season.SPRING, SeasonalAtmosphereLogic.seasonFor(5))
        assertEquals(Season.SUMMER, SeasonalAtmosphereLogic.seasonFor(6))
        assertEquals(Season.SUMMER, SeasonalAtmosphereLogic.seasonFor(8))
        assertEquals(Season.AUTUMN, SeasonalAtmosphereLogic.seasonFor(9))
        assertEquals(Season.AUTUMN, SeasonalAtmosphereLogic.seasonFor(11))
        assertEquals(Season.WINTER, SeasonalAtmosphereLogic.seasonFor(12))
    }

    @Test
    fun `day parts shift with the season`() {
        // Summer: long day, dawn early, dusk late.
        assertEquals(
            DayPart.DAWN,
            SeasonalAtmosphereLogic.dayPartFor(Season.SUMMER, 5)
        )
        assertEquals(
            DayPart.DAY,
            SeasonalAtmosphereLogic.dayPartFor(Season.SUMMER, 12)
        )
        assertEquals(
            DayPart.DUSK,
            SeasonalAtmosphereLogic.dayPartFor(Season.SUMMER, 21)
        )
        assertEquals(
            DayPart.NIGHT,
            SeasonalAtmosphereLogic.dayPartFor(Season.SUMMER, 23)
        )
        // Winter: dark at 17-18 already, dawn at 8.
        assertEquals(
            DayPart.DAWN,
            SeasonalAtmosphereLogic.dayPartFor(Season.WINTER, 8)
        )
        assertEquals(
            DayPart.DAY,
            SeasonalAtmosphereLogic.dayPartFor(Season.WINTER, 12)
        )
        assertEquals(
            DayPart.DUSK,
            SeasonalAtmosphereLogic.dayPartFor(Season.WINTER, 17)
        )
        assertEquals(
            DayPart.NIGHT,
            SeasonalAtmosphereLogic.dayPartFor(Season.WINTER, 19)
        )
        // Every hour maps to exactly one part, all seasons.
        for (season in Season.entries) {
            for (hour in 0..23) {
                SeasonalAtmosphereLogic.dayPartFor(season, hour)
            }
        }
    }

    @Test
    fun `weather is deterministic and season typical`() {
        // Same day, same weather - no flickering.
        assertEquals(
            SeasonalAtmosphereLogic.weatherFor(Season.WINTER, 2026, 12, 30),
            SeasonalAtmosphereLogic.weatherFor(Season.WINTER, 2026, 12, 30)
        )
        // Over a whole year: snow only in winter, summer
        // mostly clear, autumn often rain/fog/cloud.
        var summerClear = 0
        var summerDays = 0
        var winterSnow = 0
        for (month in 1..12) {
            val season = SeasonalAtmosphereLogic.seasonFor(month)
            for (day in 1..28) {
                val weather = SeasonalAtmosphereLogic.weatherFor(
                    season, 2027, month, day
                )
                if (weather == WindowWeather.SNOW) {
                    assertEquals(Season.WINTER, season)
                    winterSnow++
                }
                if (season == Season.SUMMER) {
                    summerDays++
                    if (weather == WindowWeather.CLEAR) summerClear++
                }
            }
        }
        assertTrue("winter snow days: $winterSnow", winterSnow > 10)
        assertTrue(
            "summer clear $summerClear/$summerDays",
            summerClear > summerDays / 2
        )
    }

    @Test
    fun `easter sunday computus known years`() {
        // Known Easter Sundays.
        assertEquals(4 to 20, SeasonalAtmosphereLogic.easterSunday(2025))
        assertEquals(4 to 5, SeasonalAtmosphereLogic.easterSunday(2026))
        assertEquals(3 to 28, SeasonalAtmosphereLogic.easterSunday(2027))
        assertEquals(4 to 16, SeasonalAtmosphereLogic.easterSunday(2028))
        assertEquals(4 to 1, SeasonalAtmosphereLogic.easterSunday(2029))
        assertEquals(4 to 21, SeasonalAtmosphereLogic.easterSunday(2030))
        assertEquals(3 to 22, SeasonalAtmosphereLogic.easterSunday(2285))
        // Always a Sunday window: 22 Mar .. 25 Apr.
        for (year in 2024..2100) {
            val (month, day) = SeasonalAtmosphereLogic.easterSunday(year)
            assertTrue(month == 3 || month == 4)
            if (month == 3) assertTrue(day >= 22)
            if (month == 4) assertTrue(day <= 25)
        }
    }

    @Test
    fun `christmas and easter decoration windows`() {
        // Advent through Boxing Day, not before/after.
        assertEquals(
            SeasonalHoliday.NONE,
            SeasonalAtmosphereLogic.holidayFor(2026, 11, 30)
        )
        assertEquals(
            SeasonalHoliday.CHRISTMAS,
            SeasonalAtmosphereLogic.holidayFor(2026, 12, 1)
        )
        assertEquals(
            SeasonalHoliday.CHRISTMAS,
            SeasonalAtmosphereLogic.holidayFor(2026, 12, 24)
        )
        assertEquals(
            SeasonalHoliday.CHRISTMAS,
            SeasonalAtmosphereLogic.holidayFor(2026, 12, 26)
        )
        assertEquals(
            SeasonalHoliday.NONE,
            SeasonalAtmosphereLogic.holidayFor(2026, 12, 27)
        )
        assertEquals(
            SeasonalHoliday.NONE,
            SeasonalAtmosphereLogic.holidayFor(2027, 1, 6)
        )
        // Easter 2026 = 5 Apr: two weeks before through
        // Easter Monday (6 Apr), not after.
        assertEquals(
            SeasonalHoliday.NONE,
            SeasonalAtmosphereLogic.holidayFor(2026, 3, 21)
        )
        assertEquals(
            SeasonalHoliday.EASTER,
            SeasonalAtmosphereLogic.holidayFor(2026, 3, 22)
        )
        assertEquals(
            SeasonalHoliday.EASTER,
            SeasonalAtmosphereLogic.holidayFor(2026, 4, 5)
        )
        assertEquals(
            SeasonalHoliday.EASTER,
            SeasonalAtmosphereLogic.holidayFor(2026, 4, 6)
        )
        assertEquals(
            SeasonalHoliday.NONE,
            SeasonalAtmosphereLogic.holidayFor(2026, 4, 7)
        )
        // Early Easter 2027 = 28 Mar still works.
        assertEquals(
            SeasonalHoliday.EASTER,
            SeasonalAtmosphereLogic.holidayFor(2027, 3, 28)
        )
    }

    @Test
    fun `birds only in spring and summer daytime`() {
        // Find a clear spring day and check birds at noon,
        // none at night, none in winter/autumn.
        var springDay: SeasonalAtmosphere? = null
        for (day in 1..28) {
            val atmo = SeasonalAtmosphereLogic.forDateTime(
                2027, 4, day, 12
            )
            if (atmo.weather == WindowWeather.CLEAR) {
                springDay = atmo
                break
            }
        }
        assertTrue(springDay != null && springDay.birds)
        assertFalse(
            SeasonalAtmosphereLogic.forDateTime(2027, 4, 10, 2).birds
        )
        assertFalse(
            SeasonalAtmosphereLogic.forDateTime(2027, 1, 10, 12).birds
        )
        assertFalse(
            SeasonalAtmosphereLogic.forDateTime(2027, 10, 10, 12).birds
        )
        // Summer noon birds on a clear/cloudy day exist.
        var summerBirds = false
        for (day in 1..28) {
            if (SeasonalAtmosphereLogic.forDateTime(
                    2027, 7, day, 12
                ).birds
            ) {
                summerBirds = true
                break
            }
        }
        assertTrue(summerBirds)
    }

    @Test
    fun `day of year and leap years`() {
        assertEquals(1, SeasonalAtmosphereLogic.dayOfYear(2027, 1, 1))
        assertEquals(59, SeasonalAtmosphereLogic.dayOfYear(2027, 2, 28))
        assertEquals(60, SeasonalAtmosphereLogic.dayOfYear(2027, 3, 1))
        assertEquals(60, SeasonalAtmosphereLogic.dayOfYear(2028, 2, 29))
        assertEquals(61, SeasonalAtmosphereLogic.dayOfYear(2028, 3, 1))
        assertEquals(365, SeasonalAtmosphereLogic.dayOfYear(2027, 12, 31))
        assertEquals(366, SeasonalAtmosphereLogic.dayOfYear(2028, 12, 31))
        assertTrue(SeasonalAtmosphereLogic.isLeapYear(2028))
        assertFalse(SeasonalAtmosphereLogic.isLeapYear(2027))
        assertFalse(SeasonalAtmosphereLogic.isLeapYear(2100))
        assertTrue(SeasonalAtmosphereLogic.isLeapYear(2000))
    }

    @Test
    fun `christmas eve evening atmosphere`() {
        val atmo = SeasonalAtmosphereLogic.forDateTime(2026, 12, 24, 18)
        assertEquals(Season.WINTER, atmo.season)
        assertEquals(DayPart.DUSK, atmo.dayPart)
        assertEquals(SeasonalHoliday.CHRISTMAS, atmo.holiday)
        assertFalse(atmo.birds)
    }
}
