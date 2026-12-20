package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.PlayerProfile

enum class JoystickSide { LEFT, RIGHT }

data class StoredProfile(
    val profile: PlayerProfile = PlayerProfile(),
    val joystickSide: JoystickSide = JoystickSide.LEFT,
    /** Rundendauer fürs Bot-Training in Sekunden (Presets oder frei). */
    val roundSeconds: Int = 90
)

/** Speichert Name, Figur und Einstellungen lokal (kein Konto, keine Cloud). */
class ProfileStore(context: Context) {

    private val prefs = context.getSharedPreferences("wuselfang_profile", Context.MODE_PRIVATE)

    fun load(): StoredProfile {
        val figure = FigureConfig(
            bodyColorArgb = prefs.getLong(KEY_COLOR, FigureConfig().bodyColorArgb),
            bodyShape = enumValue(KEY_SHAPE, BodyShape.ROUND),
            ears = enumValue(KEY_EARS, Ears.POINTY),
            eyes = enumValue(KEY_EYES, Eyes.DOTS),
            mouth = enumValue(KEY_MOUTH, Mouth.SMILE),
            accessory = enumValue(KEY_ACCESSORY, Accessory.NONE)
        )
        return StoredProfile(
            profile = PlayerProfile(
                name = prefs.getString(KEY_NAME, "Wusel") ?: "Wusel",
                figure = figure
            ),
            joystickSide = enumValue(KEY_JOYSTICK_SIDE, JoystickSide.LEFT),
            roundSeconds = com.github.shaeusler15.wuselfang.core.Balance
                .clampRoundSeconds(prefs.getInt(KEY_ROUND_SECONDS, 90))
        )
    }

    fun save(stored: StoredProfile) {
        val figure = stored.profile.figure
        prefs.edit()
            .putString(KEY_NAME, stored.profile.name)
            .putLong(KEY_COLOR, figure.bodyColorArgb)
            .putString(KEY_SHAPE, figure.bodyShape.name)
            .putString(KEY_EARS, figure.ears.name)
            .putString(KEY_EYES, figure.eyes.name)
            .putString(KEY_MOUTH, figure.mouth.name)
            .putString(KEY_ACCESSORY, figure.accessory.name)
            .putString(KEY_JOYSTICK_SIDE, stored.joystickSide.name)
            .putInt(KEY_ROUND_SECONDS, stored.roundSeconds)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumValue(key: String, fallback: T): T {
        val name = prefs.getString(key, null) ?: return fallback
        return enumValues<T>().firstOrNull { it.name == name } ?: fallback
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_COLOR = "body_color"
        const val KEY_SHAPE = "body_shape"
        const val KEY_EARS = "ears"
        const val KEY_EYES = "eyes"
        const val KEY_MOUTH = "mouth"
        const val KEY_ACCESSORY = "accessory"
        const val KEY_JOYSTICK_SIDE = "joystick_side"
        const val KEY_ROUND_SECONDS = "round_seconds"
    }
}
