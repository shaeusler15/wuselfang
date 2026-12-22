package com.github.shaeusler15.wuselfang.data

import org.junit.Assert.assertEquals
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
    fun `Nach Migration gilt eigene Auswahl`() {
        assertEquals(JoystickSide.LEFT, resolveJoystickSide("LEFT", true))
        assertEquals(JoystickSide.RIGHT, resolveJoystickSide("RIGHT", true))
    }
}
