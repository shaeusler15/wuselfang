package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

/**
 * 3D-Steuerung (v0.15.0): ruhige Kamera mit Totzone und
 * Dreh-Begrenzung, feste Kamera, freie Kamera und
 * Zwei-Daumen; Eingabe immer bildschirmrelativ.
 */
class ThreeDControlTest {

    @Test
    fun `Standard ist Ruhig und unbekannt faellt darauf zurueck`() {
        assertEquals(
            ThreeDControlMode.CALM, ThreeDControlMode.DEFAULT
        )
        assertEquals(
            ThreeDControlMode.CALM,
            ThreeDControlMode.fromStored(null)
        )
        assertEquals(
            ThreeDControlMode.CALM,
            ThreeDControlMode.fromStored("kaputt")
        )
        assertEquals(
            ThreeDControlMode.TWO_THUMBS,
            ThreeDControlMode.fromStored("TWO_THUMBS")
        )
    }

    @Test
    fun `Ruhig hat Totzone gegen Zittern`() {
        val current = 0.0
        val small = ThreeDControlLogic.CALM_DEAD_ZONE_RAD * 0.9
        assertEquals(
            current,
            ThreeDControlLogic.calmHeading(current, small, 0.016),
            1e-9
        )
    }

    @Test
    fun `Ruhig dreht nie schneller als erlaubt`() {
        // 180-Grad-Wende: ein Frame darf nur winzig drehen.
        val next = ThreeDControlLogic.calmHeading(
            0.0, PI, 0.016
        )
        assertTrue(
            abs(next) <=
                ThreeDControlLogic.CALM_MAX_TURN_RAD_PER_SECOND *
                0.016 + 1e-9
        )
        // Auch bei großem dt (Frame-Hänger) begrenzt.
        val nextBig = ThreeDControlLogic.calmHeading(
            0.0, PI, 5.0
        )
        assertTrue(
            abs(nextBig) <=
                ThreeDControlLogic.CALM_MAX_TURN_RAD_PER_SECOND *
                0.1 + 1e-9
        )
    }

    @Test
    fun `Ruhig kommt irgendwann an und bleibt stehen`() {
        var heading = -PI / 2
        repeat(600) {
            heading = ThreeDControlLogic.calmHeading(
                heading, 0.0, 1.0 / 60.0
            )
        }
        // Innerhalb der Totzone angekommen, kein Überschwingen.
        assertTrue(
            abs(ThreeDControlLogic.angleDiff(heading, 0.0)) <=
                ThreeDControlLogic.CALM_DEAD_ZONE_RAD + 0.01
        )
        assertTrue(heading <= 0.0)
    }

    @Test
    fun `Ruhig steht still wenn Figur steht`() {
        val heading = 1.23
        assertEquals(
            heading,
            ThreeDControlLogic.headingFor(
                ThreeDControlMode.CALM, heading,
                Vec2.ZERO, 0.016
            ),
            1e-9
        )
    }

    @Test
    fun `Fest bleibt immer Norden`() {
        assertEquals(
            ThreeDControlLogic.FIXED_HEADING_RAD,
            ThreeDControlLogic.headingFor(
                ThreeDControlMode.FIXED, 2.0,
                Vec2(10.0, 0.0), 0.016
            ),
            1e-9
        )
    }

    @Test
    fun `Frei und Zwei Daumen behalten Fingerwinkel`() {
        for (mode in listOf(
            ThreeDControlMode.FREE,
            ThreeDControlMode.TWO_THUMBS
        )) {
            assertEquals(
                0.7,
                ThreeDControlLogic.headingFor(
                    mode, 0.7, Vec2(10.0, 10.0), 0.016
                ),
                1e-9
            )
        }
    }

    @Test
    fun `Eingabe bei fester Kamera ist Identitaet wie 2D`() {
        val input = Vec2(0.3, -0.8)
        val world = ThreeDControlLogic.screenInputToWorld(
            input, ThreeDControlLogic.FIXED_HEADING_RAD
        )
        assertEquals(input.x, world.x, 1e-9)
        assertEquals(input.y, world.y, 1e-9)
    }

    @Test
    fun `Joystick hoch laeuft immer von Kamera weg`() {
        // Blick nach Osten (0): hoch = Osten, rechts = Süden.
        val up = ThreeDControlLogic.screenInputToWorld(
            Vec2(0.0, -1.0), 0.0
        )
        assertEquals(1.0, up.x, 1e-9)
        assertEquals(0.0, up.y, 1e-9)
        val right = ThreeDControlLogic.screenInputToWorld(
            Vec2(1.0, 0.0), 0.0
        )
        assertEquals(0.0, right.x, 1e-9)
        assertEquals(1.0, right.y, 1e-9)
        // Blick nach Süden (PI/2): hoch = Süden.
        val upSouth = ThreeDControlLogic.screenInputToWorld(
            Vec2(0.0, -1.0), PI / 2
        )
        assertEquals(0.0, upSouth.x, 1e-9)
        assertEquals(1.0, upSouth.y, 1e-9)
    }

    @Test
    fun `Eingabe behaelt Staerke in jeder Blickrichtung`() {
        val input = Vec2(0.6, -0.8)
        for (heading in listOf(-2.0, -0.5, 0.0, 1.3, 3.0)) {
            val world = ThreeDControlLogic.screenInputToWorld(
                input, heading
            )
            assertEquals(input.length, world.length, 1e-9)
        }
    }

    @Test
    fun `Wisch rechts dreht Blick rechts`() {
        val start = ThreeDControlLogic.FIXED_HEADING_RAD
        val after = ThreeDControlLogic.yawAfterDrag(start, 100.0)
        assertTrue(after > start)
        // 100 px sind ein spürbarer, aber ruhiger Schwenk.
        assertTrue(after - start in 0.3..0.7)
        assertTrue(
            ThreeDControlLogic.yawAfterDrag(start, -100.0) < start
        )
    }

    @Test
    fun `Zwei Daumen trennt Bildschirmhaelften`() {
        assertTrue(ThreeDControlLogic.isMoveSide(10.0, 400.0))
        assertTrue(ThreeDControlLogic.isMoveSide(199.0, 400.0))
        assertFalse(ThreeDControlLogic.isMoveSide(200.0, 400.0))
        assertFalse(ThreeDControlLogic.isMoveSide(390.0, 400.0))
    }

    @Test
    fun `Schnellwechsel geht reihum durch alle Modi`() {
        var mode = ThreeDControlMode.CALM
        val seen = mutableSetOf(mode)
        repeat(3) {
            mode = mode.toggled()
            seen += mode
        }
        assertEquals(4, seen.size)
        assertEquals(
            ThreeDControlMode.CALM, mode.toggled()
        )
    }
}
