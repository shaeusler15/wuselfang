package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Naschen 🍓 + Kamera pro Spieler (v0.9.0): Spawn/Einsammeln,
 * Item verlieren/klauen je Modus, Bots, Balance, Sticker/Titel
 * und die reine Kamera-Logik (Transformation, Minimap, Pfeile).
 */
class SnackCameraTest {

    private fun players(count: Int, bots: Boolean = false):
        List<PlayerState> = (0 until count).map {
        PlayerState(it, "Spieler$it", FigureConfig(), isBot = bots || it > 0)
    }

    private fun snackGame(
        mode: GameMode = ClassicMode(),
        count: Int = 6,
        seed: Int = 7,
        bots: Boolean = false,
        modifiers: ModifierSettings = ModifierSettings(snacks = true)
    ): Game = Game(
        players(count, bots), mode, 90.0, Random(seed),
        modifiers = modifiers,
        // Cheats aus: Naschen-Mechanik pur (Magnet als
        // Letzten-Cheat würde fallengelassene Items einsaugen).
        cheatsEnabled = false
    )

    private fun stepSeconds(
        game: Game,
        seconds: Double,
        inputs: Map<Int, PlayerInput> = emptyMap()
    ) {
        repeat((seconds * 30).roundToInt()) {
            game.step(1.0 / 30.0, inputs)
        }
    }

    private fun teleport(player: PlayerState, pos: Vec2) {
        player.pos = pos
        player.vel = Vec2.ZERO
    }

    /** Alle außer [keep] weit weg an den Rand parken. */
    private fun parkOthers(game: Game, keep: Set<Int>) {
        game.players.filter { it.id !in keep }
            .forEachIndexed { index, player ->
                val angle = index * 2.0 * Math.PI / 6.0 + 0.4
                teleport(
                    player,
                    Vec2(
                        cos(angle) * game.fieldRadius * 0.88,
                        sin(angle) * game.fieldRadius * 0.88
                    )
                )
            }
    }

    // ---------- Spawn / Einsammeln ----------

    @Test
    fun `Ziel-Anzahl waechst mit Spielerzahl`() {
        assertEquals(12, SnackLogic.targetCount(2))
        assertEquals(20, SnackLogic.targetCount(6))
        assertEquals(32, SnackLogic.targetCount(12))
        assertTrue(SnackLogic.targetCount(30) <= 32)
    }

    @Test
    fun `Arena startet gefuellt, ohne Extra leer`() {
        val game = snackGame()
        val normal = game.snacks.filter { !it.kind.special }
        assertTrue(
            "erwartet ca. 22, war ${normal.size}",
            normal.size in 16..22
        )
        assertTrue(game.snacks.none { it.kind.special })
        assertTrue(game.snacks.all {
            ArenaShape.contains(it.pos, game.fieldRadius)
        })
        assertTrue(game.snacks.all {
            it.remainingSeconds(0.0) in 15.0..31.0
        })
        val off = snackGame(modifiers = ModifierSettings.NONE)
        stepSeconds(off, 3.0)
        assertTrue(off.snacks.isEmpty())
    }

    @Test
    fun `Spawn nicht auf Insel oder in Hindernissen`() {
        val game = snackGame(
            modifiers = ModifierSettings(
                snacks = true, safeIsland = true, obstacles = true
            )
        )
        stepSeconds(game, 20.0)
        val island = game.safeIsland
        assertNotNull(island)
        assertTrue(game.snacks.none { island!!.contains(it.pos) })
        assertTrue(game.snacks.none { snack ->
            game.obstacles.any {
                snack.pos.distanceTo(it.pos) < it.radius
            }
        })
    }

    @Test
    fun `Darueberlaufen gibt Punkte und Ereignis`() {
        val game = snackGame()
        val eater = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(eater.id))
        val snack = game.snacks.first()
        teleport(eater, snack.pos)
        game.drainEvents()
        stepSeconds(game, 0.1)
        assertEquals(1, eater.snacksEaten)
        assertEquals(snack.kind.points, eater.snackPoints, 0.001)
        assertTrue(game.snacks.none { it.id == snack.id })
        val events = game.drainEvents()
        assertTrue(events.any {
            it is GameEvent.SnackEaten &&
                it.playerId == eater.id &&
                it.points == snack.kind.points
        })
    }

    @Test
    fun `Nachschub haelt Dichte, nichts Abgelaufenes bleibt`() {
        val game = snackGame()
        parkOthers(game, emptySet())
        stepSeconds(game, 40.0)
        val normal = game.snacks.count { !it.kind.special }
        assertTrue("Dichte $normal", normal in 14..24)
        assertTrue(game.snacks.all {
            it.remainingSeconds(game.time) > 0.0
        })
        // Höchstens ein besonderes Item in der Arena.
        assertTrue(game.snacks.count { it.kind.special } <= 1)
    }

    @Test
    fun `Versteinert und Freimal naschen nicht`() {
        val game = snackGame()
        val frozen = game.players[0]
        val protectedPlayer = game.players[1]
        parkOthers(game, setOf(0, 1))
        // Leckereien fern von den geparkten Spielern, damit
        // nur die beiden Test-Figuren in Reichweite sind.
        val parked = game.players.filter { it.id !in setOf(0, 1) }
        val snacks = game.snacks.filter { snack ->
            parked.all { it.pos.distanceTo(snack.pos) > 12.0 }
        }.take(2)
        assertEquals(2, snacks.size)
        frozen.role = Role.FROZEN
        teleport(frozen, snacks[0].pos)
        protectedPlayer.role = Role.RUNNER
        protectedPlayer.islandProtected = true
        teleport(protectedPlayer, snacks[1].pos)
        stepSeconds(game, 0.2)
        assertEquals(0, frozen.snacksEaten)
        assertEquals(0, protectedPlayer.snacksEaten)
        assertTrue(game.snacks.any { it.id == snacks[0].id })
        assertTrue(game.snacks.any { it.id == snacks[1].id })
    }

    @Test
    fun `Doppelpunkte verdoppeln Nasch-Punkte`() {
        val game = snackGame()
        val eater = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(eater.id))
        eater.doublePointsUntil = 999.0
        val snack = game.snacks.first()
        teleport(eater, snack.pos)
        stepSeconds(game, 0.1)
        assertEquals(
            snack.kind.points * 2, eater.snackPoints, 0.001
        )
    }

    // ---------- Besonderes Item ----------

    @Test
    fun `Besonderes Item spawnt selten und gibt 10 Punkte`() {
        val game = snackGame()
        parkOthers(game, emptySet())
        stepSeconds(game, 14.0)
        val treat = game.snacks.firstOrNull { it.kind.special }
        assertNotNull("kein besonderes Item gespawnt", treat)
        val collector = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(collector.id))
        val before = collector.snackPoints
        teleport(collector, treat!!.pos)
        game.drainEvents()
        stepSeconds(game, 0.1)
        assertEquals(treat.kind, collector.carriedTreat)
        assertTrue(collector.snackPoints - before >= 10.0)
        assertEquals(1, collector.treatsCollected)
        assertEquals(0, collector.treatsStolen)
        assertTrue(game.drainEvents().any {
            it is GameEvent.TreatPickedUp && !it.stolen
        })
    }

    @Test
    fun `Fang laesst Item fallen, Klauen gibt 5, Verlierer gesperrt`() {
        val game = snackGame()
        val catcher = game.players[0]
        val carrier = game.players[1]
        val thief = game.players[2]
        parkOthers(game, setOf(0, 1, 2))
        catcher.role = Role.CATCHER
        carrier.role = Role.RUNNER
        carrier.carriedTreat = SnackKind.CAKE
        thief.role = Role.RUNNER
        teleport(catcher, Vec2(0.0, 0.0))
        teleport(carrier, Vec2(2.0, 0.0))
        teleport(thief, Vec2(-30.0, 0.0))
        game.drainEvents()
        stepSeconds(game, 0.1)
        // Gefangen: Item gefallen, Punkte bleiben.
        assertNull(carrier.carriedTreat)
        val dropped = game.snacks.firstOrNull { it.kind.special }
        assertNotNull(dropped)
        assertTrue(dropped!!.dropped)
        assertTrue(game.drainEvents().any {
            it is GameEvent.TreatDropped &&
                it.playerId == carrier.id
        })
        // Verlierer darf es nicht sofort wieder aufheben.
        parkOthers(game, setOf(1, 2))
        teleport(carrier, dropped.pos)
        teleport(thief, Vec2(-30.0, 0.0))
        stepSeconds(game, 0.2)
        assertNull(carrier.carriedTreat)
        assertTrue(game.snacks.any { it.id == dropped.id })
        // Ein anderer klaut es: 5 Punkte + trägt es dann.
        teleport(carrier, Vec2(30.0, 0.0))
        teleport(thief, dropped.pos)
        stepSeconds(game, 0.1)
        assertEquals(SnackKind.CAKE, thief.carriedTreat)
        assertEquals(5.0, thief.snackPoints, 0.001)
        assertEquals(1, thief.treatsStolen)
    }

    @Test
    fun `Kronenklau und Bomben-Uebergabe lassen Item fallen`() {
        // Kronenklau: Opfer verliert Krone + Item.
        val crown = snackGame(mode = CrownMode())
        val victim = crown.players[0]
        val thief = crown.players[1]
        parkOthers(crown, setOf(0, 1))
        victim.role = Role.CROWN
        victim.carriedTreat = SnackKind.GOLD_BERRY
        thief.role = Role.RUNNER
        teleport(victim, Vec2(0.0, 0.0))
        teleport(thief, Vec2(2.0, 0.0))
        stepSeconds(crown, 0.1)
        assertNull(victim.carriedTreat)
        assertTrue(crown.snacks.any { it.kind.special && it.dropped })

        // Bombenfangen: Empfänger lässt sein Item fallen.
        val bomb = snackGame(mode = BombMode())
        val passer = bomb.players[0]
        val receiver = bomb.players[1]
        parkOthers(bomb, setOf(0, 1))
        passer.role = Role.BOMB
        receiver.role = Role.RUNNER
        receiver.carriedTreat = SnackKind.CAKE
        teleport(passer, Vec2(0.0, 0.0))
        teleport(receiver, Vec2(2.0, 0.0))
        stepSeconds(bomb, 0.1)
        assertNull(receiver.carriedTreat)
        assertTrue(bomb.snacks.any { it.kind.special && it.dropped })
    }

    @Test
    fun `Schild-Abpraller laesst nichts fallen`() {
        val game = snackGame(
            modifiers = ModifierSettings(snacks = true, powerUps = true)
        )
        val catcher = game.players[0]
        val carrier = game.players[1]
        parkOthers(game, setOf(0, 1))
        catcher.role = Role.CATCHER
        carrier.role = Role.RUNNER
        carrier.hasShield = true
        carrier.carriedTreat = SnackKind.CAKE
        teleport(catcher, Vec2(0.0, 0.0))
        teleport(carrier, Vec2(2.0, 0.0))
        stepSeconds(game, 0.1)
        assertEquals(SnackKind.CAKE, carrier.carriedTreat)
        assertTrue(game.snacks.none { it.kind.special })
    }

    @Test
    fun `Gehender Spieler laesst Item liegen`() {
        val game = snackGame()
        val leaving = game.players[1]
        leaving.carriedTreat = SnackKind.GOLD_BERRY
        game.removePlayer(leaving.id, Random(3))
        assertTrue(game.snacks.any {
            it.kind == SnackKind.GOLD_BERRY && it.dropped
        })
    }

    // ---------- Bots + Balance ----------

    @Test
    fun `Bot laeuft zu naher Leckerei`() {
        val game = snackGame(bots = true)
        val bot = game.players.first {
            it.isBot && it.role == Role.RUNNER
        }
        parkOthers(game, setOf(bot.id))
        // Fänger weit weg, Leckerei 12 Einheiten rechts vom Bot.
        val snack = game.snacks.minByOrNull {
            abs(it.pos.x) + abs(it.pos.y)
        }!!
        teleport(bot, snack.pos + Vec2(-12.0, 0.0))
        val controller = BotController(Random(5))
        val input = controller.inputsFor(game, 1.0 / 30.0)[bot.id]
        assertNotNull(input)
        assertTrue(
            "Bot läuft nicht zur Leckerei: ${input!!.move}",
            input.move.x > 0.3
        )
    }

    @Test
    fun `Balance Naschen ist Zusatz, Fang bleibt Hauptquelle`() {
        // Drei Seeds aggregiert, damit ein Zufalls-Ausreißer
        // die Balance-Aussage nicht kippt.
        var snackPoints = 0.0
        var catches = 0
        var totalScore = 0.0
        for (seed in listOf(11, 12, 13)) {
            val game = snackGame(count = 6, bots = true, seed = seed)
            val controller = BotController(Random(seed))
            repeat(90 * 30) {
                game.step(
                    1.0 / 30.0,
                    controller.inputsFor(game, 1.0 / 30.0)
                )
            }
            snackPoints += game.players.sumOf { it.snackPoints }
            catches += game.players.sumOf { it.catches }
            totalScore += game.players.sumOf { it.score }
        }
        assertTrue("Bots naschen: $snackPoints", snackPoints > 60.0)
        assertTrue("Fänge passieren: $catches", catches > 0)
        // Naschen darf die Runde nicht dominieren.
        assertTrue(
            "Naschen $snackPoints von $totalScore",
            snackPoints < totalScore * 0.45
        )
    }

    // ---------- Sticker + Titel ----------

    @Test
    fun `Nasch-Sticker und Titel`() {
        val result = KidLogic.awardRound(
            KidProgress(),
            OwnRoundStats(
                mode = GameModeType.CLASSIC,
                snacksEaten = 60,
                treatsCollected = 2,
                treatsStolen = 1
            ),
            todayEpochDay = 20000
        )
        assertTrue(result.newStickers.contains(Sticker.SNACK_FIRST))
        assertTrue(result.newStickers.contains(Sticker.SNACK_PRO))
        assertTrue(result.newStickers.contains(Sticker.GOLD_TREAT))
        assertTrue(result.newStickers.contains(Sticker.TREAT_THIEF))
        assertEquals(60, result.progress.totalSnacks)
        // Persistenz-Roundtrip inkl. Nasch-Zähler.
        assertEquals(
            60,
            KidProgress.decode(result.progress.encode()).totalSnacks
        )
        val titles = assignTitles(
            listOf(
                PlayerRoundStats("A", score = 100.0, catches = 3),
                PlayerRoundStats(
                    "B", score = 80.0,
                    snacksEaten = 25, treatsCollected = 1
                ),
                PlayerRoundStats("C", score = 50.0)
            ),
            GameModeType.CLASSIC
        )
        assertTrue(titles.any { it.contains("Nasch-Profi") })
    }

    // ---------- Kamera ----------

    @Test
    fun `Kamera Standard Totale, gespeichert robust`() {
        assertEquals(CameraMode.TOTAL, CameraMode.DEFAULT)
        assertEquals(CameraMode.TOTAL, CameraMode.fromStored(null))
        assertEquals(CameraMode.TOTAL, CameraMode.fromStored("kaputt"))
        assertEquals(
            CameraMode.CLOSE, CameraMode.fromStored("CLOSE")
        )
        assertEquals(
            CameraMode.CLOSE, CameraMode.TOTAL.toggled()
        )
        // Knopf: Totale -> Nah dran -> 3D (2,5D entfernt).
        assertEquals(
            CameraMode.THREE_D, CameraMode.CLOSE.toggled()
        )
        assertEquals(
            CameraMode.TOTAL, CameraMode.fromStored("TILT")
        )
        // The in-game button cycles endlessly through all
        // modes: 3D wraps back to total, never gets stuck.
        assertEquals(
            CameraMode.TOTAL, CameraMode.THREE_D.toggled()
        )
        var mode = CameraMode.TOTAL
        val sequence = List(6) {
            mode = mode.toggled()
            mode
        }
        assertEquals(
            listOf(
                CameraMode.CLOSE, CameraMode.THREE_D,
                CameraMode.TOTAL, CameraMode.CLOSE,
                CameraMode.THREE_D, CameraMode.TOTAL
            ),
            sequence
        )
    }

    @Test
    fun `Nah dran Radius enger als Totale`() {
        assertEquals(28.0, CameraLogic.closeViewRadius(39.0), 0.001)
        assertTrue(
            CameraLogic.closeViewRadius(67.0) in 29.0..32.0
        )
        assertTrue(
            CameraLogic.closeViewRadius(95.0) in 40.0..45.0
        )
        assertTrue(CameraLogic.closeViewRadius(200.0) <= 48.0)
    }

    @Test
    fun `Welt Bildschirm Transformation ist umkehrbar`() {
        val view = CameraLogic.viewFor(
            CameraMode.CLOSE, Vec2(20.0, -10.0), 67.0,
            screenWidthPx = 1080.0, screenHeightPx = 2400.0
        )
        // Eigene Figur ist in der Bildmitte.
        val ownPx = view.worldToScreen(Vec2(20.0, -10.0))
        assertEquals(540.0, ownPx.x, 0.001)
        assertEquals(1200.0, ownPx.y, 0.001)
        for (world in listOf(
            Vec2(0.0, 0.0), Vec2(50.0, 30.0), Vec2(-40.0, -60.0)
        )) {
            val back = view.screenToWorld(view.worldToScreen(world))
            assertEquals(world.x, back.x, 0.001)
            assertEquals(world.y, back.y, 0.001)
        }
        // Totale: Feldmitte ist Bildmitte, Rand passt ins Bild.
        val total = CameraLogic.viewFor(
            CameraMode.TOTAL, Vec2(30.0, 30.0), 67.0,
            screenWidthPx = 1000.0, screenHeightPx = 1000.0
        )
        val centerPx = total.worldToScreen(Vec2.ZERO)
        assertEquals(500.0, centerPx.x, 0.001)
        assertTrue(total.isVisible(Vec2(67.0, 0.0)))
        assertFalse(view.isVisible(Vec2(-60.0, 60.0)))
        assertTrue(view.isVisible(Vec2(25.0, -5.0)))
    }

    @Test
    fun `Kamera Glaettung sanft, Sprung schnappt`() {
        val start = Vec2(0.0, 0.0)
        val target = Vec2(10.0, 0.0)
        val one = CameraLogic.smoothCenter(start, target, 1.0 / 60.0)
        assertTrue(one.x in 0.1..9.9)
        var center = start
        repeat(120) {
            center = CameraLogic.smoothCenter(
                center, target, 1.0 / 60.0
            )
        }
        assertEquals(10.0, center.x, 0.05)
        // Großer Sprung (Respawn) ohne lange Kamerafahrt.
        assertEquals(
            Vec2(80.0, 0.0),
            CameraLogic.smoothCenter(start, Vec2(80.0, 0.0), 0.016)
        )
    }

    @Test
    fun `Rand-Pfeil nur ausserhalb, Richtung stimmt`() {
        val view = CameraLogic.viewFor(
            CameraMode.CLOSE, Vec2.ZERO, 67.0,
            screenWidthPx = 1000.0, screenHeightPx = 1600.0
        )
        assertNull(
            CameraLogic.edgeIndicator(view, Vec2(5.0, 5.0), 60.0)
        )
        val right = CameraLogic.edgeIndicator(
            view, Vec2(60.0, 0.0), 60.0
        )
        assertNotNull(right)
        assertEquals(0.0, right!!.angleRad, 0.01)
        assertTrue(right.screenPos.x in 900.0..1000.0)
        assertEquals(800.0, right.screenPos.y, 1.0)
        val up = CameraLogic.edgeIndicator(
            view, Vec2(0.0, -60.0), 60.0
        )
        assertNotNull(up)
        assertEquals(-Math.PI / 2.0, up!!.angleRad, 0.01)
        assertTrue(up.screenPos.y in 0.0..120.0)
        // Ecke: Pfeil bleibt im Bild.
        val corner = CameraLogic.edgeIndicator(
            view, Vec2(80.0, 80.0), 60.0
        )
        assertNotNull(corner)
        assertTrue(corner!!.screenPos.x in 60.0..940.0)
        assertTrue(corner.screenPos.y in 60.0..1540.0)
    }

    @Test
    fun `Minimap Anteile Mitte Rand und Klemmung`() {
        val center = CameraLogic.minimapFraction(Vec2.ZERO, 67.0)
        assertEquals(0.5, center.x, 0.001)
        assertEquals(0.5, center.y, 0.001)
        val right = CameraLogic.minimapFraction(Vec2(67.0, 0.0), 67.0)
        assertEquals(1.0, right.x, 0.001)
        val outside = CameraLogic.minimapFraction(
            Vec2(500.0, -500.0), 67.0
        )
        assertEquals(1.0, outside.x, 0.001)
        assertEquals(0.0, outside.y, 0.001)
    }
}
