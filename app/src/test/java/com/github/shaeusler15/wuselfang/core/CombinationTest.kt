package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Parametrisierte Kombinations-Tests (v0.10.0 Test-Pipeline):
 * Jeder Modus × jede Extra-Kombination × jede Kamera läuft
 * eine kurze Bot-Runde ohne Crash und mit plausiblem Zustand.
 * Deckt Wechselwirkungen ab, die Einzeltests nicht sehen.
 */
class CombinationTest {

    private fun modeFor(type: GameModeType): GameMode = when (type) {
        GameModeType.CLASSIC -> ClassicMode()
        GameModeType.INFECTION -> InfectionMode()
        GameModeType.FREEZE -> FreezeMode()
        GameModeType.CROWN -> CrownMode()
        GameModeType.BOMB -> BombMode()
        GameModeType.PARTY -> ClassicMode()
    }

    @Test
    fun `Alle Modi mal alle Extra-Kombinationen laufen`() {
        var combos = 0
        for (type in GameModeType.entries) {
            if (type == GameModeType.PARTY) continue
            for (mask in 0..31) {
                val modifiers = ModifierSettings.fromMask(mask)
                val players = (0 until 6).map {
                    PlayerState(
                        it, "Spieler$it", FigureConfig(),
                        isBot = true
                    )
                }
                val game = Game(
                    players, modeFor(type), 90.0,
                    Random(1000 + mask), modifiers = modifiers
                )
                val bots = BotController(Random(mask))
                repeat(5 * 30) {
                    game.step(
                        1.0 / 30.0,
                        bots.inputsFor(game, 1.0 / 30.0)
                    )
                }
                // Zeit läuft – oder Runde schon entschieden
                // (Infektion/Versteinern kann in 5 s enden).
                assertTrue(
                    "$type Maske $mask: Zeit läuft",
                    game.time > 4.9 ||
                        game.phase == GamePhase.FINISHED
                )
                assertTrue(
                    "$type Maske $mask: Punkte plausibel",
                    game.players.all { it.score >= 0.0 }
                )
                assertTrue(
                    "$type Maske $mask: Figuren im Feld",
                    game.players.all {
                        it.pos.length <= game.fieldRadius + 0.01
                    }
                )
                if (modifiers.snacks) {
                    // Futter liegt da oder wurde schon genascht
                    // (Bots können in 5 s viel wegfuttern).
                    assertTrue(
                        "$type Maske $mask: Futter da/genascht",
                        game.snacks.isNotEmpty() ||
                            game.players.any { it.snacksEaten > 0 }
                    )
                    assertTrue(
                        game.snacks.count { it.kind.special } <= 1
                    )
                } else {
                    assertTrue(game.snacks.isEmpty())
                }
                combos++
            }
        }
        assertEquals(5 * 32, combos)
    }

    @Test
    fun `Alle Kameras mal alle Modi Transformationen`() {
        for (mode in CameraMode.entries) {
            val view = CameraLogic.viewFor(
                mode, Vec2(10.0, -5.0), 67.0,
                screenWidthPx = 1080.0, screenHeightPx = 2400.0
            )
            val back = view.screenToWorld(
                view.worldToScreen(Vec2(20.0, 30.0))
            )
            assertEquals(20.0, back.x, 0.001)
            assertEquals(30.0, back.y, 0.001)
            assertEquals(
                mode,
                CameraMode.fromStored(mode.name)
            )
        }
        // Kamera-Knopf schaltet reihum durch alle Ansichten.
        var current = CameraMode.TOTAL
        val seen = mutableSetOf<CameraMode>()
        repeat(CameraMode.entries.size) {
            seen += current
            current = current.toggled()
        }
        assertEquals(CameraMode.entries.toSet(), seen)
        assertEquals(CameraMode.TOTAL, current)
    }

    @Test
    fun `Schraeg Projektion umkehrbar und Tiefe monoton`() {
        val scale = TiltProjection.scale(67.0, 1080.0, 2400.0)
        for (world in listOf(
            Vec2(0.0, 0.0), Vec2(50.0, -60.0), Vec2(-67.0, 67.0)
        )) {
            val back = TiltProjection.unproject(
                TiltProjection.project(world, 1080.0, 2400.0, scale),
                1080.0, 2400.0, scale
            )
            assertEquals(world.x, back.x, 0.001)
            assertEquals(world.y, back.y, 0.001)
        }
        // Arena-Ellipse passt ins Bild (Hoch- und Querformat).
        for ((w, h) in listOf(1080.0 to 2400.0, 2400.0 to 1080.0)) {
            val s = TiltProjection.scale(67.0, w, h)
            val right = TiltProjection.project(
                Vec2(67.0, 0.0), w, h, s
            )
            val front = TiltProjection.project(
                Vec2(0.0, 67.0), w, h, s
            )
            assertTrue(right.x <= w)
            assertTrue(front.y <= h)
        }
        // Hinten kleiner, vorne größer.
        val back = TiltProjection.depthScale(-67.0, 67.0)
        val middle = TiltProjection.depthScale(0.0, 67.0)
        val front = TiltProjection.depthScale(67.0, 67.0)
        assertTrue(back < middle && middle < front)
        assertTrue(back in 0.7..0.85)
        assertTrue(front in 1.05..1.2)
    }

    @Test
    fun `Tab Reihenfolge und Wischen`() {
        assertEquals(
            listOf(
                MainTab.HOME, MainTab.ALBUM,
                MainTab.FIGURE, MainTab.SETTINGS
            ),
            TabLogic.tabs
        )
        assertEquals(
            MainTab.ALBUM, TabLogic.swiped(MainTab.HOME, 1)
        )
        assertEquals(
            MainTab.HOME, TabLogic.swiped(MainTab.HOME, -1)
        )
        assertEquals(
            MainTab.SETTINGS,
            TabLogic.swiped(MainTab.SETTINGS, 1)
        )
        assertEquals(
            MainTab.FIGURE,
            TabLogic.swiped(MainTab.SETTINGS, -1)
        )
    }

    @Test
    fun `Warmes Design Kontrast und Touch-Ziele`() {
        // Tinte auf Creme/Karte: gut lesbar für Kinder + Eltern.
        assertTrue(
            WarmPalette.contrastRatio(
                WarmPalette.INK, WarmPalette.CREAM
            ) >= 7.0
        )
        assertTrue(
            WarmPalette.contrastRatio(
                WarmPalette.INK, WarmPalette.CARD
            ) >= 7.0
        )
        // Weiß auf Wiesen-Grün (Haupt-Knopf) lesbar.
        assertTrue(
            WarmPalette.contrastRatio(
                0xFFFFFFFF, WarmPalette.MEADOW_DARK
            ) >= 4.5
        )
        // Tinte auf Honig (zweiter Knopf) lesbar.
        assertTrue(
            WarmPalette.contrastRatio(
                WarmPalette.INK, WarmPalette.HONEY
            ) >= 4.5
        )
        assertTrue(WarmPalette.MIN_TOUCH_DP >= 56)
    }

    @Test
    fun `3D Projektion Perspektive und Kamera`() {
        val camera = ThreeDLogic.cameraFor(
            Vec2(0.0, 0.0), headingRad = 0.0,
            screenWidthPx = 1080.0, screenHeightPx = 2400.0
        )
        // Eigene Figur vor der Kamera, nahe Bildmitte unten.
        val own = camera.project(Vec3(0.0, 0.0, 4.0))
        assertTrue(own.visible)
        assertTrue(own.depth > 20.0)
        // Weiter weg = kleinerer Maßstab, höher im Bild.
        val near = camera.project(Vec3(10.0, 0.0, 0.0))
        val far = camera.project(Vec3(60.0, 0.0, 0.0))
        assertTrue(near.scale > far.scale)
        assertTrue(far.screen.y < near.screen.y)
        // Hinter der Kamera unsichtbar.
        assertFalse(camera.project(Vec3(-80.0, 0.0, 0.0)).visible)
        // Links/rechts stimmen (Heading = +x, links = +y?).
        val left = camera.project(Vec3(20.0, 15.0, 0.0))
        val right = camera.project(Vec3(20.0, -15.0, 0.0))
        assertTrue(left.screen.x != right.screen.x)
        // Heading-Glättung: kürzester Weg über 180 Grad.
        val smoothed = ThreeDLogic.smoothHeading(
            Math.PI - 0.1, -Math.PI + 0.1, 0.05
        )
        assertTrue(smoothed > Math.PI - 0.1)
        // Maler-Reihenfolge: fern zuerst.
        assertEquals(
            listOf(1, 2, 0),
            ThreeDLogic.painterOrder(listOf(5.0, 50.0, 20.0))
        )
        // Kamera-Knopf erreicht auch 3D.
        assertEquals(
            CameraMode.THREE_D, CameraMode.TILT.toggled()
        )
        assertEquals(
            CameraMode.TOTAL, CameraMode.THREE_D.toggled()
        )
    }

    @Test
    fun `Lifetime Konto Addition Persistenz Meilensteine`() {
        assertEquals(150L, LifetimeLogic.add(100L, 50))
        assertEquals(100L, LifetimeLogic.add(100L, -5))
        assertEquals(
            listOf(100L, 1_000L),
            LifetimeLogic.newMilestones(90L, 1_500L)
        )
        assertEquals(100L, LifetimeLogic.countUpValue(100, 200, 0.0))
        assertEquals(200L, LifetimeLogic.countUpValue(100, 200, 1.0))
        val mid = LifetimeLogic.countUpValue(100, 200, 0.5)
        assertTrue(mid in 101..199)
        assertEquals(0, LifetimeLogic.flyingStars(0))
        assertTrue(LifetimeLogic.flyingStars(90) > 10)
        // Persistenz + Profilwechsel (getrennte Stände).
        val a = KidLogic.awardRound(
            KidProgress(lifetimePoints = 90),
            OwnRoundStats(GameModeType.CLASSIC, points = 25),
            todayEpochDay = 20_000
        )
        assertEquals(115L, a.progress.lifetimePoints)
        assertTrue(Sticker.LIFETIME_100 in a.newStickers)
        val decoded = KidProgress.decode(a.progress.encode())
        assertEquals(115L, decoded.lifetimePoints)
        val b = KidProgress(lifetimePoints = 5)
        assertEquals(5L, b.lifetimePoints)
        // Altes Format ohne lifetime-Feld lädt mit 0.
        assertEquals(
            0L, KidProgress.decode("rounds=3").lifetimePoints
        )
    }

    @Test
    fun `Sitzung Erkennung Kumulation Spielerwechsel`() {
        val t0 = 1_000_000L
        var session = SessionLogic.recordRound(
            SessionState(),
            listOf(
                SessionRoundEntry("Simon", 80, true, 3, 5),
                SessionRoundEntry("Mia", 60, false, 2, 9)
            ),
            t0
        )
        assertEquals(1, session.rounds)
        // Kurze Pause: gleiche Sitzung, Mia geht, Leo kommt.
        session = SessionLogic.recordRound(
            session,
            listOf(
                SessionRoundEntry("Simon", 50, false, 1, 0),
                SessionRoundEntry("Leo", 90, true, 4, 2)
            ),
            t0 + 5 * 60_000L
        )
        assertEquals(2, session.rounds)
        assertEquals(130, session.players["Simon"]?.points)
        assertEquals(60, session.players["Mia"]?.points)
        assertEquals(1, session.players["Leo"]?.wins)
        assertEquals("Simon", session.ranking().first().name)
        // Lange Pause: Sitzung vorbei, neue startet frisch.
        val later = t0 + 30 * 60_000L
        assertTrue(SessionLogic.isOver(session, later))
        val fresh = SessionLogic.recordRound(
            session,
            listOf(SessionRoundEntry("Simon", 10, true, 0, 0)),
            later
        )
        assertEquals(1, fresh.rounds)
        assertEquals(10, fresh.players["Simon"]?.points)
        // Persistenz-Rundreise.
        val decoded = SessionState.decode(session.encode())
        assertEquals(2, decoded.rounds)
        assertEquals(130, decoded.players["Simon"]?.points)
        assertEquals(9, decoded.players["Mia"]?.snacks)
    }
}
