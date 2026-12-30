package com.github.shaeusler15.wuselfang.core

/**
 * How the window glass itself behaves (v0.24.0, Simon:
 * the seasonal effect was too digital and blunt, and no
 * glass pane was visible at all). Pure logic so the
 * pane can be tested without drawing: condensation and
 * frost grow in the cold, raindrops sit on the glass
 * while it rains, and the warm room reflects in the
 * pane after dark. Drawing lives in ui/SeasonalOverlay.kt.
 */
data class WindowGlassState(
    /** 0 = clear pane, 1 = fully fogged corners. */
    val condensation: Float,
    /** Frost ferns creeping in from the corners. */
    val frost: Boolean,
    /** Droplets and runnels on the outside of the pane. */
    val raindrops: Boolean,
    /** Snow piled on the sill outside. */
    val snowOnSill: Boolean,
    /** 0..1 strength of the diagonal daylight reflection. */
    val reflection: Float,
    /** Warm interior light mirrored in the pane (evening). */
    val warmReflection: Boolean
)

object WindowGlassLogic {

    fun forAtmosphere(
        atmosphere: SeasonalAtmosphere
    ): WindowGlassState {
        val cold = atmosphere.season == Season.WINTER
        val chilly = atmosphere.season == Season.AUTUMN ||
            atmosphere.season == Season.SPRING
        val dark = atmosphere.dayPart == DayPart.NIGHT
        val twilight = atmosphere.dayPart == DayPart.DAWN ||
            atmosphere.dayPart == DayPart.DUSK
        // Warm room air meets a cold pane: strongest on
        // winter nights, a soft haze on chilly evenings,
        // none on a summer day.
        val condensation = when {
            cold && dark -> 0.9f
            cold && twilight -> 0.7f
            cold -> 0.5f
            chilly && dark -> 0.45f
            chilly && twilight -> 0.3f
            atmosphere.weather == WindowWeather.RAIN -> 0.35f
            atmosphere.weather == WindowWeather.FOG -> 0.3f
            else -> 0f
        }
        return WindowGlassState(
            condensation = condensation,
            frost = cold &&
                atmosphere.weather != WindowWeather.RAIN,
            raindrops =
                atmosphere.weather == WindowWeather.RAIN,
            snowOnSill = cold &&
                atmosphere.weather != WindowWeather.RAIN,
            // Daylight reflects most; at night the pane
            // turns into a soft mirror of the room instead.
            reflection = when (atmosphere.dayPart) {
                DayPart.DAY -> 0.8f
                DayPart.DAWN, DayPart.DUSK -> 0.55f
                DayPart.NIGHT -> 0.25f
            },
            warmReflection = dark || twilight
        )
    }
}
