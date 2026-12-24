package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.BackgroundSettings
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.ControlSettings
import com.github.shaeusler15.wuselfang.core.FeedbackSettings
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.RandomCharacter

enum class JoystickSide { LEFT, RIGHT }

/**
 * Joystick-Standard ist rechts (Simons Wunsch, v0.5.0: „standardmäßig
 * soll der Joystick rechts ausgewählt sein“). Reine Logik für Tests:
 * - Migration noch nicht gelaufen → einmalig rechts (auch wenn früher
 *   links gespeichert war, z. B. der alte Standard).
 * - Danach gilt die gespeicherte Auswahl; fehlt/kaputt → rechts.
 */
fun resolveJoystickSide(storedName: String?, migrationDone: Boolean): JoystickSide {
    if (!migrationDone) return JoystickSide.RIGHT
    return JoystickSide.entries.firstOrNull { it.name == storedName }
        ?: JoystickSide.RIGHT
}

data class StoredProfile(
    val profile: PlayerProfile = PlayerProfile(),
    val joystickSide: JoystickSide = JoystickSide.RIGHT,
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
    val gameMode: GameModeType = GameModeType.CLASSIC,
    /** Sounds/Vibration an-aus (Sprint 5, Default an). */
    val feedback: FeedbackSettings = FeedbackSettings(),
    /**
     * Gewählte Spiel-Modifier (Training + Startwert Host-Lobby).
     * Einzeln schaltbar, Standard alles aus.
     */
    val modifiers: ModifierSettings = ModifierSettings.NONE,
    /**
     * Steuerung (v0.7.1): Floating Joystick (Standard) oder
     * fester Joystick, plus Empfindlichkeit.
     */
    val controls: ControlSettings = ControlSettings(),
    /**
     * Wählbarer animierter Hintergrund (v0.7.5): vier
     * Themen, Sonnenuntergang Standard, Animation an.
     */
    val background: BackgroundSettings = BackgroundSettings()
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
 * Joystick-Seite, Rundendauer, Bot-Stärke, Bot-Anzahl, Fang-Effekt,
 * Spielmodus, Sound/Vibration und Modifier-Auswahl bleiben dagegen
 * erhalten.
 */
class ProfileStore(context: Context) {

    private val prefs = context.getSharedPreferences("wuselfang_profile", Context.MODE_PRIVATE)

    fun load(): StoredProfile {
        // Einmalige Migration auf Joystick rechts (v0.5.0): danach
        // bleibt Simons eigene Auswahl gespeichert.
        val migrationDone = prefs.getBoolean(KEY_JOYSTICK_RIGHT_MIGRATION, false)
        val joystickSide = resolveJoystickSide(
            prefs.getString(KEY_JOYSTICK_SIDE, null), migrationDone
        )
        if (!migrationDone) {
            prefs.edit()
                .putString(KEY_JOYSTICK_SIDE, joystickSide.name)
                .putBoolean(KEY_JOYSTICK_RIGHT_MIGRATION, true)
                .apply()
        }
        return StoredProfile(
        profile = RandomCharacter.create(),
        joystickSide = joystickSide,
        roundSeconds = Balance.clampRoundSeconds(prefs.getInt(KEY_ROUND_SECONDS, 90)),
        botSkill = enumValue(KEY_BOT_SKILL, BotSkill.FLOTT),
        botCount = Balance.clampTrainingBots(
            prefs.getInt(KEY_BOT_COUNT, Balance.DEFAULT_TRAINING_BOTS)
        ),
        catchEffect = CatchEffect(
            emojiIndex = prefs.getInt(KEY_EFFECT_EMOJI, 0)
        ).sanitized(),
        gameMode = enumValue(KEY_GAME_MODE, GameModeType.CLASSIC),
        feedback = FeedbackSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true)
        ),
        // Modifier-Maske: fehlend/kaputt = keine Modifier.
        modifiers = ModifierSettings.fromMask(
            prefs.getInt(KEY_MODIFIER_MASK, 0)
        ),
        controls = ControlSettings.fromStored(
            prefs.getString(KEY_CONTROL_MODE, null),
            prefs.getFloat(KEY_CONTROL_SENSITIVITY, 1.0f)
        ),
        background = BackgroundSettings.fromStored(
            prefs.getString(KEY_BACKGROUND_THEME, null),
            prefs.getBoolean(KEY_BACKGROUND_ANIMATED, true)
        )
        )
    }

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
            .putString(KEY_GAME_MODE, stored.gameMode.name)
            .putBoolean(KEY_SOUND_ENABLED, stored.feedback.soundEnabled)
            .putBoolean(KEY_VIBRATION_ENABLED, stored.feedback.vibrationEnabled)
            .putInt(KEY_MODIFIER_MASK, stored.modifiers.toMask())
            .putString(KEY_CONTROL_MODE, stored.controls.mode.name)
            .putFloat(
                KEY_CONTROL_SENSITIVITY,
                stored.controls.sanitized().sensitivity
            )
            .putString(KEY_BACKGROUND_THEME, stored.background.theme.name)
            .putBoolean(
                KEY_BACKGROUND_ANIMATED, stored.background.animated
            )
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
        const val KEY_JOYSTICK_RIGHT_MIGRATION = "joystick_right_default_v1"
        const val KEY_ROUND_SECONDS = "round_seconds"
        const val KEY_BOT_SKILL = "bot_skill"
        const val KEY_BOT_COUNT = "bot_count"
        const val KEY_EFFECT_EMOJI = "catch_effect_emoji"
        const val KEY_GAME_MODE = "game_mode"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        const val KEY_MODIFIER_MASK = "modifier_mask"
        const val KEY_CONTROL_MODE = "control_mode"
        const val KEY_CONTROL_SENSITIVITY = "control_sensitivity"
        const val KEY_BACKGROUND_THEME = "background_theme"
        const val KEY_BACKGROUND_ANIMATED = "background_animated"
    }
}
