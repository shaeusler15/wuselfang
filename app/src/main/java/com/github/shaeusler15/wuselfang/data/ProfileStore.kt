package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.ArenaForm
import com.github.shaeusler15.wuselfang.core.BackgroundSettings
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.Personality
import com.github.shaeusler15.wuselfang.core.ThreeDControlMode
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.Cheat
import com.github.shaeusler15.wuselfang.core.toCheatMask
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.ControlSettings
import com.github.shaeusler15.wuselfang.core.FeedbackSettings
import com.github.shaeusler15.wuselfang.core.SoundPack
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.RandomWusel
import com.github.shaeusler15.wuselfang.core.NameHygiene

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
     * Zufalls-Wusel, damit 🎲 ihn nicht ändert; er bleibt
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
     * Room variants, children's room default, animation on.
     */
    val background: BackgroundSettings = BackgroundSettings(),
    /**
     * Kamera pro Spieler (v0.9.0): Totale (Standard) oder
     * Nah dran mit mitfahrender Kamera. Nur lokale Ansicht.
     */
    val cameraMode: CameraMode = CameraMode.DEFAULT,
    /** 3D-Steuerung (v0.15.0): Ruhig Standard. */
    val threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    /**
     * Online-Wusel auf Home (v0.16.0): Andere Wusel im
     * gleichen WLAN sehen und selbst sichtbar sein.
     * Standard an, abschaltbar in den Einstellungen;
     * nur lokales WLAN, keine Daten nach außen.
     */
    val onlineWuselEnabled: Boolean = true,
    /** Host: Cheats erlaubt? Standard an (v0.18.5). */
    val cheatsEnabled: Boolean = true,
    /**
     * Live-Rang im Spiel zeigen (QA-Quick-Win v0.20.0)?
     * Standard an wie bisher, ausblendbar für Kinder,
     * die der ständige Platz frustriert. Nur Anzeige,
     * Punkteformel unverändert.
     */
    val showLiveRank: Boolean = true,
    /**
     * Weniger Bewegung (QA-Quick-Win v0.20.0): Partikel,
     * Konfetti, Blinken und Hintergrund-Animation ruhen.
     * Standard aus; System-Animationsskala gilt weiter.
     */
    val reducedMotion: Boolean = false,
    /** Host arena form choice (v0.21.0), persisted. */
    val arenaForm: ArenaForm = ArenaForm.DEFAULT
) {
    val activeCheats: Set<Cheat> get() = profile.cheats
    /** Profil mit dem gespeicherten Fang-Effekt (für Spiel/Netz). */
    val effectiveProfile: PlayerProfile
        get() = profile.copy(catchEffect = catchEffect)
}

/**
 * Speichert Einstellungen lokal (kein Konto, keine Cloud).
 *
 * Name und Figur bleiben erhalten (v0.8.0, „Figur wird
 * lebendig“): Die eigene Figur begrüßt das Kind bei jedem
 * Start wieder; 🎲 Zufall bleibt die bewusste Aktion zum
 * Neu-Würfeln. Nur beim allerersten Start wird einmal ein
 * Zufalls-Wusel gewürfelt. Joystick-Seite, Rundendauer,
 * Bot-Stärke, Bot-Anzahl, Fang-Effekt, Spielmodus,
 * Sound/Vibration/Musik, Modifier und Hintergrund bleiben
 * ebenfalls erhalten.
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
        // Einmalige Migration (v0.12.2): Hintergrundmusik
        // standardmäßig aus. Danach zählt die eigene
        // Einstellung im Menü wieder ganz normal.
        val musicMigrationDone =
            prefs.getBoolean(KEY_MUSIC_OFF_MIGRATION, false)
        val musicEnabled = if (musicMigrationDone) {
            prefs.getBoolean(KEY_MUSIC_ENABLED, false)
        } else {
            prefs.edit()
                .putBoolean(KEY_MUSIC_ENABLED, false)
                .putBoolean(KEY_MUSIC_OFF_MIGRATION, true)
                .apply()
            false
        }
        return StoredProfile(
        profile = loadProfile(),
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
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            musicEnabled = musicEnabled,
            soundPack = SoundPack.fromStored(
                prefs.getString(KEY_SOUND_PACK, null)
            )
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
            prefs.getBoolean(KEY_BACKGROUND_ANIMATED, true),
            prefs.getBoolean(
                KEY_BACKGROUND_AUTO_EVENT, true
            )
        ),
        cameraMode = CameraMode.fromStored(
            prefs.getString(KEY_CAMERA_MODE, null)
        ),
        threeDControlMode = ThreeDControlMode.fromStored(
            prefs.getString(KEY_3D_CONTROL_MODE, null)
        ),
        onlineWuselEnabled = prefs.getBoolean(
            KEY_ONLINE_WUSEL_ENABLED, true
        ),
        cheatsEnabled = prefs.getBoolean(KEY_CHEATS_ENABLED, true),
        showLiveRank = prefs.getBoolean(KEY_SHOW_LIVE_RANK, true),
        reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
        arenaForm = ArenaForm.fromStored(
            prefs.getString(KEY_ARENA_FORM, null)
        )
        )
    }

    fun save(stored: StoredProfile) {
        prefs.edit()
            // Eigene Figur bleibt erhalten (v0.8.0).
            .putString(KEY_NAME, NameHygiene.clean(stored.profile.name))
            .putLong(KEY_COLOR, stored.profile.figure.bodyColorArgb)
            .putString(KEY_SHAPE, stored.profile.figure.bodyShape.name)
            .putString(KEY_EARS, stored.profile.figure.ears.name)
            .putString(KEY_EYES, stored.profile.figure.eyes.name)
            .putString(KEY_MOUTH, stored.profile.figure.mouth.name)
            .putString(
                KEY_ACCESSORY,
                stored.profile.figure.accessories
                    .joinToString(",") { it.name }
            )
            // Persönlichkeit (nur Verhalten): neuer Key;
            // alter Charakter-Key bekommt den gemappten
            // Alt-Namen, damit ein Downgrade sie findet.
            .putString(
                KEY_PERSONALITY,
                stored.profile.personality.name
            )
            .putString(
                KEY_CHARACTER,
                stored.profile.personality.legacyName
            )
            .putString(KEY_JOYSTICK_SIDE, stored.joystickSide.name)
            .putInt(KEY_ROUND_SECONDS, stored.roundSeconds)
            .putString(KEY_BOT_SKILL, stored.botSkill.name)
            .putInt(KEY_BOT_COUNT, Balance.clampTrainingBots(stored.botCount))
            .putInt(KEY_EFFECT_EMOJI, stored.catchEffect.sanitized().emojiIndex)
            .putString(KEY_GAME_MODE, stored.gameMode.name)
            .putBoolean(KEY_SOUND_ENABLED, stored.feedback.soundEnabled)
            .putBoolean(KEY_VIBRATION_ENABLED, stored.feedback.vibrationEnabled)
            .putBoolean(KEY_MUSIC_ENABLED, stored.feedback.musicEnabled)
            .putString(KEY_SOUND_PACK, stored.feedback.soundPack.name)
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
            .putBoolean(
                KEY_BACKGROUND_AUTO_EVENT,
                stored.background.autoEventRooms
            )
            .putString(KEY_CAMERA_MODE, stored.cameraMode.name)
            .putString(
                KEY_3D_CONTROL_MODE,
                stored.threeDControlMode.name
            )
            .putBoolean(
                KEY_ONLINE_WUSEL_ENABLED,
                stored.onlineWuselEnabled
            )
            .putInt(KEY_CHEATS_MASK, stored.profile.cheats.toCheatMask())
            .putBoolean(KEY_CHEATS_ENABLED, stored.cheatsEnabled)
            .putBoolean(KEY_SHOW_LIVE_RANK, stored.showLiveRank)
            .putBoolean(KEY_REDUCED_MOTION, stored.reducedMotion)
            .putString(KEY_ARENA_FORM, stored.arenaForm.name)
            .apply()
    }

    /**
     * Gespeicherte eigene Figur laden; nur beim allerersten
     * Start (kein Name gespeichert) einmal zufällig würfeln
     * und gleich speichern, damit sie ab dann bleibt.
     */
    private fun loadProfile(): PlayerProfile {
        val name = prefs.getString(KEY_NAME, null)
        if (name.isNullOrBlank()) {
            val random = RandomWusel.create()
            prefs.edit()
                .putString(KEY_NAME, random.name)
                .putLong(KEY_COLOR, random.figure.bodyColorArgb)
                .putString(KEY_SHAPE, random.figure.bodyShape.name)
                .putString(KEY_EARS, random.figure.ears.name)
                .putString(KEY_EYES, random.figure.eyes.name)
                .putString(KEY_MOUTH, random.figure.mouth.name)
                .putString(
                    KEY_ACCESSORY,
                    random.figure.accessories
                        .joinToString(",") { it.name }
                )
                .putString(
                    KEY_PERSONALITY, random.personality.name
                )
                .putString(
                    KEY_CHARACTER, random.personality.legacyName
                )
                .apply()
            return random
        }
        val accessories = (prefs.getString(KEY_ACCESSORY, "") ?: "")
            .split(",")
            .mapNotNull { entry ->
                Accessory.entries.firstOrNull {
                    it.name == entry && it != Accessory.NONE
                }
            }.toSet()
        return PlayerProfile(
            name = NameHygiene.clean(name),
            figure = FigureConfig(
                bodyColorArgb = prefs.getLong(
                    KEY_COLOR, FigureConfig().bodyColorArgb
                ),
                bodyShape = enumValue(KEY_SHAPE, BodyShape.ROUND),
                ears = enumValue(KEY_EARS, Ears.POINTY),
                eyes = enumValue(KEY_EYES, Eyes.DOTS),
                mouth = enumValue(KEY_MOUTH, Mouth.SMILE),
                accessories = accessories
            ),
            // Migration: neuer Key gewinnt; steht nur der
            // alte Charakter-Key (Tier-Name bis v0.15.0),
            // wird er auf die Persönlichkeit gemappt.
            personality = Personality.fromStored(
                prefs.getString(KEY_PERSONALITY, null)
                    ?: prefs.getString(KEY_CHARACTER, null)
            ),
            cheats = Cheat.fromMask(prefs.getInt(KEY_CHEATS_MASK, 0))
        )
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
        const val KEY_PERSONALITY = "personality"
        /** Alt-Key (Tier-Charakter bis v0.15.0), nur Migration/Downgrade. */
        const val KEY_CHARACTER = "character"
        const val KEY_JOYSTICK_SIDE = "joystick_side"
        const val KEY_JOYSTICK_RIGHT_MIGRATION = "joystick_right_default_v1"
        const val KEY_ROUND_SECONDS = "round_seconds"
        const val KEY_BOT_SKILL = "bot_skill"
        const val KEY_BOT_COUNT = "bot_count"
        const val KEY_EFFECT_EMOJI = "catch_effect_emoji"
        const val KEY_GAME_MODE = "game_mode"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val KEY_SOUND_PACK = "sound_pack"
        const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        const val KEY_MUSIC_ENABLED = "music_enabled"
    const val KEY_MUSIC_OFF_MIGRATION = "music_off_migration_v0122"
        const val KEY_MODIFIER_MASK = "modifier_mask"
        const val KEY_CONTROL_MODE = "control_mode"
        const val KEY_CONTROL_SENSITIVITY = "control_sensitivity"
        const val KEY_BACKGROUND_THEME = "background_theme"
        const val KEY_BACKGROUND_ANIMATED = "background_animated"
        const val KEY_BACKGROUND_AUTO_EVENT =
            "background_auto_event_rooms"
        const val KEY_CAMERA_MODE = "camera_mode"
        const val KEY_3D_CONTROL_MODE = "three_d_control_mode"
        const val KEY_ONLINE_WUSEL_ENABLED = "online_wusel_enabled"
        const val KEY_CHEATS_MASK = "cheats_mask"
        const val KEY_CHEATS_ENABLED = "cheats_enabled"
        const val KEY_SHOW_LIVE_RANK = "show_live_rank"
        const val KEY_REDUCED_MOTION = "reduced_motion"
        const val KEY_ARENA_FORM = "arena_form"
    }
}
