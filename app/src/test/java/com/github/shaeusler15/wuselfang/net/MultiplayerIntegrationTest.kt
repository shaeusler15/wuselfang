package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.Vec2
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.net.ServerSocket

/**
 * Ersatz für den 2-Handy-Test: Host und simulierte Clients sprechen
 * über echtes TCP (localhost) das echte Protokoll – Join, Lobby-Sync,
 * Rundenstart, Bewegungs-/Zustands-Sync, Fang, Rundenende/Ranking,
 * Späteinsteiger, Disconnect.
 *
 * Was hier NICHT geprüft werden kann: NSD-Discovery im echten WLAN
 * (Android-Systemdienst, Multicast, Client-Isolation im Gäste-WLAN)
 * und das Verhalten auf echter Hardware (Energiesparen, WLAN-Wechsel).
 */
class MultiplayerIntegrationTest {

    private val hosts = mutableListOf<HostSession>()
    private val clients = mutableListOf<ClientSession>()

    @After
    fun tearDown() {
        clients.forEach { runCatching { it.leave() } }
        hosts.forEach { runCatching { it.close() } }
        clients.clear()
        hosts.clear()
        Thread.sleep(500) // Executor/Sockets wirklich zu (v0.18.7)
    }

    // ---------- Helfer ----------

    private fun freePort(): Int = ServerSocket(0).use { it.localPort }

    private fun profile(name: String, color: Long) = PlayerProfile(
        name = name,
        figure = FigureConfig(
            bodyColorArgb = color,
            bodyShape = BodyShape.PEAR,
            ears = Ears.HORNS,
            eyes = Eyes.STARS,
            mouth = Mouth.GRIN,
            accessories = setOf(Accessory.PARTY_HAT, Accessory.GLASSES)
        ),
        // 💣 Bombe als Fang-Effekt für alle Testprofile.
        catchEffect = CatchEffect(11)
    )

    private fun startHost(
        minRoundSeconds: Int = 30,
        initialMode: GameModeType = GameModeType.CLASSIC,
        // Tests starten ohne Countdown, außer der Countdown-Test.
        countdownSeconds: Double = 0.0
    ): Pair<HostSession, Int> {
        val port = freePort()
        val host = HostSession(
            profile("Hosti", 0xFFFFB84D),
            port = port,
            minRoundSeconds = minRoundSeconds,
            initialMode = initialMode,
            countdownSeconds = countdownSeconds
        )
        hosts += host
        host.start()
        return host to port
    }

    /** Verbinden mit Wiederholung, falls der Host noch nicht lauscht. */
    private fun connectClient(
        port: Int,
        name: String,
        color: Long = 0xFF6EC6E8
    ): ClientSession {
        val deadline = System.currentTimeMillis() + 10_000
        var attempt = 0
        while (true) {
            val client = ClientSession(profile(name, color))
            clients += client
            if (attempt % 2 == 0) {
                // Wie in der App: IP-Eingabe parsen, dann verbinden.
                val parsed = NetUtil.parseHostInput("127.0.0.1:$port", null)
                    ?: throw AssertionError("IP-Eingabe muss parsen")
                client.connect(parsed.first, parsed.second)
            } else {
                // Fallback IPv6-Loopback (manche Testumgebungen
                // blockieren IPv4-TCP, der Host lauscht auf beiden).
                client.connect("::1", port)
            }
            attempt++
            waitUntilOrNull(3_000) {
                client.state.phase != NetPhase.CONNECTING
            }
            val joined = client.state.phase == NetPhase.LOBBY ||
                client.state.phase == NetPhase.RUNNING ||
                client.state.phase == NetPhase.ENDED
            if (joined) return client
            clients.remove(client)
            runCatching { client.leave() }
            if (System.currentTimeMillis() > deadline) {
                fail("Client $name konnte sich nicht verbinden")
            }
            Thread.sleep(200)
        }
    }

    private fun waitUntilOrNull(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(25)
        }
        return condition()
    }

    private fun waitUntil(description: String, timeoutMs: Long = 10_000, condition: () -> Boolean) {
        if (!waitUntilOrNull(timeoutMs, condition)) {
            fail("Timeout: $description")
        }
    }

    /**
     * Eigene Figur muss sich auf Client-Input wirklich bewegen
     * (mind. 3 Einheiten, Schwelle unverändert).
     *
     * v0.18.8, CI v0.18.7 rot: Der Test steuerte stur nach
     * Osten und hörte nach 1 s auf zu senden. Rückkehrer
     * spawnen aber am Arena-Rand (Rechteck seit v0.18.5):
     * An der Ostwand bleiben bis zur Klemmung nur ~2
     * Einheiten Weg – die Figur stand an der Wand, obwohl
     * Reconnect und Input in Ordnung waren (Ben war wieder
     * im Snapshot, nur die Bewegung fehlte). Jetzt wie ein
     * echter Spieler: Richtung zur Arena-Mitte (da ist
     * immer Platz) und Input durchgehend senden, bis die
     * Bewegung im Snapshot ankommt – Eingaben verfallen
     * hostseitig nach 1,5 s ohne neue Nachricht.
     *
     * v0.19.4, CI v0.19.3 rot (Start 0,0, zuletzt 0,0):
     * Der Fänger spawnt genau in der Arena-Mitte. Die
     * Richtung wurde bei jedem Snapshot neu zur Mitte
     * berechnet: erst nach Osten los, nach >1 Einheit
     * zeigte „zur Mitte“ wieder nach Westen – die Figur
     * pendelte um den Start und kam nie über die
     * 3-Einheiten-Schwelle. Richtung deshalb einmal aus
     * der Startposition festlegen (Mitte = Osten) und
     * die ganze Prüfung beibehalten.
     */
    private fun assertOwnFigureMoves(
        client: ClientSession,
        description: String
    ) {
        fun ownPos(): Vec2 {
            val own = client.state.snapshot!!.players
                .first { it.id == client.state.ownId }
            return Vec2(own.x, own.y)
        }
        val start = ownPos()
        // Richtung einmal festlegen, nicht je Snapshot neu
        // zur Mitte drehen (Center-Spawn pendelt sonst).
        val direction = if (start.length > 1.0) {
            Vec2(-start.x, -start.y).normalized()
        } else {
            Vec2(1.0, 0.0)
        }
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            val pos = ownPos()
            if (pos.distanceTo(start) > 3.0) return
            client.sendInput(direction)
            Thread.sleep(50)
        }
        fail(
            "Timeout: $description " +
                "(Start $start, zuletzt ${ownPos()}, " +
                "Rolle ${client.state.snapshot!!.players.first { it.id == client.state.ownId }.role})"
        )
    }

    // ---------- Tests ----------

    @Test
    fun `Client tritt per IP bei Lobby synchronisiert Namen Figuren und Dauer`() {
        val (host, port) = startHost()
        host.setRoundSeconds(75) // freie Dauer, kein Preset

        val client = connectClient(port, "Änna")
        waitUntil("Client sieht Lobby mit beiden Spielern") {
            client.state.players.size == 2
        }
        waitUntil("Host sieht Client in der Lobby") {
            host.state.players.size == 2
        }

        assertEquals(host.state.roomCode, client.state.roomCode)
        assertEquals(75, client.state.roundSeconds)

        val hostSeenByClient = client.state.players.first { it.isHost }
        assertEquals("Hosti", hostSeenByClient.name)
        assertEquals(0xFFFFB84D, hostSeenByClient.figure.bodyColorArgb)

        val clientSeenByHost = host.state.players.first { !it.isHost }
        assertEquals("Änna", clientSeenByHost.name)
        assertEquals(BodyShape.PEAR, clientSeenByHost.figure.bodyShape)
        assertEquals(
            setOf(Accessory.PARTY_HAT, Accessory.GLASSES),
            clientSeenByHost.figure.accessories
        )
        assertEquals(client.state.ownId, clientSeenByHost.id)

        // Host ändert die Dauer -> Client bekommt sie per Lobby-Update.
        host.setRoundSeconds(105)
        waitUntil("Client übernimmt neue Rundendauer") {
            client.state.roundSeconds == 105
        }
    }

    @Test
    fun `Host aendert Modus Extras und Dauer Clients bleiben in der Lobby`() {
        // Regression (v0.12.1, Simon 2026-12-24): Beim Moduswechsel
        // des Hosts flogen die anderen Spieler aus der Lobby.
        val (host, port) = startHost()
        host.setBotCount(0)
        val anna = connectClient(port, "Anna")
        val ben = connectClient(port, "Ben", 0xFFFF8FA3)
        waitUntil("Lobby komplett") {
            anna.state.players.size == 3 && ben.state.players.size == 3 &&
                host.state.players.size == 3
        }

        // Alle Modi nacheinander durchschalten, inkl. Party-Mix.
        for (mode in GameModeType.entries) {
            host.setMode(mode)
            waitUntil("Clients sehen Modus $mode") {
                anna.state.mode == mode && ben.state.mode == mode
            }
            assertEquals(NetPhase.LOBBY, anna.state.phase)
            assertEquals(NetPhase.LOBBY, ben.state.phase)
            assertEquals(3, anna.state.players.size)
            assertEquals(3, ben.state.players.size)
            assertEquals(3, host.state.players.size)
        }

        // Schnelle Änderungen hintereinander (Slider/Tippen,
        // v0.15.0): Wartende bleiben ohne Reconnect-Status
        // in der Lobby und sehen die neuen Werte. Ursache
        // war Socket-Schreiben auf dem UI-Thread des Hosts.
        repeat(20) { i ->
            host.setRoundSeconds(60 + i)
            host.setBotCount(i % 3)
            assertEquals(NetPhase.LOBBY, anna.state.phase)
            assertEquals(NetPhase.LOBBY, ben.state.phase)
        }
        host.setRoundSeconds(75)
        host.setBotCount(2)
        waitUntil("Clients sehen schnelle Änderungen") {
            anna.state.roundSeconds == 75 &&
                ben.state.botCount == 2 &&
                anna.state.phase == NetPhase.LOBBY &&
                ben.state.phase == NetPhase.LOBBY
        }

        // Extras, Dauer und Bots ändern wirft niemanden raus.
        host.setMode(GameModeType.CROWN)
        host.setModifiers(ModifierSettings(snacks = true, obstacles = true))
        host.setRoundSeconds(75)
        host.setBotCount(2)
        waitUntil("Clients sehen Extras, Dauer und Bots") {
            anna.state.modifiers.snacks && anna.state.modifiers.obstacles &&
                ben.state.roundSeconds == 75 && ben.state.botCount == 2
        }
        assertEquals(NetPhase.LOBBY, anna.state.phase)
        assertEquals(NetPhase.LOBBY, ben.state.phase)
        assertEquals(3, host.state.players.size)

        // Danach startet die Runde normal mit allen.
        host.startRound()
        waitUntil("Beide Clients laufen mit") {
            anna.state.phase == NetPhase.RUNNING &&
                ben.state.phase == NetPhase.RUNNING
        }
        assertEquals(GameModeType.CROWN, anna.state.roundMode)
        waitUntil("Snapshot mit Host, Clients und Bots") {
            (anna.state.snapshot?.players?.size ?: 0) == 5
        }
    }

    @Test
    fun `Verbindungsabbruch in Lobby Client kommt von selbst zurueck`() {
        // v0.12.1: WLAN-Wackler/Host-Aenderung darf niemanden
        // dauerhaft aus der Lobby werfen.
        val (host, port) = startHost()
        host.setBotCount(0)
        val client = connectClient(port, "Papa")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }
        val oldId = client.state.ownId

        host.dropClientConnectionForTest(oldId)

        // Deterministisch auf den echten Reconnect warten:
        // Die alte Bedingung (Lobby + 2 Spieler) war schon
        // vor dem Abbruch wahr, der Test startete dann
        // mitten im Reconnect – Host sah nur sich selbst
        // (Bots 0) und verweigerte den Start. Der Host
        // vergibt je Verbindung eine neue ID, also ist
        // ownId != oldId der sichere Reconnect-Beweis.
        waitUntil("Client ist von selbst wieder in der Lobby", 15_000) {
            client.state.ownId != oldId &&
                client.state.phase == NetPhase.LOBBY &&
                client.state.players.any { it.id == client.state.ownId } &&
                host.state.players.any { it.id == client.state.ownId }
        }
        // Und der Host kann danach normal starten.
        host.startRound()
        waitUntil("Runde läuft nach Reconnect") {
            client.state.phase == NetPhase.RUNNING
        }
    }

    @Test
    fun `Spielstart mit Countdown Party-Mix und Abbruch Runde laeuft weiter`() {
        // Realgeräte-Befund v0.12.1: Host startet, Countdown
        // läuft, Runde sofort zu Ende / Spieler fliegen raus.
        val (host, port) = startHost(countdownSeconds = 3.0)
        host.setBotCount(0)
        host.setRoundSeconds(60)
        val anna = connectClient(port, "Anna")
        val ben = connectClient(port, "Ben", 0xFFFF8FA3)
        waitUntil("Lobby komplett") { host.state.players.size == 3 }

        // Modus in der Lobby wechseln, dann Party-Mix starten.
        host.setMode(GameModeType.INFECTION)
        waitUntil("Clients sehen Infektion") {
            anna.state.mode == GameModeType.INFECTION
        }
        host.setMode(GameModeType.PARTY)
        waitUntil("Clients sehen Party-Mix") {
            ben.state.mode == GameModeType.PARTY
        }
        host.startRound()
        waitUntil("Alle sehen Spielfeld mit Countdown") {
            anna.state.phase == NetPhase.RUNNING &&
                ben.state.phase == NetPhase.RUNNING &&
                anna.state.countdownSeconds > 0.0
        }
        // Countdown abwarten + Spiel läuft danach wirklich.
        waitUntil("Snapshot nach Countdown", 12_000) {
            (anna.state.snapshot?.time ?: 0.0) > 0.5
        }
        assertEquals(NetPhase.RUNNING, host.state.phase)
        assertEquals(NetPhase.RUNNING, anna.state.phase)
        assertEquals(NetPhase.RUNNING, ben.state.phase)
        val leftBefore = anna.state.snapshot!!.timeLeft
        assertTrue(leftBefore in 50.0..60.0)

        // Abbruch eines Clients mitten in der Runde:
        // Reconnect als Späteinsteiger, Runde endet nicht.
        val benOldId = ben.state.ownId
        host.dropClientConnectionForTest(benOldId)
        // Wie in der Lobby: RUNNING + 3 Spieler war schon
        // vor dem Abbruch wahr. Ohne Warten auf die neue
        // Verbindungs-ID schickte der Test Input an die
        // tote Verbindung, Figur blieb auf Startpos. 0,0.
        waitUntil("Ben ist wieder drin, Runde läuft", 15_000) {
            ben.state.ownId != benOldId &&
                ben.state.phase == NetPhase.RUNNING &&
                ben.state.snapshot?.players?.any {
                    it.id == ben.state.ownId
                } == true &&
                (ben.state.snapshot?.players?.size ?: 0) == 3 &&
                host.state.phase == NetPhase.RUNNING
        }
        // v0.12.2 Realgeräte-Befund: Nur der Host konnte
        // laufen, Clients nicht (Input vom UI-Thread wurde
        // von Android blockiert). Auch nach Reconnect muss
        // Client-Input die Figur bewegen.
        assertOwnFigureMoves(ben, "Ben bewegt sich nach Reconnect")
        Thread.sleep(1_000)
        assertEquals(NetPhase.RUNNING, host.state.phase)
        assertTrue(anna.state.snapshot!!.timeLeft < leftBefore)
    }

    @Test
    fun `Versteinern Abbruch Client kommt zurueck und bewegt sich`() {
        // Simon 2026-12-26, Pixel 7, zu viert Versteinern:
        // Screen wie eingefroren, kein Verbindungshinweis.
        // Halboffene TCP-Verbindung + kein Read-Timeout.
        val (host, port) = startHost()
        host.setBotCount(0)
        host.setRoundSeconds(120)
        host.setMode(GameModeType.FREEZE)
        val anna = connectClient(port, "Anna")
        val ben = connectClient(port, "Ben", 0xFFFF8FA3)
        val cara = connectClient(port, "Cara", 0xFF8FA3FF)
        waitUntil("Lobby zu viert") { host.state.players.size == 4 }
        host.startRound()
        waitUntil("Alle laufen") {
            listOf(anna, ben, cara).all {
                it.state.phase == NetPhase.RUNNING &&
                    (it.state.snapshot?.players?.size ?: 0) == 4
            }
        }
        val benOldId = ben.state.ownId
        host.dropClientConnectionForTest(benOldId)
        waitUntil("Ben zurueck in Versteinern-Runde", 15_000) {
            ben.state.ownId != benOldId &&
                ben.state.phase == NetPhase.RUNNING &&
                ben.state.snapshot?.players?.any {
                    it.id == ben.state.ownId
                } == true &&
                (ben.state.snapshot?.players?.size ?: 0) == 4 &&
                host.state.phase == NetPhase.RUNNING
        }
        assertOwnFigureMoves(ben, "Ben bewegt sich nach Reconnect")
    }

    @Test
    fun `Rundenstart uebertraegt Dauer Bots und Snapshots mit sinkender Restzeit`() {
        val (host, port) = startHost()
        host.setRoundSeconds(105)
        host.setBotCount(2)
        val client = connectClient(port, "Ben")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }

        host.startRound()
        waitUntil("Client läuft") { client.state.phase == NetPhase.RUNNING }
        assertEquals(105, client.state.roundSeconds)
        waitUntil("Snapshot mit allen Teilnehmern") {
            (client.state.snapshot?.players?.size ?: 0) == 4
        }
        assertEquals(2, client.state.players.count { it.isBot })
        assertTrue(
            client.state.snapshot!!.players.any { it.id == client.state.ownId }
        )

        val firstLeft = client.state.snapshot!!.timeLeft
        assertTrue("Restzeit startet bei der gewählten Dauer", firstLeft in 100.0..105.0)
        Thread.sleep(700)
        val laterLeft = client.state.snapshot!!.timeLeft
        assertTrue("Restzeit sinkt host-autoritativ", laterLeft < firstLeft - 0.3)
    }

    @Test
    fun `Client-Bewegung wird vom Host simuliert und zurueckgemeldet`() {
        val (host, port) = startHost()
        host.setBotCount(0)
        val client = connectClient(port, "Clara")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }
        host.startRound()
        waitUntil("Snapshot da") { client.state.snapshot != null }

        // Richtung Arena-Mitte statt stur nach Osten:
        // Spawn kann an der Ostwand liegen (v0.18.8).
        assertOwnFigureMoves(client, "Eigene Figur ist gelaufen")
    }

    @Test
    fun `Fang ueber TCP wechselt Rollen und gibt 15 Punkte`() {
        val (host, port) = startHost()
        host.setBotCount(0)
        host.setRoundSeconds(60)
        val client = connectClient(port, "Dora")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }
        host.startRound()
        waitUntil("Snapshot da") { client.state.snapshot != null }

        val initial = client.state.snapshot!!.players
        val initialCatcher = initial.first { it.role == Role.CATCHER }.id
        val initialRunner = initial.first { it.role == Role.RUNNER }.id

        // Beide steuern aufeinander zu, bis der Host einen Fang meldet.
        val deadline = System.currentTimeMillis() + 10_000
        while (client.state.catchCounter == 0 &&
            System.currentTimeMillis() < deadline
        ) {
            val snap = client.state.snapshot
            if (snap != null) {
                val own = snap.players.firstOrNull { it.id == client.state.ownId }
                val other = snap.players.firstOrNull { it.id != client.state.ownId }
                if (own != null && other != null) {
                    val dir = Vec2(other.x - own.x, other.y - own.y).normalized()
                    client.sendInput(dir)
                    host.setLocalInput(Vec2(-dir.x, -dir.y))
                }
            }
            Thread.sleep(50)
        }
        assertTrue("Fang-Ereignis kam beim Client an", client.state.catchCounter > 0)
        assertTrue("Fang-Ereignis kam beim Host an", host.state.catchCounter > 0)

        waitUntil("Rollen sind getauscht") {
            val players = client.state.snapshot?.players ?: return@waitUntil false
            players.firstOrNull { it.id == initialCatcher }?.role == Role.RUNNER &&
                players.firstOrNull { it.id == initialRunner }?.role == Role.CATCHER
        }
        val oldCatcherScore = client.state.snapshot!!.players
            .first { it.id == initialCatcher }.score
        assertTrue(
            "Alter Fänger hat die 15 Fang-Punkte (war $oldCatcherScore)",
            oldCatcherScore >= 15.0
        )
    }

    @Test
    fun `Alle Modi starten ueber TCP mit sichtbarer Sonderrolle`() {
        // v0.12.3: Klassisch lief bei der Familie ohne Fänger.
        // Jeder Modus muss Host und Clients genau eine
        // Sonderrolle zeigen (Fänger/Infizierter/Träger).
        val expected = mapOf(
            GameModeType.CLASSIC to Role.CATCHER,
            GameModeType.INFECTION to Role.CATCHER,
            GameModeType.FREEZE to Role.CATCHER,
            GameModeType.CROWN to Role.CROWN,
            GameModeType.BOMB to Role.BOMB
        )
        expected.forEach { (mode, role) ->
            val (host, port) = startHost(initialMode = mode)
            host.setBotCount(0)
            val anna = connectClient(port, "Anna-$mode")
            val ben = connectClient(port, "Ben-$mode", 0xFFFF8FA3)
            waitUntil("Lobby komplett ($mode)", 20_000) {
                anna.state.players.size == 3 &&
                    ben.state.players.size == 3
            }
            host.startRound()
            listOf(anna, ben).forEach { client ->
                waitUntil("Snapshot mit Sonderrolle ($mode)", 20_000) {
                    val players = client.state.snapshot?.players
                    players?.size == 3 &&
                        players.count { it.role == role } == 1
                }
            }
            waitUntil("Host sieht Sonderrolle ($mode)", 20_000) {
                host.state.snapshot?.players
                    ?.count { it.role == role } == 1
            }
            anna.leave()
            ben.leave()
            host.close()
            clients.removeAll(listOf(anna, ben))
            hosts.remove(host)
            Thread.sleep(400)
        }
    }

    @Test
    fun `Rundenende sendet sortiertes Ranking an Client und Host`() {
        val (host, port) = startHost(minRoundSeconds = 2)
        host.setRoundSeconds(3)
        host.setBotCount(3)
        val client = connectClient(port, "Emil")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }

        host.startRound()
        waitUntil("Client sieht Rundenende", timeoutMs = 12_000) {
            client.state.phase == NetPhase.ENDED
        }
        waitUntil("Host sieht Rundenende") { host.state.phase == NetPhase.ENDED }

        val ranking = client.state.ranking
        assertEquals(5, ranking.size) // Host + Client + 3 Bots
        assertEquals(
            ranking.map { it.score }.sortedDescending(),
            ranking.map { it.score }
        )
        assertEquals(
            client.state.players.map { it.id }.toSet(),
            ranking.map { it.id }.toSet()
        )
        assertEquals(ranking.map { it.id }, host.state.ranking.map { it.id })
        ranking.zip(host.state.ranking).forEach { (fromClient, fromHost) ->
            assertEquals(fromHost.score, fromClient.score, 0.01)
        }
        assertTrue(
            "Restzeit am Ende 0",
            (client.state.snapshot?.timeLeft ?: 1.0) <= 0.1
        )
    }

    @Test
    fun `Podium behaelt Name und Figur wenn Spieler nach Rundenende geht`() {
        // v0.13.0 (Simon): Verlässt ein Spieler nach
        // Rundenende die App, darf sein Name auf dem
        // Podium nicht durch einen Standardnamen ersetzt
        // werden – Identität ist in der Rangliste
        // eingefroren.
        val (host, port) = startHost(minRoundSeconds = 2)
        host.setRoundSeconds(3)
        host.setBotCount(1)
        val client = connectClient(port, "Emil")
        val leaver = connectClient(port, "Mia", color = 0xFFFFAFCC)
        waitUntil("Lobby komplett") { client.state.players.size == 3 }

        host.startRound()
        waitUntil("Client sieht Rundenende", timeoutMs = 12_000) {
            client.state.phase == NetPhase.ENDED
        }
        val miaBefore = client.state.ranking.first {
            it.name == "Mia"
        }
        assertTrue(miaBefore.figure != null)

        // Mia verlässt die App, Host entfernt sie aus der
        // Spielerliste – Podium bleibt trotzdem vollständig.
        leaver.leave()
        clients.remove(leaver)
        waitUntil("Host hat Mia entfernt") {
            host.state.players.none { it.name == "Mia" }
        }
        Thread.sleep(500)
        val miaAfter = client.state.ranking.firstOrNull {
            it.id == miaBefore.id
        }
        assertEquals("Mia", miaAfter?.name)
        assertEquals(miaBefore.figure, miaAfter?.figure)
        assertEquals(miaBefore.score, miaAfter?.score ?: -1.0, 0.01)
        assertEquals(
            "Mia",
            host.state.ranking.first { it.id == miaBefore.id }.name
        )
    }

    @Test
    fun `Spaeteinsteiger kommt in laufende Runde mit Snapshot und Median-Punkten`() {
        val (host, port) = startHost()
        host.setRoundSeconds(60)
        host.setBotCount(2)
        val client = connectClient(port, "Fritz")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }
        host.startRound()
        waitUntil("Runde läuft") { client.state.phase == NetPhase.RUNNING }
        Thread.sleep(1_500) // Läufer sammeln Überlebenspunkte

        val late = connectClient(port, "Greta", color = 0xFFFFAFCC)
        waitUntil("Späteinsteiger ist in der Runde") {
            late.state.phase == NetPhase.RUNNING && late.state.snapshot != null
        }
        assertEquals(60, late.state.roundSeconds)
        waitUntil("Snapshot enthält Späteinsteiger") {
            late.state.snapshot!!.players.any { it.id == late.state.ownId }
        }
        val lateSnap = late.state.snapshot!!.players
            .first { it.id == late.state.ownId }
        assertTrue("Späteinsteiger startet immun", lateSnap.immune)
        assertTrue(
            "Späteinsteiger startet mit Median-Punkten statt 0 (war ${lateSnap.score})",
            lateSnap.score > 0.5
        )

        waitUntil("Host und erster Client sehen den Späteinsteiger") {
            host.state.players.any { it.name == "Greta" } &&
                client.state.players.any { it.name == "Greta" }
        }
    }

    @Test
    fun `Client-Disconnect entfernt Figur und Runde laeuft weiter`() {
        val (host, port) = startHost()
        host.setRoundSeconds(60)
        host.setBotCount(1)
        val staying = connectClient(port, "Hanna")
        val leaving = connectClient(port, "Igor", color = 0xFFB8E4C0)
        waitUntil("Lobby komplett") { host.state.players.size == 3 }
        val leavingId = leaving.state.ownId

        host.startRound()
        waitUntil("Runde läuft") { staying.state.phase == NetPhase.RUNNING }
        waitUntil("Snapshot komplett") {
            (staying.state.snapshot?.players?.size ?: 0) == 4
        }

        leaving.leave()
        waitUntil("Host hat die Figur entfernt") {
            host.state.players.none { it.id == leavingId }
        }
        assertEquals(NetPhase.RUNNING, host.state.phase)
        waitUntil("Verbleibender Client sieht die Entfernung") {
            staying.state.players.none { it.id == leavingId } &&
                staying.state.snapshot!!.players.none { it.id == leavingId }
        }

        val timeBefore = staying.state.snapshot!!.time
        waitUntil("Snapshots laufen weiter") {
            staying.state.snapshot!!.time > timeBefore + 0.3
        }
        // Genau ein Fänger bleibt übrig (Rolle ggf. neu vergeben).
        assertEquals(
            1,
            staying.state.snapshot!!.players.count { it.role == Role.CATCHER }
        )
    }

    @Test
    fun `Host-Ende wird dem Client gemeldet`() {
        val (host, port) = startHost()
        val client = connectClient(port, "Jona")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }

        host.close()
        waitUntil("Client erfährt vom Host-Ende") {
            client.state.phase == NetPhase.DISCONNECTED
        }
        assertTrue(client.state.message?.contains("Host") == true)
    }

    @Test
    fun `Infektion ueber TCP Modus Effekt und Fang-Ereignis kommen an`() {
        val (host, port) = startHost(initialMode = GameModeType.INFECTION)
        host.setBotCount(0)
        host.setRoundSeconds(60)
        val client = connectClient(port, "Ina")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }

        // Modus und Fang-Effekte sind in der Lobby angekommen.
        assertEquals(GameModeType.INFECTION, client.state.mode)
        client.state.players.forEach { player ->
            assertEquals(
                CatchEffect(11),
                player.catchEffect
            )
        }

        host.startRound()
        waitUntil("Snapshot da") { client.state.snapshot != null }
        assertEquals(GameModeType.INFECTION, client.state.mode)

        // Aufeinander zu steuern, bis die Infektion passiert;
        // im Duell endet die Runde danach (0 Läufer übrig).
        val deadline = System.currentTimeMillis() + 12_000
        while (client.state.phase != NetPhase.ENDED &&
            System.currentTimeMillis() < deadline
        ) {
            val snap = client.state.snapshot
            if (snap != null) {
                val own = snap.players.firstOrNull { it.id == client.state.ownId }
                val other = snap.players.firstOrNull { it.id != client.state.ownId }
                if (own != null && other != null) {
                    val dir = Vec2(other.x - own.x, other.y - own.y).normalized()
                    client.sendInput(dir)
                    host.setLocalInput(Vec2(-dir.x, -dir.y))
                }
            }
            Thread.sleep(50)
        }
        assertEquals(NetPhase.ENDED, client.state.phase)
        assertEquals(EndReason.ALL_INFECTED, client.state.endReason)
        assertEquals(GameModeType.INFECTION, client.state.mode)
        // Fang-Ereignis mit Akteur/Ziel für die Emoji-Animation.
        val effect = client.state.lastEffect
        assertTrue("Fang-Ereignis kam an", effect != null)
        assertEquals(false, effect!!.freed)
        assertTrue(effect.actorId != effect.targetId)
        assertTrue(host.state.lastEffect != null)
        // Beide sind am Ende infiziert.
        val finalPlayers = client.state.snapshot!!.players
        assertTrue(finalPlayers.all { it.role == Role.CATCHER })
    }

    @Test
    fun `Kronenklau ueber TCP Krone wechselt und Effekt kommt an`() {
        val (host, port) = startHost(initialMode = GameModeType.CROWN)
        host.setBotCount(0)
        host.setRoundSeconds(60)
        val client = connectClient(port, "Kira")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }
        assertEquals(GameModeType.CROWN, client.state.mode)

        host.startRound()
        waitUntil("Snapshot mit Krone") {
            client.state.snapshot?.players?.any { it.role == Role.CROWN } == true
        }
        assertEquals(GameModeType.CROWN, client.state.roundMode)
        val initialHolder = client.state.snapshot!!.players
            .first { it.role == Role.CROWN }.id

        // Aufeinander zu steuern, bis die Krone geklaut ist.
        val deadline = System.currentTimeMillis() + 12_000
        while (client.state.lastEffect == null &&
            System.currentTimeMillis() < deadline
        ) {
            val snap = client.state.snapshot
            if (snap != null) {
                val own = snap.players.firstOrNull { it.id == client.state.ownId }
                val other = snap.players.firstOrNull { it.id != client.state.ownId }
                if (own != null && other != null) {
                    val dir = Vec2(other.x - own.x, other.y - own.y).normalized()
                    client.sendInput(dir)
                    host.setLocalInput(Vec2(-dir.x, -dir.y))
                }
            }
            Thread.sleep(50)
        }
        val effect = client.state.lastEffect
        assertTrue("Klau-Ereignis kam an", effect != null)
        assertTrue(effect!!.actorId != effect.targetId)
        // Krone hat den Besitzer gewechselt (Klauender trägt sie jetzt).
        waitUntil("Krone beim Klauenden") {
            client.state.snapshot?.players
                ?.firstOrNull { it.role == Role.CROWN }?.id == effect.actorId
        }
        assertTrue(effect.actorId != initialHolder)
        assertTrue(host.state.lastEffect != null)
    }

    @Test
    fun `Party-Mix ueber TCP Gesamtliste und Moduswechsel`() {
        val (host, port) = startHost(
            minRoundSeconds = 1,
            initialMode = GameModeType.PARTY
        )
        host.setBotCount(2)
        host.setRoundSeconds(2)
        val client = connectClient(port, "Pia")
        waitUntil("Lobby komplett") { client.state.players.size == 2 }
        assertEquals(GameModeType.PARTY, client.state.mode)

        host.startRound()
        waitUntil("Party-Runde 1 läuft") {
            client.state.phase == NetPhase.RUNNING &&
                client.state.partyRound == 1
        }
        val firstMode = client.state.roundMode
        assertTrue(firstMode in GameModeType.playableModes)

        waitUntil("Party-Runde 1 vorbei", timeoutMs = 20_000) {
            client.state.phase == NetPhase.ENDED
        }
        assertEquals(1, client.state.partyRound)
        assertTrue(
            "Gesamtrangliste kam an",
            client.state.totalRanking.isNotEmpty()
        )
        val nextMode = client.state.nextMode
        assertTrue("Nächster Modus angekündigt", nextMode != null)
        assertTrue("Kein Modus zweimal hintereinander", nextMode != firstMode)
        assertTrue(host.state.totalRanking.isNotEmpty())

        // Host startet nächste Party-Runde mit dem angekündigten Modus.
        host.startRound()
        waitUntil("Party-Runde 2 läuft") {
            client.state.phase == NetPhase.RUNNING &&
                client.state.partyRound == 2
        }
        assertEquals(nextMode, client.state.roundMode)

        // Zur Lobby beendet die Party.
        waitUntil("Party-Runde 2 vorbei", timeoutMs = 20_000) {
            client.state.phase == NetPhase.ENDED
        }
        host.backToLobby()
        waitUntil("Client zurück in Lobby ohne Party") {
            client.state.phase == NetPhase.LOBBY &&
                client.state.partyRound == 0
        }
    }

    @Test
    fun `Start Countdown verzoegert Simulation und erreicht Client`() {
        // Bereit-Phase + voller Countdown (v0.15.0, Simon):
        // kein Ready-Ack, gemeinsamer Startzeitpunkt.
        val (host, port) = startHost(countdownSeconds = 3.0)
        val client = connectClient(port, "Gast")
        host.setBotCount(2)
        host.startRound()

        // Client bekommt den Countdown, Simulation steht noch.
        waitUntil("Client sieht Countdown") {
            client.state.phase == NetPhase.RUNNING &&
                client.state.countdownSeconds > 0.5
        }
        // Client sieht Bereit-Phase + kompletten Countdown
        // (Restzeit > 3 s), Host und Client synchron.
        assertTrue(
            "Client-Countdown ${client.state.countdownSeconds}",
            client.state.countdownSeconds > 3.0
        )
        assertTrue(host.state.countdownSeconds > 3.0)
        assertEquals(
            host.state.countdownSeconds,
            client.state.countdownSeconds, 0.6
        )
        val timeDuringCountdown = host.state.snapshot?.time ?: -1.0
        assertEquals(0.0, timeDuringCountdown, 0.001)

        // Nach dem Countdown läuft die Simulation.
        waitUntil("Simulation laeuft nach Countdown", timeoutMs = 9_000) {
            host.state.countdownSeconds <= 0.0 &&
                (host.state.snapshot?.time ?: 0.0) > 0.1
        }
    }

    @Test
    fun `Ping misst Laufzeit Client und Host zeigt langsamsten`() {
        val (host, port) = startHost()
        val client = connectClient(port, "Gast")
        // Client pingt 1x/s, Host antwortet PONG: Messwert
        // kommt an (localhost = klein, aber > 0).
        waitUntil("Client hat Ping-Messung", timeoutMs = 6_000) {
            (client.state.pingMs ?: 0) > 0 &&
                client.state.pingAtNanos != 0L
        }
        // Client meldet seinen Wert im nächsten Ping, Host
        // zeigt ihn als langsamsten (einziger) Client.
        waitUntil("Host zeigt Client-Ping", timeoutMs = 6_000) {
            (host.state.pingMs ?: 0) > 0
        }
    }
}
