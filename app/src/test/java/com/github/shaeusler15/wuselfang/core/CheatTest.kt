package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CheatTest {

    private fun player(
        id: Int,
        cheats: Set<Cheat> = emptySet()
    ) = PlayerState(
        id, "P$id", FigureConfig(), isBot = id > 0,
        cheats = cheats
    )

    private fun game(
        cheats: Set<Cheat> = emptySet(),
        enabled: Boolean = true,
        modifiers: ModifierSettings = ModifierSettings.NONE
    ): Game {
        val players = listOf(
            player(0, cheats), player(1), player(2), player(3)
        )
        return Game(
            players, ClassicMode(), 90.0, Random(3),
            modifiers = modifiers, cheatsEnabled = enabled
        )
    }

    @Test
    fun `Kommandos erkennen und toggeln`() {
        assertEquals(Cheat.SPEED, CheatLogic.parse("Flitzebogen"))
        assertEquals(Cheat.HOP, CheatLogic.parse("Hüpfburg"))
        assertEquals(
            Cheat.MAGNET, CheatLogic.parse("Futter Magnet!")
        )
        assertNull(CheatLogic.parse("turbo"))
        val (on, cheat) = CheatLogic.toggle(
            emptySet(), "riesenwusel"
        )
        assertEquals(Cheat.GIANT, cheat)
        assertEquals(setOf(Cheat.GIANT), on)
        val (off, _) = CheatLogic.toggle(on, "riesenwusel")
        assertTrue(off.isEmpty())
        // Maske roundtrip.
        assertEquals(
            on, Cheat.fromMask(on.toCheatMask())
        )
    }

    @Test
    fun `Faktoren Groesse Tempo Punkte`() {
        assertEquals(
            2.0, CheatLogic.sizeFactor(setOf(Cheat.GIANT)), 0.001
        )
        assertEquals(
            0.5, CheatLogic.sizeFactor(setOf(Cheat.MINI)), 0.001
        )
        assertEquals(
            2.0, CheatLogic.speedFactor(setOf(Cheat.SPEED)), 0.001
        )
        assertEquals(
            0.5,
            CheatLogic.speedFactor(setOf(Cheat.GOLD_SNAIL)),
            0.001
        )
        assertEquals(
            2.0,
            CheatLogic.pointsFactor(setOf(Cheat.GOLD_SNAIL)),
            0.001
        )
    }

    @Test
    fun `Speed Cheat macht schneller Goldschnecke Punkte doppelt`() {
        val fast = game(setOf(Cheat.SPEED))
        val human = fast.players[0]
        human.role = Role.RUNNER
        human.pos = Vec2(0.0, 30.0)
        repeat(30) {
            fast.step(
                1.0 / 30.0,
                mapOf(0 to PlayerInput(Vec2(1.0, 0.0)))
            )
        }
        assertTrue(human.vel.length > Balance.BASE_SPEED * 1.5)

        val gold = game(setOf(Cheat.GOLD_SNAIL))
        val before = gold.players[0].score
        gold.awardPoints(gold.players[0], 10.0)
        assertEquals(20.0, gold.players[0].score - before, 0.001)
    }

    @Test
    fun `Host aus bedeutet keine Effekte und kein Letzten Bonus`() {
        val game = game(
            setOf(Cheat.SPEED, Cheat.GOLD_SNAIL),
            enabled = false
        )
        game.players[0].score = 0.0
        game.players.drop(1).forEach { it.score = 50.0 }
        game.step(1.0 / 30.0, emptyMap())
        assertTrue(game.activeCheats(game.players[0]).isEmpty())
        assertNull(game.players[0].lastPlaceCheat)
        val before = game.players[0].score
        game.awardPoints(game.players[0], 10.0)
        assertEquals(10.0, game.players[0].score - before, 0.001)
    }

    @Test
    fun `Letzter bekommt Zufalls Vorteil Wechsel bei Aufholen`() {
        val game = game()
        // Gleichstand: keiner.
        game.step(1.0 / 30.0, emptyMap())
        assertTrue(
            game.players.all { it.lastPlaceCheat == null }
        )
        game.players[0].score = 0.0
        game.players.drop(1).forEach { it.score = 50.0 }
        game.step(1.0 / 30.0, emptyMap())
        val bonus = game.players[0].lastPlaceCheat
        assertNotNull(bonus)
        assertTrue(bonus!!.beneficial)
        assertTrue(bonus in game.activeCheats(game.players[0]))
        // Aufgeholt: Bonus wandert weg.
        game.players[0].score = 100.0
        game.players[1].score = 1.0
        game.step(1.0 / 30.0, emptyMap())
        assertNull(game.players[0].lastPlaceCheat)
        assertNotNull(game.players[1].lastPlaceCheat)
    }

    @Test
    fun `Zeitlupe halbiert Spielzeit Spur waechst`() {
        val slow = game(setOf(Cheat.SLOWMO))
        slow.step(0.04, emptyMap())
        assertEquals(0.02, slow.time, 0.001)

        val trail = TrailTracker()
        repeat(100) { trail.update(Vec2(it * 2.0, 0.0)) }
        assertTrue(trail.trail.size >= 2)
        val length = trail.trail.zipWithNext()
            .sumOf { (a, b) -> a.distanceTo(b) }
        assertTrue(length <= 45.0)
    }

    @Test
    fun `Magnet zieht Futter an`() {
        val game = game(
            setOf(Cheat.MAGNET),
            modifiers = ModifierSettings(snacks = true)
        )
        val human = game.players[0]
        human.role = Role.RUNNER
        val snack = game.snacks.firstOrNull()
        assertNotNull(snack)
        snack!!.pos = human.pos + Vec2(15.0, 0.0)
        val before = human.pos.distanceTo(snack.pos)
        repeat(10) { game.step(1.0 / 30.0, emptyMap()) }
        val after = human.pos.distanceTo(snack.pos)
        assertTrue(
            "Magnet: $before -> $after",
            after < before || human.snacksEaten > 0
        )
    }
}
