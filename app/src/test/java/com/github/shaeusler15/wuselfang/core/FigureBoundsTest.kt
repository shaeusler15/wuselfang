package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Die Figur-Vorschau muss jede Kombination komplett zeigen – Simons
 * Rückmeldung vom 2026-12-21: Bei Fühlern war oben zu wenig Abstand.
 */
class FigureBoundsTest {

    private fun figure(
        shape: BodyShape = BodyShape.ROUND,
        ears: Ears = Ears.NONE,
        accessories: Set<Accessory> = emptySet()
    ) = FigureConfig(
        bodyShape = shape,
        ears = ears,
        accessories = accessories
    )

    @Test
    fun `Fühler reichen bis -1,58 nach oben`() {
        val bounds = figureBounds(figure(ears = Ears.ANTENNA))
        assertTrue("top=${bounds.top}", bounds.top <= -1.58f)
    }

    @Test
    fun `Partyhut reicht bis -1,89 nach oben`() {
        val bounds = figureBounds(
            figure(accessories = setOf(Accessory.PARTY_HAT))
        )
        assertTrue("top=${bounds.top}", bounds.top <= -1.89f)
    }

    @Test
    fun `Alle Accessoires mit Fühlern decken die Extremwerte ab`() {
        val all = Accessory.entries.filter { it != Accessory.NONE }.toSet()
        val bounds = figureBounds(figure(ears = Ears.ANTENNA, accessories = all))
        // Partyhut oben, Blume mit Hut links, Schleife mit Hut rechts.
        assertTrue("top=${bounds.top}", bounds.top <= -1.89f)
        assertTrue("left=${bounds.left}", bounds.left <= -1.15f)
        assertTrue("right=${bounds.right}", bounds.right >= 1.14f)
        assertTrue("bottom=${bounds.bottom}", bounds.bottom >= 1f)
    }

    @Test
    fun `Schal des Fängers reicht bis 1,32 nach unten`() {
        val bounds = figureBounds(figure(), Role.CATCHER)
        assertTrue("bottom=${bounds.bottom}", bounds.bottom >= 1.32f)
        assertTrue("left=${bounds.left}", bounds.left <= -1.09f)
        assertTrue("right=${bounds.right}", bounds.right >= 1.09f)
    }

    @Test
    fun `Schlichte Figur hat Körper-Bounds`() {
        val bounds = figureBounds(figure())
        assertEquals(-1f, bounds.left, 0.001f)
        assertEquals(-1f, bounds.top, 0.001f)
        assertEquals(1f, bounds.right, 0.001f)
        // Füßchen (v0.15.0) reichen bis 1,12.
        assertEquals(1.12f, bounds.bottom, 0.001f)
    }

    @Test
    fun `Einpassung hält jede Kombination in der Canvas`() {
        val accessories = Accessory.entries.filter { it != Accessory.NONE }
        // Alle Teilmengen der Accessoires (32) × Körperform × Ohren × Rolle.
        val subsets = (0 until (1 shl accessories.size)).map { mask ->
            accessories.filterIndexed { index, _ -> mask and (1 shl index) != 0 }
                .toSet()
        }
        // Editor (132), Podium (150), Lobby/Rangliste (46), plus quer/hoch.
        val canvases = listOf(
            132f to 132f,
            150f to 150f,
            46f to 46f,
            200f to 100f,
            100f to 200f
        )
        val padding = 0.04f
        for (shape in BodyShape.entries) {
            for (ears in Ears.entries) {
                for (subset in subsets) {
                    for (role in listOf(Role.RUNNER, Role.CATCHER)) {
                        val bounds = figureBounds(figure(shape, ears, subset), role)
                        for ((width, height) in canvases) {
                            val fit = fitFigure(bounds, width, height, padding)
                            val left = fit.centerX + bounds.left * fit.radius
                            val right = fit.centerX + bounds.right * fit.radius
                            val top = fit.centerY + bounds.top * fit.radius
                            val bottom = fit.centerY + bounds.bottom * fit.radius
                            val where = "$shape/$ears/$subset/$role ${width}x$height"
                            assertTrue("$where left=$left", left >= width * padding - 0.01f)
                            assertTrue(
                                "$where right=$right",
                                right <= width * (1f - padding) + 0.01f
                            )
                            assertTrue("$where top=$top", top >= height * padding - 0.01f)
                            assertTrue(
                                "$where bottom=$bottom",
                                bottom <= height * (1f - padding) + 0.01f
                            )
                            assertTrue("$where radius=${fit.radius}", fit.radius > 0f)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `Einpassung zentriert die Figur`() {
        val all = Accessory.entries.filter { it != Accessory.NONE }.toSet()
        val bounds = figureBounds(figure(ears = Ears.ANTENNA, accessories = all))
        val fit = fitFigure(bounds, 132f, 132f)
        val left = fit.centerX + bounds.left * fit.radius
        val right = fit.centerX + bounds.right * fit.radius
        val top = fit.centerY + bounds.top * fit.radius
        val bottom = fit.centerY + bounds.bottom * fit.radius
        // Links/rechts gleich viel Luft, oben/unten gleich viel Luft.
        assertEquals(left, 132f - right, 0.01f)
        assertEquals(top, 132f - bottom, 0.01f)
    }
}
