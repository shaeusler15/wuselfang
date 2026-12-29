package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Host-chosen starting special role (v0.22.0). */
class StartRoleTest {

    private fun players(count: Int): List<PlayerState> =
        (0 until count).map {
            PlayerState(it, "Player$it", FigureConfig(), isBot = it > 0)
        }

    private fun game(
        mode: GameMode,
        chosenId: Int?,
        count: Int = 6
    ): Game = Game(
        players(count), mode, 90.0, Random(7),
        startRoleChoice = StartRoleChoice(chosenId)
    )

    @Test
    fun `chosen player starts as catcher in classic infection and freeze`() {
        listOf(ClassicMode(), InfectionMode(), FreezeMode())
            .forEach { mode ->
                val game = game(mode, chosenId = 3)
                val catchers = game.players
                    .filter { it.role == Role.CATCHER }
                assertEquals(1, catchers.size)
                assertEquals(3, catchers.single().id)
            }
    }

    @Test
    fun `chosen player starts with crown and bomb`() {
        val crown = game(CrownMode(), chosenId = 4)
        assertEquals(
            4,
            crown.players.single { it.role == Role.CROWN }.id
        )
        val bomb = game(BombMode(Random(7)), chosenId = 2)
        assertEquals(
            2,
            bomb.players.single { it.role == Role.BOMB }.id
        )
    }

    @Test
    fun `chosen bot id works`() {
        val roster = players(3) + PlayerState(
            1001, "Bot", FigureConfig(), isBot = true
        )
        val game = Game(
            roster, FreezeMode(), 90.0, Random(7),
            startRoleChoice = StartRoleChoice(1001)
        )
        assertEquals(
            1001,
            game.players.single { it.role == Role.CATCHER }.id
        )
    }

    @Test
    fun `extra catchers at large counts are random others`() {
        // 7 players = 2 catchers; chosen one is included.
        val game = game(ClassicMode(), chosenId = 5, count = 7)
        val catchers = game.players
            .filter { it.role == Role.CATCHER }
        assertEquals(2, catchers.size)
        assertTrue(catchers.any { it.id == 5 })
    }

    @Test
    fun `stale choice falls back to a random valid role`() {
        val game = game(FreezeMode(), chosenId = 999)
        assertEquals(
            1,
            game.players.count { it.role == Role.CATCHER }
        )
    }

    @Test
    fun `random choice still assigns exactly one special role`() {
        GameModeType.playableModes.forEach { type ->
            val game = game(type.create(Random(7)), chosenId = null)
            val special = game.players.count {
                it.role == Role.CATCHER ||
                    it.role == Role.CROWN ||
                    it.role == Role.BOMB
            }
            assertEquals(type.name, 1, special)
        }
    }

    @Test
    fun `every mode has a picker question`() {
        GameModeType.entries.forEach { type ->
            assertTrue(type.startRoleQuestion.isNotBlank())
        }
    }
}
