package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.CatchEffectStyle
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.RandomCharacter

enum class JoystickSide { LEFT, RIGHT }

data class StoredProfile(
    val profile: PlayerProfile = PlayerProfile(),
    val joystickSide: JoystickSide = JoystickSide.LEFT,
    /** Rundendauer fürs Bot-Training in Sekunden (Presets oder frei). */
    val roundSeconds: Int = 90,
    /** Wie gut die Bots sind (Training und Host-Lobby). */
    val botSkill: BotSkill = BotSkill.FLOTT,
    /** Wie viele Bots im Training mitspielen (1-8, Standard 5). */
    val botCount: Int = Balance.DEFAULT_TRAINING_BOTS,
    /**
     * Persönlicher Fang-Effekt. Liegt bewusst getrennt vom
     * Zufalls-Charakter, damit 🎲 ihn nicht ändert; er bleibt
     * über App-Starts gespeichert (Simons Wunsch, 2026-12-21).
     */
    val catchEffect: CatchEffect = CatchEffect(),
    /** Gewählter Spielmodus (Training + Startwert Host-Lobby). */
    val gameMode: GameModeType = GameModeType.CLASSIC
) {
    /** Profil mit dem gespeicherten Fang-Effekt (für Spiel/Netz). */
    val effectiveProfile: PlayerProfile
        get() = profile.copy(catchEffect = catchEffect)
}

/**
 * Speichert Einstellungen lokal (kein Konto, keine Cloud).
 *
 * Name und Figur werden bewusst NICHT gespeichert: Bei jedem App-Start
 * wird ein zufälliger Charakter gewürfelt (Simons Wunsch, 2026-12-20).
 * Joystick-Seite, Rundendauer, Bot-Stärke, Bot-Anzahl, Fang-Effekt
 * und Spielmodus bleiben dagegen erhalten.
 */
class ProfileStore(context: Context) {

    private val prefs = context.getSharedPreferences("wuselfang_profile", Context.MODE_PRIVATE)

    fun load(): StoredProfile = StoredProfile(
        profile = RandomCharacter.create(),
        joystickSide = enumValue(KEY_JOYSTICK_SIDE, JoystickSide.LEFT),
        roundSeconds = Balance.clampRoundSeconds(prefs.getInt(KEY_ROUND_SECONDS, 90)),
        botSkill = enumValue(KEY_BOT_SKILL, BotSkill.FLOTT),
        botCount = Balance.clampTrainingBots(
            prefs.getInt(KEY_BOT_COUNT, Balance.DEFAULT_TRAINING_BOTS)
        ),
        catchEffect = CatchEffect(
            emojiIndex = prefs.getInt(KEY_EFFECT_EMOJI, 0),
            style = enumValue(KEY_EFFECT_STYLE, CatchEffectStyle.RISE)
        ).sanitized(),
        gameMode = enumValue(KEY_GAME_MODE, GameModeType.CLASSIC)
    )

    fun save(stored: StoredProfile) {
        prefs.edit()
            // Alte Name-/Figur-Werte aus früheren Versionen entfernen,
            // damit der Zufalls-Charakter beim Start immer gewinnt.
            .remove(KEY_NAME)
            .remove(KEY_COLOR)
            .remove(KEY_SHAPE)
            .remove(KEY_EARS)
            .remove(KEY_EYES)
            .remove(KEY_MOUTH)
            .remove(KEY_ACCESSORY)
            .putString(KEY_JOYSTICK_SIDE, stored.joystickSide.name)
            .putInt(KEY_ROUND_SECONDS, stored.roundSeconds)
            .putString(KEY_BOT_SKILL, stored.botSkill.name)
            .putInt(KEY_BOT_COUNT, Balance.clampTrainingBots(stored.botCount))
            .putInt(KEY_EFFECT_EMOJI, stored.catchEffect.sanitized().emojiIndex)
            .putString(KEY_EFFECT_STYLE, stored.catchEffect.style.name)
            .putString(KEY_GAME_MODE, stored.gameMode.name)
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
        const val KEY_BOT_SKILL = "bot_skill"
        const val KEY_BOT_COUNT = "bot_count"
        const val KEY_EFFECT_EMOJI = "catch_effect_emoji"
        const val KEY_EFFECT_STYLE = "catch_effect_style"
        const val KEY_GAME_MODE = "game_mode"
    }
}
