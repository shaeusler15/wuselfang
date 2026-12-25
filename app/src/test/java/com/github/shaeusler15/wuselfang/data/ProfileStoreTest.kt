package com.github.shaeusler15.wuselfang.data

import com.github.shaeusler15.wuselfang.core.GameModifier
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Joystick-Standard rechts + einmalige Migration (v0.5.0). */
class ProfileStoreTest {

    @Test
    fun `Standard ist Joystick rechts`() {
        assertEquals(JoystickSide.RIGHT, StoredProfile().joystickSide)
        // Erstinstallation / fehlender Wert nach Migration.
        assertEquals(JoystickSide.RIGHT, resolveJoystickSide(null, true))
        assertEquals(JoystickSide.RIGHT, resolveJoystickSide("kaputt", true))
    }

    @Test
    fun `Einmalige Migration setzt auf rechts`() {
        // Alter gespeicherter Standard links wird einmalig ersetzt.
        assertEquals(JoystickSide.RIGHT, resolveJoystickSide("LEFT", false))
        assertEquals(JoystickSide.RIGHT, resolveJoystickSide(null, false))
        assertEquals(JoystickSide.RIGHT, resolveJoystickSide("RIGHT", false))
    }

    @Test
    fun `Modifier Standard alles aus und Maske persistierbar`() {
        assertEquals(ModifierSettings.NONE, StoredProfile().modifiers)
        val stored = StoredProfile(
            modifiers = ModifierSettings.NONE
                .toggled(GameModifier.SAFE_ISLAND)
                .toggled(GameModifier.POWER_UPS)
        )
        // ProfileStore speichert genau diese Maske (modifier_mask).
        val restored = ModifierSettings.fromMask(
            stored.modifiers.toMask()
        )
        assertEquals(stored.modifiers, restored)
        assertTrue(restored.safeIsland)
        assertTrue(restored.powerUps)
        assertFalse(restored.shrinkingField)
        assertFalse(restored.obstacles)
    }

    @Test
    fun `Online-Wusel Standard an und abschaltbar`() {
        // v0.16.0: Standard an, eigene Auswahl wird über
        // online_wusel_enabled persistiert (ProfileStore).
        assertTrue(StoredProfile().onlineWuselEnabled)
        assertFalse(
            StoredProfile(onlineWuselEnabled = false)
                .onlineWuselEnabled
        )
    }

    @Test
    fun `Nach Migration gilt eigene Auswahl`() {
        assertEquals(JoystickSide.LEFT, resolveJoystickSide("LEFT", true))
        assertEquals(JoystickSide.RIGHT, resolveJoystickSide("RIGHT", true))
    }
}
