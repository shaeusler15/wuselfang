package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.ClassicMode
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GamePhase
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.PlayerState
import com.github.shaeusler15.wuselfang.core.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ProtocolTest {

    private val figure = FigureConfig(
        bodyColorArgb = 0xFF6EC6E8,
        bodyShape = BodyShape.PEAR,
        ears = Ears.HORNS,
        eyes = Eyes.STARS,
        mouth = Mouth.GRIN,
        accessories = setOf(Accessory.PARTY_HAT, Accessory.GLASSES, Accessory.BOW)
    )

    @Test
    fun `Hello Roundtrip mit Sonderzeichen im Namen`() {
        val original = Protocol.Message.Hello("S|m;on, der Wüsel 🐾\n", figure)
        val decoded = Protocol.decode(Protocol.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun `Input Roundtrip`() {
        val original = Protocol.Message.Input(0.5, -0.75, dash = true)
        val decoded = Protocol.decode(Protocol.encode(original)) as Protocol.Message.Input
        assertEquals(0.5, decoded.x, 0.001)
        assertEquals(-0.75, decoded.y, 0.001)
        assertTrue(decoded.dash)
    }

    @Test
    fun `Lobby Roundtrip mit Spielern Bots und Host`() {
        val original = Protocol.Message.Lobby(
            roundSeconds = 120,
            botCount = 4,
            botSkill = BotSkill.TURBO,
            players = listOf(
                Protocol.NetPlayer(0, "Simon", figure, isBot = false, isHost = true),
                Protocol.NetPlayer(1, "Änna|;,,", FigureConfig(), isBot = false, isHost = false),
                Protocol.NetPlayer(1000, "Mimi", FigureConfig(), isBot = true, isHost = false)
            )
        )
        assertEquals(original, Protocol.decode(Protocol.encode(original)))
    }

    @Test
    fun `Snapshot Roundtrip`() {
        val original = Protocol.Message.Snap(
            Protocol.Snapshot(
                time = 12.345,
                timeLeft = 77.655,
                fieldRadius = 67.5,
                players = listOf(
                    Protocol.SnapPlayer(
                        id = 0, x = -10.25, y = 3.5, vx = 20.0, vy = -5.0,
                        role = Role.CATCHER, score = 42.0,
                        immune = false, slowed = true, dashReadyIn = 2.5
                    ),
                    Protocol.SnapPlayer(
                        id = 1001, x = 0.0, y = 0.0, vx = 0.0, vy = 0.0,
                        role = Role.RUNNER, score = 12.0,
                        immune = true, slowed = false, dashReadyIn = 0.0
                    )
                )
            )
        )
        val decoded = Protocol.decode(Protocol.encode(original)) as Protocol.Message.Snap
        assertEquals(original.snapshot.players.size, decoded.snapshot.players.size)
        val first = decoded.snapshot.players[0]
        assertEquals(Role.CATCHER, first.role)
        assertEquals(-10.25, first.x, 0.001)
        assertTrue(first.slowed)
        assertEquals(2.5, first.dashReadyIn, 0.001)
        assertTrue(decoded.snapshot.players[1].immune)
    }

    @Test
    fun `Welcome Start End Event Roundtrip`() {
        assertEquals(
            Protocol.Message.Welcome(3, "042"),
            Protocol.decode(Protocol.encode(Protocol.Message.Welcome(3, "042")))
        )
        val start = Protocol.decode(
            Protocol.encode(Protocol.Message.Start(90, 55.0))
        ) as Protocol.Message.Start
        assertEquals(90, start.roundSeconds)
        assertEquals(55.0, start.fieldRadius, 0.001)

        val end = Protocol.decode(
            Protocol.encode(
                Protocol.Message.End(
                    listOf(Protocol.RankEntry(1, 99.0), Protocol.RankEntry(0, 50.0))
                )
            )
        ) as Protocol.Message.End
        assertEquals(1, end.ranking[0].id)
        assertEquals(99.0, end.ranking[0].score, 0.001)

        assertEquals(
            Protocol.Message.Caught(0, 2),
            Protocol.decode(Protocol.encode(Protocol.Message.Caught(0, 2)))
        )
        // Versteinern-Flag (v0.18.4) + alter Host ohne Flag.
        assertEquals(
            Protocol.Message.Caught(0, 2, frozen = true),
            Protocol.decode(
                Protocol.encode(
                    Protocol.Message.Caught(0, 2, frozen = true)
                )
            )
        )
        assertEquals(
            Protocol.Message.Caught(0, 2, frozen = false),
            Protocol.decode("EVENT|CAUGHT|0|2")
        )
        assertEquals(
            Protocol.Message.Error("Spiel ist voll!"),
            Protocol.decode(Protocol.encode(Protocol.Message.Error("Spiel ist voll!")))
        )
        assertEquals(Protocol.Message.Bye, Protocol.decode("BYE"))
        assertEquals(Protocol.Message.HostBye, Protocol.decode("HOSTBYE"))
        assertEquals(Protocol.Message.ToLobby, Protocol.decode("TOLOBBY"))
    }

    @Test
    fun `Kaputte Zeilen geben null statt Absturz`() {
        assertNull(Protocol.decode(""))
        assertNull(Protocol.decode("QUATSCH|1|2"))
        assertNull(Protocol.decode("INPUT|abc|def|1"))
        assertNull(Protocol.decode("HELLO|99|xxx|yyy"))
        assertNull(Protocol.decode("SNAP|1|2"))
        assertNull(Protocol.decode("LOBBY|90|4|kaputt"))
    }

    @Test
    fun `Raumcode und IP-Eingabe`() {
        assertEquals("042", NetUtil.roomCodeForIp("192.168.1.42"))
        assertEquals("001", NetUtil.roomCodeForIp("192.168.43.1"))
        assertEquals(
            "192.168.1.42" to Protocol.PORT,
            NetUtil.parseHostInput("192.168.1.42", "192.168.1.7")
        )
        assertEquals(
            "192.168.1.42" to Protocol.PORT,
            NetUtil.parseHostInput("042", "192.168.1.7")
        )
        assertEquals(
            "192.168.43.1" to Protocol.PORT,
            NetUtil.parseHostInput("1", "192.168.43.55")
        )
        assertNull(NetUtil.parseHostInput("999.1.1.1", "192.168.1.7"))
        assertNull(NetUtil.parseHostInput("hallo", "192.168.1.7"))
        assertNull(NetUtil.parseHostInput("042", null))
    }

    @Test
    fun `Spaeteinsteiger spawnt immun mit Median-Punkten`() {
        val players = (0 until 4).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }
        val game = Game(players, ClassicMode(), 90.0, Random(7))
        game.players.forEachIndexed { index, player -> player.score = index * 10.0 }

        val late = PlayerState(9, "Spät", FigureConfig(), isBot = false)
        game.addPlayerLate(late, Random(3))

        assertEquals(5, game.players.size)
        assertEquals(Role.RUNNER, late.role)
        assertTrue(late.isImmune(game.time))
        assertEquals(20.0, late.score, 0.001)
        assertTrue(late.pos.length > game.fieldRadius * 0.5)
    }

    @Test
    fun `Faenger geht Rolle wird neu vergeben`() {
        val players = (0 until 4).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }
        val game = Game(players, ClassicMode(), 90.0, Random(7))
        val catcher = game.players.first { it.role == Role.CATCHER }

        game.removePlayer(catcher.id, Random(3))

        assertEquals(3, game.players.size)
        assertEquals(1, game.players.count { it.role == Role.CATCHER })
        assertEquals(GamePhase.RUNNING, game.phase)
    }

    @Test
    fun `Zu wenige Spieler beenden die Runde erst nach Gnadenfrist`() {
        val players = (0 until 2).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }
        val game = Game(players, ClassicMode(), 90.0, Random(7))
        game.removePlayer(1, Random(3))
        // v0.12.1: Reconnect-Gnadenfrist statt Sofort-Ende.
        assertEquals(GamePhase.RUNNING, game.phase)
        repeat(30 * 13) { game.step(1.0 / 30.0, emptyMap()) }
        assertEquals(GamePhase.FINISHED, game.phase)
    }

    @Test
    fun `Lobby von altem Host ohne Bot-Staerke faellt auf Flott zurueck`() {
        // Altes Format: LOBBY|Dauer|Bots|Spieler (kein Stärken-Feld).
        val oldLine = "LOBBY|90|4|0," +
            java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("Simon".toByteArray(Charsets.UTF_8)) +
            ",${figure.bodyColorArgb}.${figure.bodyShape.ordinal}." +
            "${figure.ears.ordinal}.${figure.eyes.ordinal}." +
            "${figure.mouth.ordinal}.${Accessory.PARTY_HAT.ordinal},0,1"
        val decoded = Protocol.decode(oldLine) as Protocol.Message.Lobby
        assertEquals(90, decoded.roundSeconds)
        assertEquals(4, decoded.botCount)
        assertEquals(BotSkill.FLOTT, decoded.botSkill)
        assertEquals(1, decoded.players.size)
        assertEquals("Simon", decoded.players[0].name)
        // Altes Format mit einem Accessoire wird zur Einermenge.
        assertEquals(
            setOf(Accessory.PARTY_HAT),
            decoded.players[0].figure.accessories
        )
    }

    @Test
    fun `Lobby mit kaputter Bot-Staerke crasht nicht`() {
        val decoded = Protocol.decode("LOBBY|90|2||99|99")
            as Protocol.Message.Lobby
        assertEquals(BotSkill.FLOTT, decoded.botSkill)
        assertEquals(GameModeType.CLASSIC, decoded.mode)
    }

    @Test
    fun `Figur mit mehreren Accessoires Roundtrip`() {
        val decoded = Protocol.decodeFigure(Protocol.encodeFigure(figure))
        assertEquals(figure, decoded)
        assertEquals(3, decoded!!.accessories.size)
    }

    @Test
    fun `Figur ohne Accessoires Roundtrip`() {
        val plain = figure.copy(accessories = emptySet())
        assertEquals(plain, Protocol.decodeFigure(Protocol.encodeFigure(plain)))
    }

    @Test
    fun `Kaputte Accessoire-Werte werden ignoriert`() {
        // Partyhut (5), Muell, unbekannt (99), Schleife (1) doppelt, Keins (0).
        val text = "${figure.bodyColorArgb}.${figure.bodyShape.ordinal}." +
            "${figure.ears.ordinal}.${figure.eyes.ordinal}." +
            "${figure.mouth.ordinal}.5.x.99.1.1.0"
        val decoded = Protocol.decodeFigure(text)
        assertEquals(
            setOf(Accessory.PARTY_HAT, Accessory.BOW),
            decoded!!.accessories
        )
    }

    @Test
    fun `Hello und Lobby uebertragen Fang-Effekt und Modus`() {
        val effect = CatchEffect(10) // 😍 Verliebte Umarmung
        val hello = Protocol.Message.Hello("Simon", figure, effect)
        assertEquals(hello, Protocol.decode(Protocol.encode(hello)))

        val lobby = Protocol.Message.Lobby(
            roundSeconds = 60,
            botCount = 2,
            botSkill = BotSkill.TURBO,
            mode = GameModeType.FREEZE,
            players = listOf(
                Protocol.NetPlayer(
                    0, "Simon", figure, isBot = false, isHost = true,
                    catchEffect = CatchEffect(11) // 💣
                )
            )
        )
        assertEquals(lobby, Protocol.decode(Protocol.encode(lobby)))
    }

    @Test
    fun `Start End und Freed mit Modus und Endgrund Roundtrip`() {
        val start = Protocol.Message.Start(60, 55.0, GameModeType.INFECTION)
        assertEquals(start, Protocol.decode(Protocol.encode(start)))

        val end = Protocol.Message.End(
            listOf(Protocol.RankEntry(1, 99.0)),
            EndReason.ALL_FROZEN,
            GameModeType.FREEZE
        )
        assertEquals(end, Protocol.decode(Protocol.encode(end)))

        assertEquals(
            Protocol.Message.Freed(2, 5),
            Protocol.decode(Protocol.encode(Protocol.Message.Freed(2, 5)))
        )
    }

    @Test
    fun `Alte Formate ohne Effekt Modus und Endgrund bleiben lesbar`() {
        // HELLO ohne Effekt-Feld (alter Client).
        val name64 = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("Simon".toByteArray(Charsets.UTF_8))
        val hello = Protocol.decode(
            "HELLO|1|$name64|${Protocol.encodeFigure(figure)}"
        ) as Protocol.Message.Hello
        assertEquals(CatchEffect(), hello.catchEffect)

        // START/END ohne Zusatzfelder (alter Host).
        val start = Protocol.decode("START|90|55.000")
            as Protocol.Message.Start
        assertEquals(GameModeType.CLASSIC, start.mode)
        val end = Protocol.decode("END|0,42.000") as Protocol.Message.End
        assertEquals(EndReason.TIME_UP, end.endReason)
        assertEquals(GameModeType.CLASSIC, end.mode)

        // Kaputter Effekt fällt auf Standard zurück.
        assertEquals(CatchEffect(), Protocol.decodeEffect("x.y"))
        assertEquals(CatchEffect(), Protocol.decodeEffect(null))
        assertEquals(
            CatchEffect(11),
            Protocol.decodeEffect("11.1")
        )
    }

    @Test
    fun `Snapshot uebertraegt Versteinert-Zustand`() {
        val snapshot = Protocol.Snapshot(
            time = 10.0, timeLeft = 80.0, fieldRadius = 55.0,
            players = listOf(
                Protocol.SnapPlayer(
                    id = 1, x = 1.0, y = 2.0, vx = 0.0, vy = 0.0,
                    role = Role.FROZEN, score = 12.0,
                    immune = false, slowed = false, dashReadyIn = 0.0
                )
            )
        )
        val decoded = Protocol.decode(
            Protocol.encode(Protocol.Message.Snap(snapshot))
        ) as Protocol.Message.Snap
        assertEquals(Role.FROZEN, decoded.snapshot.players[0].role)
    }

    @Test
    fun `Fehlendes Accessoire-Feld bedeutet keine Accessoires`() {
        val text = "${figure.bodyColorArgb}.${figure.bodyShape.ordinal}." +
            "${figure.ears.ordinal}.${figure.eyes.ordinal}." +
            "${figure.mouth.ordinal}"
        val decoded = Protocol.decodeFigure(text)
        assertEquals(emptySet<Accessory>(), decoded!!.accessories)
    }

    @Test
    fun `Krone Bombe Explosion Events Roundtrip und unbekannte ignoriert`() {
        assertEquals(
            Protocol.Message.CrownStolen(2, 5),
            Protocol.decode(Protocol.encode(Protocol.Message.CrownStolen(2, 5)))
        )
        assertEquals(
            Protocol.Message.BombPassed(3, 4),
            Protocol.decode(Protocol.encode(Protocol.Message.BombPassed(3, 4)))
        )
        assertEquals(
            Protocol.Message.BombExploded(7),
            Protocol.decode(Protocol.encode(Protocol.Message.BombExploded(7)))
        )
        // Unbekannte Event-Art (neuerer Host) wird ignoriert.
        assertNull(Protocol.decode("EVENT|FUTURE|1|2"))
    }

    @Test
    fun `Party Felder in Lobby Start und End Roundtrip`() {
        val lobby = Protocol.Message.Lobby(
            roundSeconds = 90,
            botCount = 2,
            players = emptyList(),
            botSkill = BotSkill.FLOTT,
            mode = GameModeType.PARTY,
            partyRound = 3,
            roundMode = GameModeType.CROWN
        )
        assertEquals(lobby, Protocol.decode(Protocol.encode(lobby)))

        val start = Protocol.Message.Start(
            roundSeconds = 90,
            fieldRadius = 55.0,
            mode = GameModeType.BOMB,
            partyRound = 3,
            selectedMode = GameModeType.PARTY
        )
        assertEquals(start, Protocol.decode(Protocol.encode(start)))

        val end = Protocol.Message.End(
            ranking = listOf(
                Protocol.RankEntry(
                    1, 99.0, crownSeconds = 12.5,
                    crownSteals = 3, freezes = 4
                ),
                Protocol.RankEntry(0, 50.0)
            ),
            endReason = EndReason.TIME_UP,
            mode = GameModeType.CROWN,
            totalRanking = listOf(
                Protocol.RankEntry(0, 200.0),
                Protocol.RankEntry(1, 180.0)
            ),
            partyRound = 3,
            nextMode = GameModeType.BOMB
        )
        assertEquals(end, Protocol.decode(Protocol.encode(end)))
    }

    @Test
    fun `Snapshot uebertraegt Krone Bombe und Dringlichkeit`() {
        val snapshot = Protocol.Snapshot(
            time = 10.0, timeLeft = 80.0, fieldRadius = 55.0,
            players = listOf(
                Protocol.SnapPlayer(
                    id = 1, x = 1.0, y = 2.0, vx = 0.0, vy = 0.0,
                    role = Role.CROWN, score = 12.0,
                    immune = true, slowed = false, dashReadyIn = 0.0
                ),
                Protocol.SnapPlayer(
                    id = 2, x = 3.0, y = 4.0, vx = 0.0, vy = 0.0,
                    role = Role.BOMB, score = 5.0,
                    immune = false, slowed = false, dashReadyIn = 1.0,
                    bombUrgency = 0.75
                )
            )
        )
        val decoded = Protocol.decode(
            Protocol.encode(Protocol.Message.Snap(snapshot))
        ) as Protocol.Message.Snap
        assertEquals(Role.CROWN, decoded.snapshot.players[0].role)
        assertEquals(Role.BOMB, decoded.snapshot.players[1].role)
        assertEquals(0.75, decoded.snapshot.players[1].bombUrgency, 0.001)

        // Alter Snapshot ohne Dringlichkeits-Feld bleibt lesbar.
        val old = Protocol.decode(
            "SNAP|1.000|89.000|55.000|1,0.000,0.000,0.000,0.000,0,0.000,0,0,0.000"
        ) as Protocol.Message.Snap
        assertEquals(0.0, old.snapshot.players[0].bombUrgency, 0.001)
    }

    @Test
    fun `Alte Lobby Start End ohne Party Felder bleiben lesbar`() {
        val lobby = Protocol.decode("LOBBY|90|2||1|0")
            as Protocol.Message.Lobby
        assertEquals(0, lobby.partyRound)
        assertEquals(GameModeType.CLASSIC, lobby.roundMode)

        val start = Protocol.decode("START|90|55.000|3")
            as Protocol.Message.Start
        assertEquals(GameModeType.CROWN, start.mode)
        assertEquals(0, start.partyRound)
        assertEquals(GameModeType.CROWN, start.selectedMode)

        val end = Protocol.decode("END|0,42.000;1,10.000|0|4")
            as Protocol.Message.End
        assertEquals(GameModeType.BOMB, end.mode)
        assertTrue(end.totalRanking.isEmpty())
        assertEquals(0, end.partyRound)
        assertNull(end.nextMode)
        // Alte Ranking-Einträge ohne Kronen-Statistik.
        assertEquals(0.0, end.ranking[0].crownSeconds, 0.001)
        assertEquals(0, end.ranking[0].crownSteals)
        // Alter Host ohne Versteinern-Zähler: 0.
        assertEquals(0, end.ranking[0].freezes)
    }

    @Test
    fun `Start Countdown Roundtrip und alte Formate`() {
        val start = Protocol.Message.Start(
            90, 55.0, GameModeType.CLASSIC,
            countdownSeconds = 3.0
        )
        val decoded = Protocol.decode(Protocol.encode(start))
            as Protocol.Message.Start
        assertEquals(3.0, decoded.countdownSeconds, 0.001)

        // Alter Host ohne Countdown-Feld: sofortiger Start.
        val old = Protocol.decode("START|90|55.000|0|0|0")
            as Protocol.Message.Start
        assertEquals(0.0, old.countdownSeconds, 0.001)

        // Kaputter/zu großer Wert wird begrenzt statt zu crashen.
        val broken = Protocol.decode("START|90|55.000|0|0|0|kaputt")
            as Protocol.Message.Start
        assertEquals(0.0, broken.countdownSeconds, 0.001)
        val huge = Protocol.decode("START|90|55.000|0|0|0|999.000")
            as Protocol.Message.Start
        assertEquals(10.0, huge.countdownSeconds, 0.001)
    }

    @Test
    fun `Ping Pong Roundtrip und alte Formate`() {
        val ping = Protocol.Message.Ping(seq = 42, lastRttMs = 87)
        assertEquals(ping, Protocol.decode(Protocol.encode(ping)))
        val pong = Protocol.Message.Pong(seq = 42)
        assertEquals(pong, Protocol.decode(Protocol.encode(pong)))
        // Ohne gemeldete Laufzeit / kaputt: -1 statt Crash.
        assertEquals(
            -1,
            (Protocol.decode("PING|7") as Protocol.Message.Ping)
                .lastRttMs
        )
        assertEquals(
            -1,
            (Protocol.decode("PING|7|kaputt")
                as Protocol.Message.Ping).lastRttMs
        )
        assertNull(Protocol.decode("PING|kaputt"))
        assertNull(Protocol.decode("PONG"))
        // Alter Peer kennt PING/PONG nicht: unbekannte
        // Zeilen werden ignoriert (null), kein Crash.
        assertNull(Protocol.decode("PINGX|1|2"))
    }

    @Test
    fun `Cheats Hello Lobby Snapshot Roundtrip und alt`() {
        val hello = Protocol.Message.Hello(
            "Simon", FigureConfig(),
            cheats = setOf(
                com.github.shaeusler15.wuselfang.core.Cheat.SPEED,
                com.github.shaeusler15.wuselfang.core.Cheat.TRAIL
            )
        )
        assertEquals(hello, Protocol.decode(Protocol.encode(hello)))
        val lobby = Protocol.Message.Lobby(
            90, 2, emptyList(), cheatsEnabled = false
        )
        assertEquals(lobby, Protocol.decode(Protocol.encode(lobby)))
        // Alter Host ohne Feld: Cheats an.
        val oldLobby = Protocol.decode(
            "LOBBY|90|2||1|0|0|0|0"
        ) as Protocol.Message.Lobby
        assertTrue(oldLobby.cheatsEnabled)
        val snap = Protocol.Message.Snap(
            Protocol.Snapshot(
                time = 1.0, timeLeft = 89.0, fieldRadius = 55.0,
                players = listOf(
                    Protocol.SnapPlayer(
                        0, 1.0, 2.0, 0.0, 0.0,
                        com.github.shaeusler15.wuselfang.core.Role.RUNNER,
                        10.0, false, false, 0.0,
                        cheats = setOf(
                            com.github.shaeusler15.wuselfang
                                .core.Cheat.SPEED
                        ),
                        lastPlaceCheat = com.github.shaeusler15
                            .wuselfang.core.Cheat.SPEED
                    )
                ),
                trails = mapOf(
                    0 to listOf(
                        com.github.shaeusler15.wuselfang.core.Vec2(0.0, 0.0),
                        com.github.shaeusler15.wuselfang.core.Vec2(3.0, 4.0)
                    )
                ),
                cheatsEnabled = false
            )
        )
        val decoded = Protocol.decode(Protocol.encode(snap))
            as Protocol.Message.Snap
        assertEquals(
            snap.snapshot.players[0].cheats,
            decoded.snapshot.players[0].cheats
        )
        assertEquals(
            snap.snapshot.players[0].lastPlaceCheat,
            decoded.snapshot.players[0].lastPlaceCheat
        )
        assertEquals(2, decoded.snapshot.trails[0]?.size)
        assertEquals(false, decoded.snapshot.cheatsEnabled)
    }

    @Test
    fun `Arena form syncs in lobby start and snapshot`() {
        val round =
            com.github.shaeusler15.wuselfang.core.ArenaForm.ROUND
        val lobby = Protocol.Message.Lobby(
            90, 2, emptyList(), arenaForm = round
        )
        assertEquals(lobby, Protocol.decode(Protocol.encode(lobby)))
        val start = Protocol.Message.Start(
            90, 55.0, baseFieldRadius = 55.0, arenaForm = round
        )
        assertEquals(start, Protocol.decode(Protocol.encode(start)))
        val snap = Protocol.Message.Snap(
            Protocol.Snapshot(
                time = 1.0, timeLeft = 89.0, fieldRadius = 55.0,
                players = emptyList(), baseFieldRadius = 55.0,
                arenaForm = round
            )
        )
        assertEquals(snap, Protocol.decode(Protocol.encode(snap)))
        // Old host without the field: rectangular default.
        val oldLobby = Protocol.decode(
            "LOBBY|90|2||1|0|0|0|31|1"
        ) as Protocol.Message.Lobby
        assertEquals(
            com.github.shaeusler15.wuselfang.core.ArenaForm
                .RECTANGULAR,
            oldLobby.arenaForm
        )
        // Start-role choice syncs in lobby and start;
        // old hosts without the field mean random (null).
        val chosenLobby = Protocol.Message.Lobby(
            90, 2, emptyList(), startRolePlayerId = 1001
        )
        assertEquals(
            chosenLobby,
            Protocol.decode(Protocol.encode(chosenLobby))
        )
        val chosenStart = Protocol.Message.Start(
            90, 55.0, startRolePlayerId = 3
        )
        assertEquals(
            chosenStart,
            Protocol.decode(Protocol.encode(chosenStart))
        )
        assertEquals(null, oldLobby.startRolePlayerId)
        val randomLobby = Protocol.decode(
            "LOBBY|90|2||1|0|0|0|31|1|0|-1"
        ) as Protocol.Message.Lobby
        assertEquals(null, randomLobby.startRolePlayerId)

        // Broken ordinal falls back instead of crashing.
        val broken = Protocol.decode(
            "LOBBY|90|2||1|0|0|0|31|1|99"
        ) as Protocol.Message.Lobby
        assertEquals(
            com.github.shaeusler15.wuselfang.core.ArenaForm
                .RECTANGULAR,
            broken.arenaForm
        )
    }
}
