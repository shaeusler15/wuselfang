package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArenaTest {

    @Test
    fun `Rechteck Halbmasse und Ecken nutzbar`() {
        assertEquals(44.0, ArenaShape.halfWidth(55.0), 0.001)
        assertEquals(66.0, ArenaShape.halfHeight(55.0), 0.001)
        // Ecke war im Kreis unerreichbar, jetzt Spielfläche.
        assertTrue(ArenaShape.contains(Vec2(43.0, 65.0), 55.0))
        val clamped = ArenaShape.clamp(
            Vec2(999.0, -999.0), 55.0, Balance.PLAYER_RADIUS
        )
        assertEquals(40.0, clamped.x, 0.001)
        assertEquals(-62.0, clamped.y, 0.001)
    }

    @Test
    fun `Simulation klemmt ins Rechteck nicht in Kreis`() {
        val players = (0 until 4).map {
            PlayerState(it, "P$it", FigureConfig(), isBot = it > 0)
        }
        val game = Game(players, ClassicMode(), 90.0, Random(3))
        val runner = game.players.first { it.role == Role.RUNNER }
        runner.pos = Vec2(999.0, 999.0)
        game.step(1.0 / 30.0, emptyMap())
        assertTrue(
            ArenaShape.contains(
                runner.pos, game.fieldRadius, Balance.PLAYER_RADIUS
            )
        )
        // Ecke: Länge größer als alter Kreisradius erlaubt.
        assertTrue(runner.pos.length > game.fieldRadius)
    }

    @Test
    fun `Schrumpfen skaliert beide Achsen`() {
        val players = (0 until 4).map {
            PlayerState(it, "P$it", FigureConfig(), isBot = it > 0)
        }
        val game = Game(
            players, ClassicMode(), 60.0, Random(3),
            ModifierSettings(shrinkingField = true)
        )
        repeat(60 * 30) { game.step(1.0 / 30.0, emptyMap()) }
        assertEquals(
            game.baseFieldRadius * 0.55, game.fieldRadius, 0.1
        )
        game.players.forEach {
            assertTrue(
                ArenaShape.contains(
                    it.pos, game.fieldRadius, Balance.PLAYER_RADIUS
                )
            )
        }
    }

    @Test
    fun `Platzierung und Naschen im Rechteck`() {
        for (seed in 0 until 40) {
            val random = Random(seed)
            val island = ModifierPlacement.placeSafeIsland(55.0, random)
            assertTrue(
                ArenaShape.contains(
                    island.pos, 55.0,
                    island.radius + Balance.ARENA_PLACEMENT_MARGIN
                )
            )
            val obstacles = ModifierPlacement.placeObstacles(
                6, 55.0, island, random
            )
            obstacles.forEach {
                assertTrue(
                    ArenaShape.contains(
                        it.pos, 55.0,
                        it.radius + Balance.ARENA_PLACEMENT_MARGIN
                    )
                )
            }
            val snack = SnackLogic.randomSnackPosition(
                55.0, obstacles, island, emptyList(), random
            )
            if (snack != null) {
                assertTrue(
                    ArenaShape.contains(
                        snack, 55.0, Balance.PLAYER_RADIUS
                    )
                )
            }
        }
    }

    @Test
    fun `Totale passt Rechteck in Hochformat ein`() {
        val view = CameraLogic.viewFor(
            CameraMode.TOTAL, Vec2.ZERO, 55.0, 1080.0, 1800.0
        )
        val corner = view.worldToScreen(Vec2(44.0, 66.0))
        assertTrue(corner.x in 0.0..1080.0)
        assertTrue(corner.y in 0.0..1800.0)
        // Breite wird fast voll genutzt.
        assertTrue(corner.x > 1000.0)
        val fraction = CameraLogic.minimapFraction(
            Vec2(44.0, 66.0), 55.0
        )
        assertEquals(1.0, fraction.x, 0.001)
        assertEquals(1.0, fraction.y, 0.001)
    }

    @Test
    fun `Round arena is the former circle`() {
        val round = ArenaForm.ROUND
        assertEquals(55.0, ArenaShape.halfWidth(55.0, round), 0.001)
        assertEquals(55.0, ArenaShape.halfHeight(55.0, round), 0.001)
        assertFalse(
            ArenaShape.contains(Vec2(43.0, 43.0), 55.0, form = round)
        )
        assertTrue(
            ArenaShape.contains(Vec2(0.0, 54.0), 55.0, form = round)
        )
        val clamped = ArenaShape.clamp(
            Vec2(999.0, 999.0), 55.0, Balance.PLAYER_RADIUS, round
        )
        assertEquals(
            55.0 - Balance.PLAYER_RADIUS, clamped.length, 0.001
        )
        assertEquals(
            0.5,
            ArenaShape.edgeProximity(Vec2(27.5, 0.0), 55.0, round),
            0.001
        )
        assertEquals(ArenaForm.ROUND, ArenaForm.fromStored("ROUND"))
        assertEquals(
            ArenaForm.RECTANGULAR, ArenaForm.fromStored("kaputt")
        )
        assertEquals(ArenaForm.ROUND, ArenaForm.fromOrdinal(1))
        assertEquals(
            ArenaForm.RECTANGULAR, ArenaForm.fromOrdinal(99)
        )
    }

    @Test
    fun `Round simulation clamps to circle and places inside`() {
        val players = (0 until 6).map {
            PlayerState(it, "P$it", FigureConfig(), isBot = it > 0)
        }
        val game = Game(
            players, ClassicMode(), 90.0, Random(7),
            ModifierSettings(
                shrinkingField = true, safeIsland = true,
                obstacles = true, powerUps = true, snacks = true
            ),
            arenaForm = ArenaForm.ROUND
        )
        val runner = game.players.first { it.role == Role.RUNNER }
        runner.pos = Vec2(999.0, 999.0)
        repeat(30) { game.step(1.0 / 30.0, emptyMap()) }
        game.players.forEach {
            assertTrue(
                ArenaShape.contains(
                    it.pos, game.fieldRadius,
                    Balance.PLAYER_RADIUS, ArenaForm.ROUND
                )
            )
        }
        assertTrue(
            ArenaShape.contains(
                game.safeIsland!!.pos, game.baseFieldRadius,
                game.safeIsland!!.radius, ArenaForm.ROUND
            )
        )
        game.obstacles.forEach {
            assertTrue(
                ArenaShape.contains(
                    it.pos, game.baseFieldRadius, it.radius,
                    ArenaForm.ROUND
                )
            )
        }
        game.snacks.forEach {
            assertTrue(
                ArenaShape.contains(
                    it.pos, game.fieldRadius, form = ArenaForm.ROUND
                )
            )
        }
        val view = CameraLogic.viewFor(
            CameraMode.TOTAL, Vec2.ZERO, 55.0, 1080.0, 1800.0,
            ArenaForm.ROUND
        )
        val edge = view.worldToScreen(Vec2(55.0, 0.0))
        assertTrue(edge.x in 0.0..1080.0)
        val fraction = CameraLogic.minimapFraction(
            Vec2(55.0, -55.0), 55.0, ArenaForm.ROUND
        )
        assertEquals(1.0, fraction.x, 0.001)
        assertEquals(0.0, fraction.y, 0.001)
    }
}
