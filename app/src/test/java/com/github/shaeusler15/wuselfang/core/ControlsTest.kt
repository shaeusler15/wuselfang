package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Floating Joystick + Wisch-Dash (v0.7.1): Totzone, Kurve,
 * Empfindlichkeit, Wisch-Erkennung, Einstellung/Persistenz-Logik.
 */
class ControlsTest {

    @Test
    fun `Totzone schluckt kleines Zittern`() {
        val v = ControlLogic.joystickVector(5.0, 3.0, 100.0)
        assertEquals(Vec2.ZERO, v)
    }

    @Test
    fun `Vollausschlag gibt Staerke 1 in Daumenrichtung`() {
        val v = ControlLogic.joystickVector(100.0, 0.0, 100.0)
        assertEquals(1.0, v.x, 0.001)
        assertEquals(0.0, v.y, 0.001)
        val diagonal = ControlLogic.joystickVector(200.0, 200.0, 100.0)
        assertEquals(1.0, diagonal.length, 0.001)
        assertEquals(diagonal.x, diagonal.y, 0.001)
    }

    @Test
    fun `Kurve ist fein bei wenig Ausschlag`() {
        // Halber Weg = deutlich weniger als halbe Geschwindigkeit.
        val half = ControlLogic.joystickVector(50.0, 0.0, 100.0)
        assertTrue(half.length < 0.4)
        assertTrue(half.length > 0.1)
        // Mehr Ausschlag = monoton mehr Stärke.
        val quarter = ControlLogic.joystickVector(25.0, 0.0, 100.0)
        val threeQuarter =
            ControlLogic.joystickVector(75.0, 0.0, 100.0)
        assertTrue(quarter.length < half.length)
        assertTrue(half.length < threeQuarter.length)
    }

    @Test
    fun `Empfindlichkeit veraendert den Weg bis Vollgas`() {
        val calm = ControlLogic.joystickVector(
            60.0, 0.0, 100.0, sensitivity = 0.6f
        )
        val normal = ControlLogic.joystickVector(60.0, 0.0, 100.0)
        val fast = ControlLogic.joystickVector(
            60.0, 0.0, 100.0, sensitivity = 1.6f
        )
        assertTrue(calm.length < normal.length)
        assertTrue(normal.length < fast.length)
        assertTrue(fast.length > 0.9)
    }

    @Test
    fun `Visual edge is full speed at every sensitivity`() {
        // Regression v0.21.0: low sensitivity used to cap the
        // speed at the visual joystick edge (~44% at 0.6).
        for (sens in listOf(0.6f, 0.8f, 1.0f, 1.3f, 1.6f)) {
            val edge = ControlLogic.joystickVector(
                100.0, 0.0, 100.0, sensitivity = sens
            )
            assertEquals(
                "sensitivity $sens", 1.0, edge.length, 0.001
            )
            val diagonal = ControlLogic.joystickVector(
                71.0, 71.0, 100.0, sensitivity = sens
            )
            assertTrue(diagonal.length > 0.99)
        }
        // High sensitivity still reaches full speed early,
        // low sensitivity stays finer in the middle.
        val early = ControlLogic.joystickVector(
            63.0, 0.0, 100.0, sensitivity = 1.6f
        )
        assertEquals(1.0, early.length, 0.001)
        val calmMiddle = ControlLogic.joystickVector(
            50.0, 0.0, 100.0, sensitivity = 0.6f
        )
        assertTrue(calmMiddle.length < 0.35)
    }

    @Test
    fun `Schneller Wisch wird erkannt mit Richtung`() {
        // 200 px in 100 ms nach rechts unten (Diagonal).
        val samples = listOf(
            TouchSample(0, 0f, 0f),
            TouchSample(50, 70f, 70f),
            TouchSample(100, 140f, 140f)
        )
        val swipe = ControlLogic.detectSwipe(samples, 64f, 750f)
        assertNotNull(swipe)
        assertEquals(1.0, swipe!!.length, 0.001)
        assertTrue(swipe.x > 0.6 && swipe.y > 0.6)
    }

    @Test
    fun `Langsames Steuern loest keinen Dash aus`() {
        // Gleiche Strecke, aber über 600 ms gezogen.
        val samples = (0..6).map { i ->
            TouchSample(i * 100L, i * 30f, 0f)
        }
        assertNull(ControlLogic.detectSwipe(samples, 64f, 750f))
    }

    @Test
    fun `Kurzer schneller Zuck ohne Strecke loest nicht aus`() {
        val samples = listOf(
            TouchSample(0, 0f, 0f),
            TouchSample(30, 20f, 0f)
        )
        assertNull(ControlLogic.detectSwipe(samples, 64f, 750f))
    }

    @Test
    fun `Richtungswechsel beim Steuern ist kein Wisch`() {
        // Hin und zurück: Netto-Strecke im Fenster klein.
        val samples = listOf(
            TouchSample(0, 0f, 0f),
            TouchSample(60, 90f, 0f),
            TouchSample(120, 10f, 0f)
        )
        assertNull(ControlLogic.detectSwipe(samples, 64f, 750f))
    }

    @Test
    fun `Standard ist Floating und kaputte Werte fallen zurueck`() {
        assertEquals(
            ControlMode.FLOATING, ControlSettings().mode
        )
        val stored = ControlSettings.fromStored("KAPUTT", 99f)
        assertEquals(ControlMode.FLOATING, stored.mode)
        assertEquals(
            ControlSettings.MAX_SENSITIVITY, stored.sensitivity
        )
        val fixed = ControlSettings.fromStored("FIXED", 0.1f)
        assertEquals(ControlMode.FIXED, fixed.mode)
        assertEquals(
            ControlSettings.MIN_SENSITIVITY, fixed.sensitivity
        )
    }

    @Test
    fun `Joystick schlaegt Feld-Touch solange ausgelenkt`() {
        val joy = Vec2(0.5, 0.0)
        val touch = Vec2(0.0, 1.0)
        assertEquals(joy, preferredInput(joy, touch))
        assertEquals(
            touch, preferredInput(Vec2(0.01, 0.0), touch)
        )
        assertEquals(
            Vec2.ZERO, preferredInput(Vec2.ZERO, Vec2.ZERO)
        )
    }

    @Test
    fun `Joystick-Hinweis nur im Floating-Modus vor erster Beruehrung`() {
        assertTrue(
            JoystickHintLogic.shouldShow(ControlMode.FLOATING, false)
        )
        assertFalse(
            JoystickHintLogic.shouldShow(ControlMode.FLOATING, true)
        )
        assertFalse(
            JoystickHintLogic.shouldShow(ControlMode.FIXED, false)
        )
        assertFalse(
            JoystickHintLogic.shouldShow(ControlMode.FIXED, true)
        )
    }

    @Test
    fun `Effekt-Antippen loest Vorschau immer neu aus`() {
        // Auch erneutes Antippen desselben Effekts spielt erneut.
        var trigger = 0
        trigger = EffectPreviewLogic.triggerOnSelect(trigger)
        assertEquals(1, trigger)
        trigger = EffectPreviewLogic.triggerOnSelect(trigger)
        assertEquals(2, trigger)
    }
}
