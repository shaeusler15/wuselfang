package com.github.shaeusler15.wuselfang.core

/**
 * Seasonal atmosphere for the children's room panorama
 * (v0.23.0, Simon): the window shows simulated weather
 * for the season and time of day, cute birds visit in
 * spring and summer, and Christmas / Easter decorations
 * appear in their season. Pure date logic, no internet
 * and no weather API - the "weather" is a gentle,
 * deterministic simulation from the calendar day, so it
 * changes from day to day but never within a day.
 * Drawing lives in ui/AppBackground.kt.
 */
enum class Season { SPRING, SUMMER, AUTUMN, WINTER }

enum class DayPart { NIGHT, DAWN, DAY, DUSK }

enum class WindowWeather { CLEAR, CLOUDY, RAIN, SNOW, FOG }

enum class SeasonalHoliday { NONE, CHRISTMAS, EASTER }

data class SeasonalAtmosphere(
    val season: Season,
    val dayPart: DayPart,
    val weather: WindowWeather,
    /** Cute birds outside the window (spring/summer day). */
    val birds: Boolean,
    val holiday: SeasonalHoliday
)

object SeasonalAtmosphereLogic {

    /** Northern-hemisphere meteorological seasons. */
    fun seasonFor(month: Int): Season = when (month) {
        3, 4, 5 -> Season.SPRING
        6, 7, 8 -> Season.SUMMER
        9, 10, 11 -> Season.AUTUMN
        else -> Season.WINTER
    }

    /**
     * Day part from the local hour, with sunrise/sunset
     * shifting by season: summer days are long, winter
     * days short, so the window is dark earlier in winter.
     */
    fun dayPartFor(season: Season, hour: Int): DayPart {
        val (sunrise, sunset) = when (season) {
            Season.SPRING -> 6 to 20
            Season.SUMMER -> 5 to 21
            Season.AUTUMN -> 7 to 18
            Season.WINTER -> 8 to 17
        }
        return when {
            hour == sunrise - 1 || hour == sunrise -> DayPart.DAWN
            hour == sunset || hour == sunset + 1 -> DayPart.DUSK
            hour in (sunrise + 1) until sunset -> DayPart.DAY
            else -> DayPart.NIGHT
        }
    }

    /**
     * Simulated weather for a calendar day: a stable hash
     * of the date picks from a season-typical mix, so snow
     * is common in winter, rain in autumn/spring, and
     * summer is mostly clear. Same day, same weather.
     */
    fun weatherFor(
        season: Season,
        year: Int,
        month: Int,
        day: Int
    ): WindowWeather {
        val roll = dayHash(year, month, day) % 100
        return when (season) {
            Season.WINTER -> when {
                roll < 40 -> WindowWeather.SNOW
                roll < 65 -> WindowWeather.CLOUDY
                roll < 80 -> WindowWeather.FOG
                roll < 92 -> WindowWeather.CLEAR
                else -> WindowWeather.RAIN
            }
            Season.SPRING -> when {
                roll < 40 -> WindowWeather.CLEAR
                roll < 65 -> WindowWeather.CLOUDY
                roll < 90 -> WindowWeather.RAIN
                else -> WindowWeather.FOG
            }
            Season.SUMMER -> when {
                roll < 65 -> WindowWeather.CLEAR
                roll < 85 -> WindowWeather.CLOUDY
                else -> WindowWeather.RAIN
            }
            Season.AUTUMN -> when {
                roll < 30 -> WindowWeather.CLOUDY
                roll < 60 -> WindowWeather.RAIN
                roll < 80 -> WindowWeather.FOG
                else -> WindowWeather.CLEAR
            }
        }
    }

    /** Stable small hash of a date (no randomness). */
    fun dayHash(year: Int, month: Int, day: Int): Int {
        var hash = year * 372 + month * 31 + day
        hash = hash * 1103515245 + 12345
        hash = hash xor (hash ushr 16)
        return hash and 0x7fffffff
    }

    /**
     * Easter Sunday (Gregorian computus, the anonymous
     * algorithm) as (month, day). Valid for all years
     * the app will ever see.
     */
    fun easterSunday(year: Int): Pair<Int, Int> {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return month to day
    }

    fun isLeapYear(year: Int): Boolean =
        year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

    fun dayOfYear(year: Int, month: Int, day: Int): Int {
        val monthDays = intArrayOf(
            31, if (isLeapYear(year)) 29 else 28, 31, 30,
            31, 30, 31, 31, 30, 31, 30, 31
        )
        var total = day
        for (m in 1 until month.coerceIn(1, 12)) {
            total += monthDays[m - 1]
        }
        return total
    }

    /**
     * Holiday decoration window: Christmas from 1 Dec
     * (advent) through 26 Dec, Easter from two weeks
     * before Easter Sunday through Easter Monday.
     */
    fun holidayFor(
        year: Int,
        month: Int,
        day: Int
    ): SeasonalHoliday {
        if (month == 12 && day in 1..26) {
            return SeasonalHoliday.CHRISTMAS
        }
        val (easterMonth, easterDay) = easterSunday(year)
        val today = dayOfYear(year, month, day)
        val easter = dayOfYear(year, easterMonth, easterDay)
        if (today in (easter - 14)..(easter + 1)) {
            return SeasonalHoliday.EASTER
        }
        return SeasonalHoliday.NONE
    }

    fun forDateTime(
        year: Int,
        month: Int,
        day: Int,
        hour: Int
    ): SeasonalAtmosphere {
        val season = seasonFor(month)
        val dayPart = dayPartFor(season, hour)
        val weather = weatherFor(season, year, month, day)
        val birds = (season == Season.SPRING ||
            season == Season.SUMMER) &&
            dayPart != DayPart.NIGHT &&
            weather != WindowWeather.RAIN &&
            weather != WindowWeather.SNOW
        return SeasonalAtmosphere(
            season = season,
            dayPart = dayPart,
            weather = weather,
            birds = birds,
            holiday = holidayFor(year, month, day)
        )
    }
}

/**
 * Tapping the window (v0.25.2, Simon): each tap moves
 * the view outside to the next part of the day
 * (dawn -> day -> dusk -> night -> dawn ...) and to
 * the next season-typical weather, so children can
 * play with the window. Session only, nothing stored;
 * the real simulated atmosphere returns on restart.
 */
object WindowTapLogic {

    fun nextDayPart(part: DayPart): DayPart = when (part) {
        DayPart.DAWN -> DayPart.DAY
        DayPart.DAY -> DayPart.DUSK
        DayPart.DUSK -> DayPart.NIGHT
        DayPart.NIGHT -> DayPart.DAWN
    }

    /** Weather cycle that fits the season. */
    fun weatherCycle(season: Season): List<WindowWeather> =
        when (season) {
            Season.WINTER -> listOf(
                WindowWeather.CLEAR, WindowWeather.SNOW,
                WindowWeather.CLOUDY, WindowWeather.FOG,
                WindowWeather.RAIN
            )
            Season.SUMMER -> listOf(
                WindowWeather.CLEAR, WindowWeather.CLOUDY,
                WindowWeather.RAIN
            )
            Season.SPRING, Season.AUTUMN -> listOf(
                WindowWeather.CLEAR, WindowWeather.CLOUDY,
                WindowWeather.RAIN, WindowWeather.FOG
            )
        }

    fun nextWeather(
        season: Season,
        weather: WindowWeather
    ): WindowWeather {
        val cycle = weatherCycle(season)
        val index = cycle.indexOf(weather)
        return cycle[(index + 1).mod(cycle.size)]
    }

    fun tapped(atmosphere: SeasonalAtmosphere):
        SeasonalAtmosphere {
        val dayPart = nextDayPart(atmosphere.dayPart)
        val weather = nextWeather(
            atmosphere.season, atmosphere.weather
        )
        val birds = (atmosphere.season == Season.SPRING ||
            atmosphere.season == Season.SUMMER) &&
            dayPart != DayPart.NIGHT &&
            weather != WindowWeather.RAIN &&
            weather != WindowWeather.SNOW
        return atmosphere.copy(
            dayPart = dayPart,
            weather = weather,
            birds = birds
        )
    }

    /** Short friendly label shown after a window tap. */
    fun label(atmosphere: SeasonalAtmosphere): String {
        val part = when (atmosphere.dayPart) {
            DayPart.DAWN -> "🌅 Morgen"
            DayPart.DAY -> "☀️ Tag"
            DayPart.DUSK -> "🌇 Abend"
            DayPart.NIGHT -> "🌙 Nacht"
        }
        val weather = when (atmosphere.weather) {
            WindowWeather.CLEAR -> "klar"
            WindowWeather.CLOUDY -> "wolken"
            WindowWeather.RAIN -> "Regen 🌧️"
            WindowWeather.SNOW -> "Schnee ❄️"
            WindowWeather.FOG -> "Nebel 🌫️"
        }
        return "$part · $weather"
    }
}
