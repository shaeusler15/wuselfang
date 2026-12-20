package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.ClassicMode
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
    fun `Zu wenige Spieler beenden die Runde`() {
        val players = (0 until 2).map {
            PlayerState(it, "Spieler$it", FigureConfig(), isBot = it > 0)
        }
        val game = Game(players, ClassicMode(), 90.0, Random(7))
        game.removePlayer(1, Random(3))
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
        val line = Protocol.encode(
            Protocol.Message.Lobby(90, 2, emptyList(), BotSkill.GEMUETLICH)
        ).dropLast(1) + "99"
        val decoded = Protocol.decode(line) as Protocol.Message.Lobby
        assertEquals(BotSkill.FLOTT, decoded.botSkill)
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
    fun `Fehlendes Accessoire-Feld bedeutet keine Accessoires`() {
        val text = "${figure.bodyColorArgb}.${figure.bodyShape.ordinal}." +
            "${figure.ears.ordinal}.${figure.eyes.ordinal}." +
            "${figure.mouth.ordinal}"
        val decoded = Protocol.decodeFigure(text)
        assertEquals(emptySet<Accessory>(), decoded!!.accessories)
    }
}
