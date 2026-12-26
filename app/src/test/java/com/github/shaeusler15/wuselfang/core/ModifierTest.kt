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
 * Spiel-Modifier (Schrumpfendes Feld, Freimal, Hindernisse,
 * Power-ups): Kernlogik, Bots und Sound-Definitionen.
 * Alle Modifier sind einzeln schaltbar und mit jedem Modus
 * kombinierbar; ohne Modifier bleibt das Spiel wie bisher.
 */
class ModifierTest {

    private fun players(count: Int, bots: Boolean = false):
        List<PlayerState> = (0 until count).map {
        PlayerState(it, "Spieler$it", FigureConfig(), isBot = bots || it > 0)
    }

    private fun game(
        mode: GameMode = ClassicMode(),
        count: Int = 6,
        roundSeconds: Double = 90.0,
        modifiers: ModifierSettings = ModifierSettings.NONE,
        seed: Int = 7,
        bots: Boolean = false
    ): Game = Game(
        players(count, bots), mode, roundSeconds, Random(seed),
        modifiers = modifiers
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

    /** Alle außer [keep] weit weg parken, damit nichts stört. */
    private fun parkOthers(game: Game, keep: Set<Int>) {
        game.players.filter { it.id !in keep }
            .forEachIndexed { index, player ->
                val angle = index * 2.0 * Math.PI / 6.0 + 0.4
                teleport(
                    player,
                    Vec2(
                        cos(angle) * game.fieldRadius * 0.85,
                        sin(angle) * game.fieldRadius * 0.85
                    )
                )
            }
    }

    // ---------- Einstellungen / Maske ----------

    @Test
    fun `ModifierSettings Maske Roundtrip und alte Werte`() {
        assertEquals(ModifierSettings.NONE, ModifierSettings())
        assertFalse(ModifierSettings.NONE.anyEnabled)
        assertTrue(ModifierSettings.ALL.anyEnabled)
        assertEquals(31, ModifierSettings.ALL.toMask())
        // Alle 32 Kombinationen überleben die Maske.
        for (mask in 0..31) {
            assertEquals(mask, ModifierSettings.fromMask(mask).toMask())
        }
        // Fehlend/negativ = keine Modifier (alter Host/Client).
        assertEquals(ModifierSettings.NONE, ModifierSettings.fromMask(null))
        assertEquals(ModifierSettings.NONE, ModifierSettings.fromMask(-1))
        // Unbekannte Bits (neuerer Host) werden ignoriert.
        assertEquals(
            ModifierSettings.ALL, ModifierSettings.fromMask(255)
        )
        val settings = ModifierSettings.NONE
            .toggled(GameModifier.SAFE_ISLAND)
            .with(GameModifier.POWER_UPS, true)
        assertTrue(settings.safeIsland)
        assertTrue(settings.powerUps)
        assertFalse(settings.shrinkingField)
        assertEquals(
            listOf(GameModifier.SAFE_ISLAND, GameModifier.POWER_UPS),
            settings.enabledModifiers()
        )
        assertFalse(
            settings.toggled(GameModifier.SAFE_ISLAND).safeIsland
        )
    }

    // ---------- Schrumpfendes Feld ----------

    @Test
    fun `Schrumpf-Faktor reine Funktion`() {
        assertEquals(1.0, ShrinkingField.factorAt(0.0), 1e-9)
        assertEquals(1.0, ShrinkingField.factorAt(0.5), 1e-9)
        assertEquals(0.775, ShrinkingField.factorAt(0.75), 1e-9)
        assertEquals(0.55, ShrinkingField.factorAt(1.0), 1e-9)
        assertEquals(0.55, ShrinkingField.factorAt(1.5), 1e-9)
        assertEquals(1.0, ShrinkingField.factorAt(-0.5), 1e-9)
        assertEquals(0.55, ShrinkingField.factorAt(90.0, 90.0), 1e-9)
        assertEquals(1.0, ShrinkingField.factorAt(45.0, 90.0), 1e-9)
        // Monoton fallend ab der Halbzeit.
        var previous = 1.0
        for (step in 0..20) {
            val factor = ShrinkingField.factorAt(step / 20.0)
            assertTrue(factor <= previous + 1e-9)
            previous = factor
        }
    }

    @Test
    fun `Feld schrumpft ab Halbzeit Figuren bleiben drin`() {
        val game = game(
            modifiers = ModifierSettings(shrinkingField = true)
        )
        val base = game.baseFieldRadius
        assertEquals(base, game.fieldRadius, 1e-9)
        stepSeconds(game, 45.0) // Halbzeit von 90 s
        assertEquals(base, game.fieldRadius, 0.01)
        // Läufer an den Rand stellen, dann weiter schrumpfen.
        val runner = game.players.first { it.role == Role.RUNNER }
        teleport(runner, Vec2(game.fieldRadius - Balance.PLAYER_RADIUS, 0.0))
        stepSeconds(game, 22.5) // 67,5 s = 75 % der Runde
        assertEquals(base * 0.775, game.fieldRadius, 0.05)
        assertTrue(
            ArenaShape.contains(runner.pos, game.fieldRadius, Balance.PLAYER_RADIUS)
        )
        stepSeconds(game, 22.5) // Runde zu Ende
        assertEquals(GamePhase.FINISHED, game.phase)
        assertEquals(base * 0.55, game.fieldRadius, 0.05)
        assertEquals(base, game.baseFieldRadius, 1e-9)
        // Niemand scheidet aus.
        assertEquals(6, game.players.size)
        game.players.forEach {
            assertTrue(
                ArenaShape.contains(it.pos, game.fieldRadius, Balance.PLAYER_RADIUS)
            )
        }
    }

    @Test
    fun `Ohne Schrumpf-Modifier bleibt Feldradius gleich`() {
        val game = game()
        val base = game.fieldRadius
        stepSeconds(game, 80.0)
        assertEquals(base, game.fieldRadius, 1e-9)
        assertEquals(1.0, game.shrinkFactor, 1e-9)
        assertNull(game.safeIsland)
        assertTrue(game.obstacles.isEmpty())
        assertNull(game.powerUp)
    }

    @Test
    fun `Spaeteinsteiger spawnt im aktuellen geschrumpften Feld`() {
        val game = game(
            modifiers = ModifierSettings.ALL
        )
        stepSeconds(game, 60.0)
        assertTrue(game.fieldRadius < game.baseFieldRadius)
        val late = PlayerState(99, "Spät", FigureConfig())
        game.addPlayerLate(late, Random(3))
        assertTrue(ArenaShape.contains(late.pos, game.fieldRadius))
        assertTrue(late.isImmune(game.time))
        // Nicht in Hindernis, nicht auf dem Freimal.
        game.obstacles.forEach { obstacle ->
            assertTrue(
                late.pos.distanceTo(obstacle.pos) >=
                    obstacle.radius + Balance.PLAYER_RADIUS - 0.01
            )
        }
        assertFalse(game.safeIsland!!.contains(late.pos))
    }

    // ---------- Freimal ----------

    @Test
    fun `Freimal Platzierung Abstand zu Rand und Mitte`() {
        val placements = listOf(21.4, 30.25, 38.9, 55.0, 67.4, 95.3)
        placements.forEach { placement ->
            for (seed in 0 until 50) {
                val island = ModifierPlacement.placeSafeIsland(
                    placement, Random(seed)
                )
                assertTrue(island.radius in 7.0..11.0)
                // Nicht auf dem Mitte-Spawn.
                assertTrue(
                    island.pos.length >=
                        island.radius + Balance.PLAYER_RADIUS + 0.5 - 0.01
                )
                // Ganz im Feld, nicht am Rand klebend.
                assertTrue(
                    ArenaShape.contains(
                        island.pos, placement,
                        island.radius + Balance.ARENA_PLACEMENT_MARGIN
                    )
                )
            }
        }
    }

    @Test
    fun `Freimal schuetzt vor Fang Infektion und Versteinern`() {
        val modifiers = ModifierSettings(safeIsland = true)
        // Klassisch + Infektion + Versteinern: Fänger steht mit
        // auf der Insel und berührt den Läufer – nichts passiert.
        listOf(ClassicMode(), InfectionMode(), FreezeMode())
            .forEach { mode ->
                val game = game(mode = mode, modifiers = modifiers)
                val island = game.safeIsland!!
                val catcher = game.players.first { it.role == Role.CATCHER }
                val runner = game.players.first { it.role == Role.RUNNER }
                parkOthers(game, setOf(catcher.id, runner.id))
                teleport(runner, island.pos)
                teleport(catcher, island.pos + Vec2(6.0, 0.0))
                stepSeconds(game, 1.0)
                assertEquals(Role.CATCHER, catcher.role)
                assertEquals(Role.RUNNER, runner.role)
                assertTrue(runner.islandProtected)
                assertTrue(
                    runner.islandProtectionLeft(game.time) in 1.5..2.5
                )
                // Keine Punkte auf dem Freimal.
                assertEquals(0.0, runner.score, 0.001)
                assertEquals(0.0, catcher.score, 0.001)
            }
    }

    @Test
    fun `Freimal Krone nicht klaubar und keine Punkte`() {
        val game = game(
            mode = CrownMode(),
            modifiers = ModifierSettings(safeIsland = true)
        )
        val island = game.safeIsland!!
        val carrier = game.players.first { it.role == Role.CROWN }
        val thief = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(carrier.id, thief.id))
        teleport(carrier, island.pos)
        teleport(thief, island.pos + Vec2(6.0, 0.0))
        stepSeconds(game, 1.0)
        assertEquals(Role.CROWN, carrier.role)
        assertEquals(Role.RUNNER, thief.role)
        assertEquals(0.0, carrier.score, 0.001)
        assertEquals(0.0, carrier.crownSeconds, 0.001)
        assertEquals(0, thief.crownSteals)
    }

    @Test
    fun `Freimal Bombe tickt weiter aber keine Weitergabe`() {
        val mode = BombMode(Random(5))
        val game = game(
            mode = mode,
            modifiers = ModifierSettings(safeIsland = true)
        )
        val island = game.safeIsland!!
        val carrier = game.players.first { it.role == Role.BOMB }
        val runner = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(carrier.id, runner.id))
        val fuseBefore = mode.fuseLeftSeconds
        // Träger geschützt auf der Insel, Läufer draußen berührt ihn.
        teleport(
            carrier,
            island.pos + Vec2(island.radius - 2.0, 0.0)
        )
        teleport(
            runner,
            island.pos + Vec2(island.radius + 4.0, 0.0)
        )
        stepSeconds(game, 1.0)
        assertEquals(Role.BOMB, carrier.role)
        assertEquals(Role.RUNNER, runner.role)
        assertEquals(0, carrier.bombPasses)
        assertEquals(0.0, carrier.score, 0.001)
        // Bombe tickt trotzdem weiter.
        assertTrue(mode.fuseLeftSeconds < fuseBefore - 0.9)
    }

    @Test
    fun `Freimal Schutz endet nach 3s Schubs und Abklingzeit`() {
        val game = game(
            modifiers = ModifierSettings(safeIsland = true)
        )
        val island = game.safeIsland!!
        val runner = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(runner.id))
        teleport(runner, island.pos)
        stepSeconds(game, 0.1)
        assertTrue(runner.islandProtected)
        assertTrue(runner.onSafeIsland)
        stepSeconds(game, 3.1)
        // Schutz weg, sanft rausgeschubst, Abklingzeit läuft.
        assertFalse(runner.islandProtected)
        assertFalse(runner.onSafeIsland)
        assertTrue(
            runner.pos.distanceTo(island.pos) > island.radius
        )
        assertTrue(runner.islandCooldownLeft(game.time) > 0.0)
        // Sofort wieder drauf: kein Schutz, Punkte laufen wieder.
        val scoreBefore = runner.score
        teleport(runner, island.pos)
        stepSeconds(game, 0.5)
        assertTrue(runner.onSafeIsland)
        assertFalse(runner.islandProtected)
        assertTrue(runner.score > scoreBefore)
        // Runter, Abklingzeit abwarten, wieder drauf: Schutz da.
        teleport(runner, Vec2(0.0, -game.fieldRadius * 0.8))
        stepSeconds(game, 2.0)
        assertEquals(0.0, runner.islandCooldownLeft(game.time), 0.01)
        teleport(runner, island.pos)
        stepSeconds(game, 0.1)
        assertTrue(runner.islandProtected)
    }

    @Test
    fun `Versteinerter auf Freimal kann befreit werden`() {
        val modifiers = ModifierSettings(safeIsland = true)
        // Befreier draußen: Befreiung + Punkte.
        val game = game(mode = FreezeMode(), modifiers = modifiers)
        val island = game.safeIsland!!
        val frozen = game.players.first { it.role == Role.RUNNER }
        val rescuer = game.players.first {
            it.role == Role.RUNNER && it.id != frozen.id
        }
        parkOthers(game, setOf(frozen.id, rescuer.id))
        frozen.role = Role.FROZEN
        teleport(
            frozen,
            island.pos + Vec2(island.radius - 2.0, 0.0)
        )
        teleport(
            rescuer,
            island.pos + Vec2(island.radius + 4.0, 0.0)
        )
        stepSeconds(game, 0.1)
        assertEquals(Role.RUNNER, frozen.role)
        assertTrue(rescuer.score >= Balance.POINTS_PER_RESCUE)

        // Befreier selbst geschützt auf der Insel: Befreiung ja,
        // aber keine Punkte für den Geschützten.
        val game2 = game(mode = FreezeMode(), modifiers = modifiers)
        val island2 = game2.safeIsland!!
        val frozen2 = game2.players.first { it.role == Role.RUNNER }
        val rescuer2 = game2.players.first {
            it.role == Role.RUNNER && it.id != frozen2.id
        }
        parkOthers(game2, setOf(frozen2.id, rescuer2.id))
        frozen2.role = Role.FROZEN
        teleport(frozen2, island2.pos)
        teleport(rescuer2, island2.pos + Vec2(6.0, 0.0))
        stepSeconds(game2, 0.5)
        assertEquals(Role.RUNNER, frozen2.role)
        assertTrue(rescuer2.islandProtected)
        assertEquals(0.0, rescuer2.score, 0.001)
    }

    // ---------- Hindernisse ----------

    @Test
    fun `Hindernis Platzierung Anzahl und Mindestabstaende`() {
        assertEquals(2, ModifierPlacement.obstacleCountFor(2))
        assertEquals(2, ModifierPlacement.obstacleCountFor(3))
        assertEquals(3, ModifierPlacement.obstacleCountFor(4))
        assertEquals(3, ModifierPlacement.obstacleCountFor(6))
        assertEquals(4, ModifierPlacement.obstacleCountFor(7))
        assertEquals(4, ModifierPlacement.obstacleCountFor(12))
        listOf(2, 4, 6, 12).forEach { count ->
            val base = Balance.fieldRadiusFor(count)
            listOf(base, base * Balance.SHRINK_END_FACTOR)
                .forEach { placement ->
                    for (seed in 0 until 30) {
                        val island = ModifierPlacement.placeSafeIsland(
                            placement, Random(seed)
                        )
                        val obstacles =
                            ModifierPlacement.placeObstacles(
                                count, placement, island, Random(seed + 100)
                            )
                        assertEquals(
                            ModifierPlacement.obstacleCountFor(count),
                            obstacles.size
                        )
                        obstacles.forEach { obstacle ->
                            // Abstand Mitte-Spawn und Rand.
                            assertTrue(
                                obstacle.pos.length >= obstacle.radius +
                                    Balance.PLAYER_RADIUS + 0.5 - 0.01
                            )
                            assertTrue(
                                ArenaShape.contains(
                                    obstacle.pos, placement,
                                    obstacle.radius +
                                        Balance.ARENA_PLACEMENT_MARGIN
                                )
                            )
                            // Abstand zum Freimal.
                            assertTrue(
                                obstacle.pos.distanceTo(island.pos) >=
                                    obstacle.radius + island.radius +
                                    1.0 - 0.01
                            )
                        }
                        for (i in obstacles.indices) {
                            for (j in i + 1 until obstacles.size) {
                                assertTrue(
                                    obstacles[i].pos.distanceTo(
                                        obstacles[j].pos
                                    ) >= obstacles[i].radius +
                                        obstacles[j].radius + 2.0 - 0.01
                                )
                            }
                        }
                    }
                }
        }
    }

    @Test
    fun `Hindernis Kollision gleitet an Kante entlang`() {
        val obstacle = Obstacle(Vec2.ZERO, 7.0, ObstacleKind.TREE)
        // Schräg dagegen: herausgeschoben, Tangente bleibt.
        val result = resolveObstacleCollision(
            Vec2(10.0, 0.0), Vec2(-20.0, 10.0), listOf(obstacle)
        )
        assertTrue(result.hit)
        assertEquals(11.0, result.pos.x, 0.001)
        assertEquals(0.0, result.pos.y, 0.001)
        assertEquals(0.0, result.vel.x, 0.001)
        assertEquals(10.0, result.vel.y, 0.001)
        // Frontal: steht an der Kante, geht nicht hindurch.
        val frontal = resolveObstacleCollision(
            Vec2(5.0, 0.0), Vec2(-30.0, 0.0), listOf(obstacle)
        )
        assertEquals(11.0, frontal.pos.length, 0.001)
        assertEquals(0.0, frontal.vel.length, 0.001)
        // Daneben: keine Kollision.
        val free = resolveObstacleCollision(
            Vec2(20.0, 0.0), Vec2(-30.0, 0.0), listOf(obstacle)
        )
        assertFalse(free.hit)
        assertEquals(Vec2(20.0, 0.0), free.pos)
    }

    @Test
    fun `Dash geht nicht durch Hindernis`() {
        val game = game(
            modifiers = ModifierSettings(obstacles = true)
        )
        assertTrue(game.obstacles.isNotEmpty())
        val obstacle = game.obstacles.minByOrNull { it.pos.x }!!
        val runner = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(runner.id))
        teleport(
            runner,
            obstacle.pos + Vec2(obstacle.radius + 12.0, 0.0)
        )
        val input = mapOf(
            runner.id to PlayerInput(move = Vec2(-1.0, 0.0), dash = true)
        )
        repeat(60) {
            game.step(1.0 / 30.0, input)
            assertTrue(
                runner.pos.distanceTo(obstacle.pos) >=
                    obstacle.radius + Balance.PLAYER_RADIUS - 0.01
            )
        }
        // Nicht auf der anderen Seite gelandet.
        assertTrue(runner.pos.x > obstacle.pos.x)
    }

    @Test
    fun `Startaufstellung nie in Hindernis oder auf Freimal`() {
        for (seed in 0 until 30) {
            val game = game(
                count = 9,
                modifiers = ModifierSettings.ALL,
                seed = seed
            )
            game.players.forEach { player ->
                game.obstacles.forEach { obstacle ->
                    assertTrue(
                        player.pos.distanceTo(obstacle.pos) >=
                            obstacle.radius +
                            Balance.PLAYER_RADIUS - 0.01
                    )
                }
                assertFalse(game.safeIsland!!.contains(player.pos))
            }
        }
    }

    @Test
    fun `Bot Steering um Hindernis bleibt nicht haengen`() {
        // Deterministische Simulation derselben Funktionen, die
        // BotController + Game nutzen (Steering + Kollision).
        val obstacles = listOf(
            Obstacle(Vec2.ZERO, 7.0, ObstacleKind.TREE),
            Obstacle(Vec2(18.0, 6.0), 5.95, ObstacleKind.ROCK)
        )
        var pos = Vec2(-35.0, -10.0)
        val target = Vec2(35.0, 12.0)
        var reached = false
        repeat(600) {
            val desired = target - pos
            if (desired.length < 3.0) {
                reached = true
                return@repeat
            }
            val move = steerAroundObstacles(pos, desired, obstacles)
            val vel = move.normalized() * Balance.BASE_SPEED
            pos += vel * (1.0 / 30.0)
            pos = resolveObstacleCollision(pos, vel, obstacles).pos
            obstacles.forEach { obstacle ->
                assertTrue(
                    pos.distanceTo(obstacle.pos) >=
                        obstacle.radius + Balance.PLAYER_RADIUS - 0.01
                )
            }
        }
        assertTrue("Bot erreicht Ziel hinter Hindernissen", reached)
    }

    // ---------- Power-ups ----------

    @Test
    fun `Powerup erscheint sammelt ein und verschwindet`() {
        val modifiers = ModifierSettings(powerUps = true)
        val game = game(modifiers = modifiers)
        stepSeconds(game, 14.5)
        assertNull(game.powerUp)
        stepSeconds(game, 1.0)
        val star = game.powerUp
        assertNotNull(star)
        assertTrue(star!!.remainingSeconds(game.time) in 9.0..10.0)
        assertTrue(ArenaShape.contains(star.pos, game.fieldRadius))
        // Einsammeln: Effekt aktiv, Ereignis mit Art. Andere
        // Spieler stehen still und haben Spawn-Abstand zum Stern.
        val runner = game.players.first { it.role == Role.RUNNER }
        val catcher = game.players.first { it.role == Role.CATCHER }
        teleport(
            catcher,
            if (star.pos.length > 1.0) {
                star.pos.normalized() * -game.fieldRadius * 0.85
            } else {
                Vec2(0.0, game.fieldRadius * 0.85)
            }
        )
        game.drainEvents()
        teleport(runner, star.pos)
        stepSeconds(game, 0.1)
        assertNull(game.powerUp)
        val events = game.drainEvents()
        assertTrue(
            events.any {
                it is GameEvent.PowerUpCollected &&
                    it.playerId == runner.id && it.kind == star.kind
            }
        )
        assertTrue(
            runner.activePowerUps(game.time)
                .any { it.kind == star.kind }
        )

        // Nicht eingesammelt: verschwindet nach ~10 s, nächstes
        // Sternchen kommt im 15-s-Rhythmus.
        val game2 = game(modifiers = modifiers, seed = 11)
        stepSeconds(game2, 15.5)
        assertNotNull(game2.powerUp)
        stepSeconds(game2, 10.0)
        assertNull(game2.powerUp)
        stepSeconds(game2, 5.0)
        assertNotNull(game2.powerUp)
    }

    @Test
    fun `Powerup Position nicht in Hindernis oder Freimal`() {
        val game = game(modifiers = ModifierSettings.ALL, seed = 21)
        // Spieler parken, damit das Sternchen nicht sofort weg ist.
        parkOthers(game, emptySet())
        stepSeconds(game, 15.5)
        val star = game.powerUp
        assertNotNull(star)
        game.obstacles.forEach { obstacle ->
            assertTrue(
                star!!.pos.distanceTo(obstacle.pos) >=
                    obstacle.radius + Balance.POWER_UP_PICKUP_DISTANCE - 0.01
            )
        }
        assertTrue(
            star!!.pos.distanceTo(game.safeIsland!!.pos) >=
                game.safeIsland!!.radius + 2.0 - 0.01
        )
    }

    @Test
    fun `Turbo Schuh macht 25 Prozent schneller und laeuft ab`() {
        fun runDistance(withTurbo: Boolean): Pair<Double, Game> {
            val game = game()
            val runner = game.players.first { it.role == Role.RUNNER }
            parkOthers(game, setOf(runner.id))
            teleport(runner, Vec2(-40.0, 0.0))
            if (withTurbo) {
                game.grantPowerUp(runner, PowerUpKind.TURBO)
            }
            val startX = runner.pos.x
            stepSeconds(
                game, 1.0,
                mapOf(runner.id to PlayerInput(move = Vec2(1.0, 0.0)))
            )
            return (runner.pos.x - startX) to game
        }
        val (normal, _) = runDistance(false)
        val (turbo, turboGame) = runDistance(true)
        assertTrue(
            "Turbo $turbo vs normal $normal",
            turbo > normal * 1.15
        )
        val runner = turboGame.players.first { it.role == Role.RUNNER }
        assertTrue(runner.turboLeft(turboGame.time) in 3.5..4.5)
        assertTrue(runner.isTurboActive(turboGame.time))
        stepSeconds(turboGame, 4.5)
        assertFalse(runner.isTurboActive(turboGame.time))
        assertEquals(0.0, runner.turboLeft(turboGame.time), 0.01)
    }

    @Test
    fun `Schild prallt Fang ab ohne Rollenwechsel`() {
        val game = game()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(catcher.id, runner.id))
        game.grantPowerUp(runner, PowerUpKind.SHIELD)
        assertTrue(runner.hasShield)
        // Schild hat keine Restzeit (erst beim Abprallen weg).
        val effect = runner.activePowerUps(game.time).single()
        assertEquals(PowerUpKind.SHIELD, effect.kind)
        assertNull(effect.remainingSeconds)
        teleport(catcher, Vec2(0.0, 0.0))
        teleport(runner, Vec2(6.0, 0.0))
        game.drainEvents()
        stepSeconds(game, 0.1)
        assertEquals(Role.CATCHER, catcher.role)
        assertEquals(Role.RUNNER, runner.role)
        assertFalse(runner.hasShield)
        assertTrue(runner.isImmune(game.time))
        assertEquals(0.0, catcher.score, 0.001)
        assertTrue(
            game.drainEvents().any {
                it is GameEvent.ShieldBlocked &&
                    it.attackerId == catcher.id &&
                    it.victimId == runner.id
            }
        )
        // Nach dem kurzen Schutz geht der Fang wieder.
        teleport(runner, Vec2(30.0, 0.0))
        stepSeconds(game, 2.0)
        teleport(runner, catcher.pos + Vec2(6.0, 0.0))
        stepSeconds(game, 0.1)
        assertEquals(Role.CATCHER, runner.role)
        assertEquals(Role.RUNNER, catcher.role)
    }

    @Test
    fun `Schild bleibt bei Immunitaet und blockt Bombe nicht`() {
        // Immunes Ziel: Schild wird nicht verbraucht.
        val game = game()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(catcher.id, runner.id))
        game.grantPowerUp(runner, PowerUpKind.SHIELD)
        runner.immuneUntil = game.time + 5.0
        teleport(catcher, Vec2(0.0, 0.0))
        teleport(runner, Vec2(6.0, 0.0))
        stepSeconds(game, 0.1)
        assertTrue(runner.hasShield)
        assertEquals(Role.RUNNER, runner.role)

        // Bombe ist kein Fang: Weitergabe geht, Schild bleibt.
        val bombGame = game(mode = BombMode(Random(5)))
        val carrier = bombGame.players.first { it.role == Role.BOMB }
        val target = bombGame.players.first { it.role == Role.RUNNER }
        parkOthers(bombGame, setOf(carrier.id, target.id))
        bombGame.grantPowerUp(target, PowerUpKind.SHIELD)
        teleport(carrier, Vec2(0.0, 0.0))
        teleport(target, Vec2(6.0, 0.0))
        stepSeconds(bombGame, 0.1)
        assertEquals(Role.BOMB, target.role)
        assertTrue(target.hasShield)
    }

    @Test
    fun `Schild prallt Infektion Versteinern und Kronenklau ab`() {
        listOf(InfectionMode(), FreezeMode()).forEach { mode ->
            val game = game(mode = mode)
            val catcher = game.players.first { it.role == Role.CATCHER }
            val runner = game.players.first { it.role == Role.RUNNER }
            parkOthers(game, setOf(catcher.id, runner.id))
            game.grantPowerUp(runner, PowerUpKind.SHIELD)
            teleport(catcher, Vec2(0.0, 0.0))
            teleport(runner, Vec2(6.0, 0.0))
            stepSeconds(game, 0.1)
            assertEquals(Role.RUNNER, runner.role)
            assertFalse(runner.hasShield)
            assertEquals(0.0, catcher.score, 0.001)
        }
        val crownGame = game(mode = CrownMode())
        val carrier = crownGame.players.first { it.role == Role.CROWN }
        val thief = crownGame.players.first { it.role == Role.RUNNER }
        parkOthers(crownGame, setOf(carrier.id, thief.id))
        crownGame.grantPowerUp(carrier, PowerUpKind.SHIELD)
        teleport(carrier, Vec2(0.0, 0.0))
        teleport(thief, Vec2(6.0, 0.0))
        stepSeconds(crownGame, 0.1)
        assertEquals(Role.CROWN, carrier.role)
        assertEquals(Role.RUNNER, thief.role)
        assertFalse(carrier.hasShield)
        assertEquals(0, thief.crownSteals)
        assertTrue(carrier.isImmune(crownGame.time))
    }

    @Test
    fun `Doppelpunkte verdoppeln Punkte und laufen ab`() {
        val game = game()
        val catcher = game.players.first { it.role == Role.CATCHER }
        val runner = game.players.first { it.role == Role.RUNNER }
        parkOthers(game, setOf(catcher.id, runner.id))
        // Sekundenpunkte doppelt.
        game.grantPowerUp(runner, PowerUpKind.DOUBLE_POINTS)
        teleport(runner, Vec2(30.0, 0.0))
        teleport(catcher, Vec2(-30.0, 0.0))
        stepSeconds(game, 1.0)
        assertEquals(2.0, runner.score, 0.05)
        assertTrue(runner.doublePointsLeft(game.time) in 8.5..9.5)
        // Fangpunkte doppelt (15 -> 30).
        game.grantPowerUp(catcher, PowerUpKind.DOUBLE_POINTS)
        teleport(runner, catcher.pos + Vec2(6.0, 0.0))
        stepSeconds(game, 0.1)
        assertTrue(catcher.score >= 30.0)
        // Exakt 30,2 statt knapp darunter: 30 Fangpunkte plus in
        // den 3 Schritten (0,1 s) als neuer Läufer doppelte
        // Sekundenpunkte (3 × 2/30 = 0,2).
        assertEquals(30.2, catcher.score, 0.001)
        // awardPoints direkt: doppelt, auf Freimal null.
        val other = game.players.first {
            it.id != catcher.id && it.id != runner.id
        }
        game.grantPowerUp(other, PowerUpKind.DOUBLE_POINTS)
        assertEquals(20.0, game.awardPoints(other, 10.0), 0.001)
        other.islandProtected = true
        assertEquals(0.0, game.awardPoints(other, 10.0), 0.001)
        other.islandProtected = false
        // Ablauf nach 10 s.
        stepSeconds(game, 10.5)
        assertFalse(other.isDoublePointsActive(game.time))
        assertEquals(10.0, game.awardPoints(other, 10.0), 0.001)
    }

    // ---------- Bots mit Modifiern ----------

    @Test
    fun `Bot flieht aufs Freimal und verlaesst es rechtzeitig`() {
        val game = game(
            modifiers = ModifierSettings(safeIsland = true)
        )
        val island = game.safeIsland!!
        val catcher = game.players.first { it.role == Role.CATCHER }
        val bot = game.players.first {
            it.role == Role.RUNNER && it.isBot
        }
        parkOthers(game, setOf(catcher.id, bot.id))
        val toCenter = (Vec2.ZERO - island.pos).normalized()
        // Bot zwischen Fänger und Insel, Gefahr nah.
        teleport(bot, island.pos + toCenter * 20.0)
        teleport(catcher, island.pos + toCenter * 34.0)
        val bots = BotController(Random(3))
        val move = bots.inputsFor(game, 1.0 / 30.0)[bot.id]!!.move
        val toIsland = (island.pos - bot.pos).normalized()
        assertTrue(
            "Bot läuft zur Insel: $move",
            move.x * toIsland.x + move.y * toIsland.y > 0.5
        )

        // Geschützt auf der Insel, Schutz fast um: rechtzeitig runter,
        // weg vom Fänger (über die Insel zur anderen Seite).
        teleport(bot, island.pos + toCenter * 5.0)
        stepSeconds(game, 0.1)
        assertTrue(bot.islandProtected)
        bot.islandProtectionUntil = game.time + 0.5
        teleport(catcher, island.pos + toCenter * (island.radius + 10.0))
        val leaveMove = BotController(Random(4))
            .inputsFor(game, 1.0 / 30.0)[bot.id]!!.move
        val awayFromCatcher = (bot.pos - catcher.pos).normalized()
        assertTrue(
            "Bot verlässt Insel weg vom Fänger: $leaveMove",
            leaveMove.x * awayFromCatcher.x +
                leaveMove.y * awayFromCatcher.y > 0.5
        )
    }

    @Test
    fun `Bot bleibt geschuetzt auf Insel solange Gefahr nah ist`() {
        val game = game(
            modifiers = ModifierSettings(safeIsland = true)
        )
        val island = game.safeIsland!!
        val catcher = game.players.first { it.role == Role.CATCHER }
        val bot = game.players.first {
            it.role == Role.RUNNER && it.isBot
        }
        parkOthers(game, setOf(catcher.id, bot.id))
        teleport(bot, island.pos)
        stepSeconds(game, 0.1)
        assertTrue(bot.islandProtected)
        val toCenter = (Vec2.ZERO - island.pos).normalized()
        teleport(catcher, island.pos + toCenter * (island.radius + 8.0))
        val move = BotController(Random(3))
            .inputsFor(game, 1.0 / 30.0)[bot.id]!!.move
        assertTrue("Bot zappelt nicht: $move", move.length < 0.4)
    }

    @Test
    fun `Bot sammelt nahes Powerup aber nicht in akuter Flucht`() {
        val game = game(
            modifiers = ModifierSettings(powerUps = true),
            seed = 11
        )
        parkOthers(game, emptySet())
        stepSeconds(game, 15.5)
        val star = game.powerUp!!
        val catcher = game.players.first { it.role == Role.CATCHER }
        val bot = game.players.first {
            it.role == Role.RUNNER && it.isBot
        }
        // Bot 20 Einheiten vom Sternchen, Fänger weit weg.
        val offset = if (star.pos.length > 20.0) {
            (Vec2.ZERO - star.pos).normalized()
        } else {
            Vec2(1.0, 0.0)
        }
        teleport(bot, star.pos + offset * 20.0)
        teleport(
            catcher,
            bot.pos.normalized() * -game.fieldRadius * 0.85
        )
        parkOthers(game, setOf(catcher.id, bot.id))
        val move = BotController(Random(3))
            .inputsFor(game, 1.0 / 30.0)[bot.id]!!.move
        val toStar = (star.pos - bot.pos).normalized()
        assertTrue(
            "Bot läuft zum Sternchen: $move",
            move.x * toStar.x + move.y * toStar.y > 0.5
        )
        // Akute Flucht: Fänger direkt daneben -> nicht zum Stern.
        teleport(catcher, bot.pos + toStar * 10.0)
        val fleeMove = BotController(Random(3))
            .inputsFor(game, 1.0 / 30.0)[bot.id]!!.move
        assertTrue(
            "Bot flieht statt Sternchen: $fleeMove",
            fleeMove.x * toStar.x + fleeMove.y * toStar.y < 0.5
        )
    }

    @Test
    fun `Alle Modifier mit allen Modi Bot Simulation bleibt gueltig`() {
        GameModeType.playableModes.forEach { modeType ->
            val game = game(
                // Bomben-Zündschnur seeden: ungesät entschied
                // sie zufällig über Punkte/Letzten-Cheat und
                // machte den Lauf flaky (CI v0.19.6).
                mode = modeType.create(Random(29)),
                count = 8,
                modifiers = ModifierSettings.ALL,
                seed = 13,
                bots = true
            )
            assertNotNull(game.safeIsland)
            assertTrue(game.obstacles.isNotEmpty())
            val bots = BotController(Random(17))
            repeat(600) { // 20 s
                game.step(
                    1.0 / 30.0,
                    bots.inputsFor(game, 1.0 / 30.0)
                )
                game.players.forEach { player ->
                    assertTrue(player.pos.x.isFinite())
                    assertTrue(player.pos.y.isFinite())
                    // Randabstand = echte Figurengröße:
                    // Mini-Letzten-Cheat klemmt mit halbem
                    // Radius an den Rand, Riese mit doppeltem.
                    assertTrue(
                        "$modeType ${player.name} ${player.pos} " +
                            "Cheats ${game.activeCheats(player)}",
                        ArenaShape.contains(
                            player.pos, game.fieldRadius,
                            Balance.PLAYER_RADIUS *
                                CheatLogic.sizeFactor(
                                    game.activeCheats(player)
                                )
                        )
                    )
                    game.obstacles.forEach { obstacle ->
                        assertTrue(
                            player.pos.distanceTo(obstacle.pos) >=
                                obstacle.radius +
                                Balance.PLAYER_RADIUS - 0.05
                        )
                    }
                }
            }
            assertTrue(game.players.any { it.score > 0.0 })
            assertTrue(abs(game.fieldRadius - game.baseFieldRadius) < 0.01)
        }
    }

    // ---------- Sounds/Haptik-Definitionen ----------

    @Test
    fun `Modifier Sounds und Haptik definiert`() {
        listOf(
            SoundId.POWERUP_TURBO, SoundId.POWERUP_SHIELD,
            SoundId.POWERUP_DOUBLE, SoundId.SHIELD_BLOCK,
            SoundId.SAFE_ISLAND, SoundId.SAFE_ISLAND_END,
            SoundId.FIELD_SHRINK
        ).forEach { id ->
            assertTrue(EVENT_SOUNDS.containsKey(id))
            assertTrue(eventSound(id).notes.isNotEmpty())
        }
        assertEquals(
            SoundId.POWERUP_TURBO,
            powerUpSoundId(PowerUpKind.TURBO)
        )
        assertEquals(
            SoundId.POWERUP_SHIELD,
            powerUpSoundId(PowerUpKind.SHIELD)
        )
        assertEquals(
            SoundId.POWERUP_DOUBLE,
            powerUpSoundId(PowerUpKind.DOUBLE_POINTS)
        )
        assertTrue(Haptics.ALL.contains(Haptics.POWERUP))
        assertTrue(Haptics.ALL.contains(Haptics.SHIELD_BLOCK))
        assertTrue(Haptics.ALL.contains(Haptics.SAFE_ISLAND))
    }
}
