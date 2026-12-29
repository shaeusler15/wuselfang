package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.ArenaForm
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.Cheat
import com.github.shaeusler15.wuselfang.core.toCheatMask
import com.github.shaeusler15.wuselfang.core.Personality
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.Obstacle
import com.github.shaeusler15.wuselfang.core.ObstacleKind
import com.github.shaeusler15.wuselfang.core.PowerUpKind
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.SafeIsland
import com.github.shaeusler15.wuselfang.core.SnackKind
import com.github.shaeusler15.wuselfang.core.Vec2
import java.util.Base64
import java.util.Locale

/**
 * Zeilenbasiertes LAN-Protokoll über TCP (eine Nachricht pro Zeile).
 * Reines Kotlin ohne Android-Abhängigkeiten, damit per Unit-Test prüfbar.
 *
 * Format: TYP|Feld|Feld|... – Listen-Einträge durch ';' getrennt,
 * Eintrags-Felder durch ','. Freitext (Namen) wird Base64-URL-kodiert,
 * damit Sonderzeichen (| ; , Umlaute, Emojis) nie das Format sprengen.
 *
 * Abwärtskompatibilität (v0.3.0/v0.4.0/v0.5.0): Fang-Effekt,
 * Spielmodus, Endgrund, Party-Felder (Rundennummer,
 * Gesamtrangliste, nächster Modus), Bomben-Dringlichkeit und
 * Start-Countdown stehen als Zusatzfelder hinten dran. Alte
 * Clients/Hosts ignorieren sie (Standard: ⭐, Klassisch, Zeit um,
 * keine Party, kein Countdown – alte Clients sehen einfach die
 * stehende Arena, bis der Host startet), neue tolerieren
 * fehlende/kaputte Werte. Unbekannte EVENT-Arten werden
 * ignoriert (null).
 *
 * Client -> Host: HELLO, INPUT, BYE, PING
 * Host -> Client: WELCOME, LOBBY, START, SNAP, EVENT, END, TOLOBBY,
 *                 ERROR, HOSTBYE, PONG
 *
 * Ping (v0.18.4): Client sendet 1x/s PING mit laufender
 * Nummer und seiner zuletzt gemessenen Laufzeit, Host
 * antwortet sofort PONG mit gleicher Nummer. Alter Host
 * ignoriert PING (unbekannte Zeile), alter Client sendet
 * nie PING – Anzeige bleibt dann „⚪ – ms“.
 */
object Protocol {
    const val VERSION = 1
    const val PORT = 47821
    const val SERVICE_TYPE = "_wuselfang._tcp"

    // ---------- Daten ----------

    data class NetPlayer(
        val id: Int,
        val name: String,
        /** Aussehen, wie vom Spieler konfiguriert. */
        val figure: FigureConfig,
        val isBot: Boolean,
        val isHost: Boolean,
        /** Persönlicher Fang-Effekt (für die Emoji-Animation). */
        val catchEffect: CatchEffect = CatchEffect(),
        /** Persönlichkeit: nur Verhalten/Anzeige, kein Aussehen. */
        val personality: Personality = Personality.DEFAULT,
        /** Aktive Cheats (v0.18.5, alter Client: keine). */
        val cheats: Set<Cheat> = emptySet(),
        /** Automatischer Letzten-Cheat (nur Anzeige). */
        val lastPlaceCheat: Cheat? = null
    )

    data class SnapPlayer(
        val id: Int,
        val x: Double,
        val y: Double,
        val vx: Double,
        val vy: Double,
        val role: Role,
        val score: Double,
        val immune: Boolean,
        val slowed: Boolean,
        /** Sekunden, bis der Dash wieder bereit ist (0 = bereit). */
        val dashReadyIn: Double,
        /**
         * Bombenfangen: Dringlichkeit der Bombe 0..1 (nur für die
         * Blinkfrequenz am Träger, keine Sekundenanzeige).
         */
        val bombUrgency: Double = 0.0,
        /** Freimal-Schutz aktiv (alter Host: false). */
        val islandProtected: Boolean = false,
        /** Rest-Schutzzeit auf dem Freimal in Sekunden. */
        val islandProtectionLeft: Double = 0.0,
        /** Rest-Abklingzeit des Freimals in Sekunden. */
        val islandCooldownLeft: Double = 0.0,
        /** Restzeit Turbo-Schuh in Sekunden (0 = keiner). */
        val turboLeft: Double = 0.0,
        /** Restzeit Doppelpunkte in Sekunden (0 = keine). */
        val doublePointsLeft: Double = 0.0,
        /** Schutzschild bereit (alter Host: false). */
        val hasShield: Boolean = false,
        /** Getragenes besonderes Item (Naschen, alter Host: null). */
        val carriedTreat: SnackKind? = null,
        /** Wirkende Cheats inkl. Letzten-Cheat (Maske). */
        val cheats: Set<Cheat> = emptySet(),
        val lastPlaceCheat: Cheat? = null
    )

    /** Leckerei im Snapshot (Naschen, alter Host: keine). */
    data class SnackSnapshot(
        val id: Int,
        val pos: Vec2,
        val kind: SnackKind,
        val remainingSeconds: Double,
        /** Gefallenes Item (klaubar, 5 Punkte). */
        val dropped: Boolean = false
    )

    /** Power-up-Sternchen im Snapshot (Position, Art, Restzeit). */
    data class PowerUpSnapshot(
        val pos: Vec2,
        val kind: PowerUpKind,
        val remainingSeconds: Double
    )

    data class Snapshot(
        val time: Double,
        val timeLeft: Double,
        /** Aktueller Feldradius (schrumpft ggf. mit der Zeit). */
        val fieldRadius: Double,
        val players: List<SnapPlayer>,
        /** Modifier dieser Runde (alter Host: keine). */
        val modifiers: ModifierSettings = ModifierSettings.NONE,
        /** Basis-Feldradius ohne Schrumpfen (alter Host: wie oben). */
        val baseFieldRadius: Double = 0.0,
        /** Freimal-Insel (null = kein Freimal/alter Host). */
        val safeIsland: SafeIsland? = null,
        /** Hindernisse (leer = keine/alter Host). */
        val obstacles: List<Obstacle> = emptyList(),
        /** Aktuelles Sternchen (null = keins da). */
        val powerUp: PowerUpSnapshot? = null,
        /** Leckereien auf dem Feld (Naschen, leer = keine). */
        val snacks: List<SnackSnapshot> = emptyList(),
        /** Spuren je Spieler-ID (Cheat, alter Host: leer). */
        val trails: Map<Int, List<Vec2>> = emptyMap(),
        /** Host-Cheat-Schalter der Runde. */
        val cheatsEnabled: Boolean = true,
        /** Host-chosen arena form (v0.21.0, old host: rectangular). */
        val arenaForm: ArenaForm = ArenaForm.DEFAULT
    )

    data class RankEntry(
        val id: Int,
        val score: Double,
        /** Kronenklau-Statistik fürs Podium (optional). */
        val crownSeconds: Double = 0.0,
        val crownSteals: Int = 0,
        /** Rundenstatistik für Titel/Sticker (v0.8.0, optional). */
        val catches: Int = 0,
        val frees: Int = 0,
        val bombPasses: Int = 0,
        val bombExplosions: Int = 0,
        val dashes: Int = 0,
        /** Naschen-Statistik (v0.9.0, optional). */
        val snacksEaten: Int = 0,
        val snackPoints: Double = 0.0,
        val treatsCollected: Int = 0,
        val treatsStolen: Int = 0,
        /**
         * Eingefrorene Identität fürs Podium (v0.13.0):
         * Name/Figur/Bot bleiben in der Auswertung sichtbar,
         * auch wenn der Spieler die App nach Rundenende
         * verlässt. Alter Host sendet nichts (null).
         */
        val name: String? = null,
        val figure: FigureConfig? = null,
        val isBot: Boolean = false,
        /** Versteinert-Zähler (v0.18.4, alter Host: 0). */
        val freezes: Int = 0
    )

    sealed interface Message {
        data class Hello(
            val name: String,
            val figure: FigureConfig,
            val catchEffect: CatchEffect = CatchEffect(),
            val personality: Personality = Personality.DEFAULT,
            val cheats: Set<Cheat> = emptySet()
        ) : Message
        data class Input(val x: Double, val y: Double, val dash: Boolean) : Message
        data object Bye : Message

        /**
         * Ping-Messung Client -> Host (v0.18.4): [seq] laufende
         * Nummer, [lastRttMs] zuletzt gemessene Laufzeit des
         * Clients (-1 = noch keine), damit der Host den
         * langsamsten Client anzeigen kann.
         */
        data class Ping(val seq: Long, val lastRttMs: Int = -1) : Message

        /** Host antwortet sofort mit gleicher [seq]. */
        data class Pong(val seq: Long) : Message

        data class Welcome(val playerId: Int, val roomCode: String) : Message
        data class Lobby(
            val roundSeconds: Int,
            val botCount: Int,
            val players: List<NetPlayer>,
            /** Bot-Stärke des Hosts (nur Anzeige für Clients). */
            val botSkill: BotSkill = BotSkill.FLOTT,
            /** Gewählter Spielmodus des Hosts (kann Party-Mix sein). */
            val mode: GameModeType = GameModeType.CLASSIC,
            /** Party-Mix: laufende Rundennummer (0 = keine Party). */
            val partyRound: Int = 0,
            /** Party-Mix: Modus der laufenden Runde. */
            val roundMode: GameModeType = GameModeType.CLASSIC,
            /** Gewählte Modifier des Hosts (alter Host: keine). */
            val modifiers: ModifierSettings = ModifierSettings.NONE,
            /** Host: Cheats erlaubt? (alter Host: ja) */
            val cheatsEnabled: Boolean = true,
            /** Host-chosen arena form (v0.21.0). */
            val arenaForm: ArenaForm = ArenaForm.DEFAULT,
            /** Host-chosen start role player, null = random. */
            val startRolePlayerId: Int? = null
        ) : Message

        data class Start(
            val roundSeconds: Int,
            val fieldRadius: Double,
            /** Modus dieser Runde (bei Party-Mix der echte Modus). */
            val mode: GameModeType = GameModeType.CLASSIC,
            /** Party-Mix: Rundennummer (0 = keine Party). */
            val partyRound: Int = 0,
            /** Gewählter Modus (Party-Mix erkennen). */
            val selectedMode: GameModeType = GameModeType.CLASSIC,
            /**
             * Start-Countdown in Sekunden (3 = „3…2…1…Los!“).
             * Alter Host sendet nichts = 0, Runde startet sofort.
             */
            val countdownSeconds: Double = 0.0,
            /** Modifier dieser Runde (alter Host: keine). */
            val modifiers: ModifierSettings = ModifierSettings.NONE,
            /** Basis-Feldradius ohne Schrumpfen (alter Host: 0). */
            val baseFieldRadius: Double = 0.0,
            /** Freimal-Insel dieser Runde (null = keins). */
            val safeIsland: SafeIsland? = null,
            /** Hindernisse dieser Runde (leer = keine). */
            val obstacles: List<Obstacle> = emptyList(),
            /** Host-chosen arena form (v0.21.0). */
            val arenaForm: ArenaForm = ArenaForm.DEFAULT,
            /** Host-chosen start role player, null = random. */
            val startRolePlayerId: Int? = null
        ) : Message

        data class Snap(val snapshot: Snapshot) : Message

        /** Fang/Infektion/Versteinern; Effekt kommt aus den Spielerdaten. */
        data class Caught(
            val catcherId: Int,
            val caughtId: Int,
            /** Versteinern (v0.18.4, optional ans Ende). */
            val frozen: Boolean = false
        ) : Message

        /** Versteinerter befreit (alter Client ignoriert die Zeile). */
        data class Freed(val rescuerId: Int, val freedId: Int) : Message

        /** Krone geklaut (alter Client ignoriert die Zeile). */
        data class CrownStolen(val thiefId: Int, val victimId: Int) : Message

        /** Bombe weitergegeben (alter Client ignoriert die Zeile). */
        data class BombPassed(val fromId: Int, val toId: Int) : Message

        /** Bombe explodiert: 💣-Animation am Träger. */
        data class BombExploded(val playerId: Int) : Message

        /** Power-up eingesammelt (alter Client ignoriert die Zeile). */
        data class PowerUpCollected(
            val playerId: Int,
            val kind: PowerUpKind
        ) : Message

        /** Schild-Abpraller (alter Client ignoriert die Zeile). */
        data class ShieldBlocked(
            val attackerId: Int,
            val victimId: Int
        ) : Message

        /** Leckerei genascht (alter Client ignoriert die Zeile). */
        data class SnackEaten(
            val playerId: Int,
            val kind: SnackKind,
            val points: Double
        ) : Message

        /** Besonderes Item aufgehoben (alter Client ignoriert). */
        data class TreatPickedUp(
            val playerId: Int,
            val kind: SnackKind,
            val points: Double,
            val stolen: Boolean
        ) : Message

        /** Besonderes Item verloren (alter Client ignoriert). */
        data class TreatDropped(
            val playerId: Int,
            val kind: SnackKind
        ) : Message

        data class End(
            val ranking: List<RankEntry>,
            val endReason: EndReason = EndReason.TIME_UP,
            /** Modus dieser Runde. */
            val mode: GameModeType = GameModeType.CLASSIC,
            /** Party-Mix: Gesamtrangliste (leer = keine Party). */
            val totalRanking: List<RankEntry> = emptyList(),
            /** Party-Mix: Rundennummer (0 = keine Party). */
            val partyRound: Int = 0,
            /** Party-Mix: angekündigter nächster Modus. */
            val nextMode: GameModeType? = null
        ) : Message
        data object ToLobby : Message
        data class Error(val text: String) : Message
        data object HostBye : Message
    }

    // ---------- Kodieren ----------

    fun encode(message: Message): String = when (message) {
        is Message.Hello ->
            "HELLO|$VERSION|${b64(message.name)}|" +
                "${encodeFigure(message.figure, message.personality)}" +
                "|${encodeEffect(message.catchEffect)}|${message.cheats.toCheatMask()}"

        is Message.Input ->
            "INPUT|${fmt(message.x)}|${fmt(message.y)}|${if (message.dash) 1 else 0}"

        Message.Bye -> "BYE"

        is Message.Ping ->
            "PING|${message.seq}|${message.lastRttMs.coerceIn(-1, 9999)}"

        is Message.Pong -> "PONG|${message.seq}"

        is Message.Welcome -> "WELCOME|${message.playerId}|${b64(message.roomCode)}"

        is Message.Lobby -> buildString {
            append("LOBBY|").append(message.roundSeconds).append('|').append(message.botCount)
            append('|').append(message.players.joinToString(";") { encodeNetPlayer(it) })
            append('|').append(message.botSkill.ordinal)
            append('|').append(message.mode.ordinal)
            append('|').append(message.partyRound)
            append('|').append(message.roundMode.ordinal)
            append('|').append(message.modifiers.toMask())
            append('|').append(if (message.cheatsEnabled) 1 else 0)
            append('|').append(message.arenaForm.ordinal)
            append('|').append(message.startRolePlayerId ?: -1)
        }

        is Message.Start ->
            "START|${message.roundSeconds}|${fmt(message.fieldRadius)}" +
                "|${message.mode.ordinal}|${message.partyRound}" +
                "|${message.selectedMode.ordinal}" +
                "|${fmt(message.countdownSeconds.coerceIn(0.0, 10.0))}" +
                "|${message.modifiers.toMask()}" +
                "|${fmt(message.baseFieldRadius)}" +
                "|${encodeIsland(message.safeIsland)}" +
                "|${encodeObstacles(message.obstacles)}" +
                "|${message.arenaForm.ordinal}" +
                "|${message.startRolePlayerId ?: -1}"

        is Message.Snap -> buildString {
            val s = message.snapshot
            append("SNAP|").append(fmt(s.time)).append('|').append(fmt(s.timeLeft))
            append('|').append(fmt(s.fieldRadius)).append('|')
            append(s.players.joinToString(";") { p ->
                listOf(
                    p.id.toString(), fmt(p.x), fmt(p.y), fmt(p.vx), fmt(p.vy),
                    p.role.ordinal.toString(), fmt(p.score),
                    if (p.immune) "1" else "0",
                    if (p.slowed) "1" else "0",
                    fmt(p.dashReadyIn),
                    fmt(p.bombUrgency.coerceIn(0.0, 1.0)),
                    // Modifier-Zustände hinten dran: alter
                    // Client liest nur bis zur Dringlichkeit.
                    if (p.islandProtected) "1" else "0",
                    fmt(p.islandProtectionLeft.coerceAtLeast(0.0)),
                    fmt(p.islandCooldownLeft.coerceAtLeast(0.0)),
                    fmt(p.turboLeft.coerceAtLeast(0.0)),
                    fmt(p.doublePointsLeft.coerceAtLeast(0.0)),
                    if (p.hasShield) "1" else "0",
                    // Getragenes Item hinten dran: alter
                    // Client liest nur bis zum Schild.
                    (p.carriedTreat?.ordinal ?: -1).toString(),
                    p.cheats.toCheatMask().toString(),
                    (p.lastPlaceCheat?.ordinal ?: -1).toString()
                ).joinToString(",")
            })
            // Arena-Zusatzfelder: alter Client ignoriert sie.
            append('|').append(s.modifiers.toMask())
            append('|').append(fmt(s.baseFieldRadius))
            append('|').append(encodeIsland(s.safeIsland))
            append('|').append(encodeObstacles(s.obstacles))
            append('|').append(encodePowerUp(s.powerUp))
            // Leckereien hinten dran: alter Client ignoriert sie.
            append('|').append(encodeSnacks(s.snacks))
            append('|').append(encodeTrails(s.trails))
            append('|').append(if (s.cheatsEnabled) 1 else 0)
            append('|').append(s.arenaForm.ordinal)
        }

        is Message.Caught -> "EVENT|CAUGHT|${message.catcherId}|" +
            "${message.caughtId}" +
            if (message.frozen) "|FROZEN" else ""

        is Message.Freed -> "EVENT|FREED|${message.rescuerId}|${message.freedId}"

        is Message.CrownStolen ->
            "EVENT|CROWN|${message.thiefId}|${message.victimId}"

        is Message.BombPassed ->
            "EVENT|BOMB|${message.fromId}|${message.toId}"

        is Message.BombExploded ->
            "EVENT|BOOM|${message.playerId}|${message.playerId}"

        is Message.PowerUpCollected ->
            "EVENT|POWERUP|${message.playerId}|${message.kind.ordinal}"

        is Message.ShieldBlocked ->
            "EVENT|SHIELD|${message.attackerId}|${message.victimId}"

        is Message.SnackEaten ->
            "EVENT|SNACK|${message.playerId}|${message.kind.ordinal}" +
                "|${fmt(message.points)}"

        is Message.TreatPickedUp ->
            "EVENT|TREAT|${message.playerId}|${message.kind.ordinal}" +
                "|${fmt(message.points)}|${if (message.stolen) 1 else 0}"

        is Message.TreatDropped ->
            "EVENT|DROP|${message.playerId}|${message.kind.ordinal}"

        is Message.End -> buildString {
            append("END|")
            append(message.ranking.joinToString(";") { encodeRankEntry(it) })
            append('|').append(message.endReason.ordinal)
            append('|').append(message.mode.ordinal)
            append('|').append(
                message.totalRanking.joinToString(";") { encodeRankEntry(it) }
            )
            append('|').append(message.partyRound)
            append('|').append(message.nextMode?.ordinal ?: -1)
        }

        Message.ToLobby -> "TOLOBBY"
        is Message.Error -> "ERROR|${b64(message.text)}"
        Message.HostBye -> "HOSTBYE"
    }

    // ---------- Dekodieren (null bei kaputter Zeile, nie Exception) ----------

    fun decode(line: String): Message? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split("|")
        return try {
            when (parts[0]) {
                "HELLO" -> {
                    if (parts.size < 4) return null
                    val version = parts[1].toIntOrNull() ?: return null
                    if (version != VERSION) return null
                    Message.Hello(
                        unb64(parts[2]),
                        decodeFigure(parts[3]) ?: return null,
                        decodeEffect(parts.getOrNull(4)),
                        decodePersonality(parts[3]),
                        Cheat.fromMask(parts.getOrNull(5)?.toIntOrNull())
                    )
                }

                "INPUT" -> {
                    if (parts.size < 4) return null
                    Message.Input(
                        x = parts[1].toDouble(),
                        y = parts[2].toDouble(),
                        dash = parts[3] == "1"
                    )
                }

                "BYE" -> Message.Bye

                "PING" -> {
                    if (parts.size < 2) return null
                    Message.Ping(
                        seq = parts[1].toLongOrNull() ?: return null,
                        // Feld 2 optional: alter Client ohne Wert.
                        lastRttMs = parts.getOrNull(2)?.toIntOrNull()
                            ?.coerceIn(-1, 9999) ?: -1
                    )
                }

                "PONG" -> {
                    if (parts.size < 2) return null
                    Message.Pong(parts[1].toLongOrNull() ?: return null)
                }

                "WELCOME" -> {
                    if (parts.size < 3) return null
                    Message.Welcome(parts[1].toInt(), unb64(parts[2]))
                }

                "LOBBY" -> {
                    if (parts.size < 4) return null
                    val players = if (parts[3].isEmpty()) {
                        emptyList()
                    } else {
                        parts[3].split(";").map { decodeNetPlayer(it) ?: return null }
                    }
                    // Feld 4 (Bot-Stärke) ist optional: alte Hosts
                    // senden es nicht, kaputte Werte fallen auf FLOTT zurück.
                    val botSkill = parts.getOrNull(4)?.toIntOrNull()
                        ?.let { ordinal -> BotSkill.entries.getOrNull(ordinal) }
                        ?: BotSkill.FLOTT
                    // Feld 5 (Modus) optional: alter Host = Klassisch.
                    val mode = GameModeType.fromOrdinal(
                        parts.getOrNull(5)?.toIntOrNull()
                    )
                    // Felder 6/7 (Party) optional.
                    val partyRound = parts.getOrNull(6)?.toIntOrNull()
                        ?.coerceAtLeast(0) ?: 0
                    val roundMode = GameModeType.fromOrdinal(
                        parts.getOrNull(7)?.toIntOrNull()
                    )
                    // Feld 8 (Modifier-Maske) optional: alter
                    // Host = keine Modifier.
                    val modifiers = ModifierSettings.fromMask(
                        parts.getOrNull(8)?.toIntOrNull()
                    )
                    Message.Lobby(
                        parts[1].toInt(), parts[2].toInt(), players,
                        botSkill, mode, partyRound, roundMode,
                        modifiers,
                        cheatsEnabled =
                            parts.getOrNull(9) != "0",
                        arenaForm = ArenaForm.fromOrdinal(
                            parts.getOrNull(10)?.toIntOrNull()
                        ),
                        startRolePlayerId = parts.getOrNull(11)
                            ?.toIntOrNull()?.takeIf { it >= 0 }
                    )
                }

                "START" -> {
                    if (parts.size < 3) return null
                    val startMode = GameModeType.fromOrdinal(
                        parts.getOrNull(3)?.toIntOrNull()
                    )
                    Message.Start(
                        parts[1].toInt(),
                        parts[2].toDouble(),
                        startMode,
                        partyRound = parts.getOrNull(4)?.toIntOrNull()
                            ?.coerceAtLeast(0) ?: 0,
                        selectedMode = if (parts.getOrNull(5) != null) {
                            GameModeType.fromOrdinal(parts[5].toIntOrNull())
                        } else {
                            startMode
                        },
                        // Feld 6 (Countdown) optional: alter Host = 0.
                        countdownSeconds = parts.getOrNull(6)
                            ?.toDoubleOrNull()
                            ?.takeIf { it.isFinite() }
                            ?.coerceIn(0.0, 10.0) ?: 0.0,
                        // Felder 7-10 (Modifier/Arena) optional:
                        // alter Host = keine Modifier.
                        modifiers = ModifierSettings.fromMask(
                            parts.getOrNull(7)?.toIntOrNull()
                        ),
                        baseFieldRadius = parts.getOrNull(8)
                            ?.toDoubleOrNull()
                            ?.takeIf { it.isFinite() && it > 0.0 }
                            ?: 0.0,
                        safeIsland = decodeIsland(parts.getOrNull(9)),
                        obstacles = decodeObstacles(parts.getOrNull(10)),
                        arenaForm = ArenaForm.fromOrdinal(
                            parts.getOrNull(11)?.toIntOrNull()
                        ),
                        startRolePlayerId = parts.getOrNull(12)
                            ?.toIntOrNull()?.takeIf { it >= 0 }
                    )
                }

                "SNAP" -> {
                    if (parts.size < 5) return null
                    val players = if (parts[4].isEmpty()) {
                        emptyList()
                    } else {
                        parts[4].split(";").map { entry ->
                            val f = entry.split(",")
                            if (f.size < 10) return null
                            SnapPlayer(
                                id = f[0].toInt(),
                                x = f[1].toDouble(),
                                y = f[2].toDouble(),
                                vx = f[3].toDouble(),
                                vy = f[4].toDouble(),
                                role = Role.entries.getOrElse(f[5].toInt()) { Role.RUNNER },
                                score = f[6].toDouble(),
                                immune = f[7] == "1",
                                slowed = f[8] == "1",
                                dashReadyIn = f[9].toDouble(),
                                // Feld 10 (Bomben-Dringlichkeit)
                                // optional: alter Host = 0.
                                bombUrgency = f.getOrNull(10)
                                    ?.toDoubleOrNull()
                                    ?.coerceIn(0.0, 1.0) ?: 0.0,
                                // Felder 11-16 (Modifier) optional:
                                // alter Host = keine Effekte.
                                islandProtected = f.getOrNull(11) == "1",
                                islandProtectionLeft =
                                    decodeSeconds(f.getOrNull(12)),
                                islandCooldownLeft =
                                    decodeSeconds(f.getOrNull(13)),
                                turboLeft = decodeSeconds(f.getOrNull(14)),
                                doublePointsLeft =
                                    decodeSeconds(f.getOrNull(15)),
                                hasShield = f.getOrNull(16) == "1",
                                // Feld 17 (getragenes Item)
                                // optional: alter Host = keins.
                                carriedTreat = f.getOrNull(17)
                                    ?.toIntOrNull()
                                    ?.takeIf { it >= 0 }
                                    ?.let {
                                        SnackKind.entries
                                            .getOrNull(it)
                                    }
                                    ?.takeIf { it.special },
                                cheats = Cheat.fromMask(
                                    f.getOrNull(18)?.toIntOrNull()
                                ),
                                lastPlaceCheat = f.getOrNull(19)
                                    ?.toIntOrNull()
                                    ?.takeIf { it >= 0 }
                                    ?.let { Cheat.entries.getOrNull(it) }
                            )
                        }
                    }
                    val fieldRadius = parts[3].toDouble()
                    Message.Snap(
                        Snapshot(
                            time = parts[1].toDouble(),
                            timeLeft = parts[2].toDouble(),
                            fieldRadius = fieldRadius,
                            players = players,
                            // Felder 5-9 (Modifier/Arena) optional:
                            // alter Host = keine Modifier, Basis
                            // ist dann der aktuelle Radius.
                            modifiers = ModifierSettings.fromMask(
                                parts.getOrNull(5)?.toIntOrNull()
                            ),
                            baseFieldRadius = parts.getOrNull(6)
                                ?.toDoubleOrNull()
                                ?.takeIf { it.isFinite() && it > 0.0 }
                                ?: fieldRadius,
                            safeIsland =
                                decodeIsland(parts.getOrNull(7)),
                            obstacles =
                                decodeObstacles(parts.getOrNull(8)),
                            powerUp =
                                decodePowerUp(parts.getOrNull(9)),
                            // Feld 10 (Leckereien) optional:
                            // alter Host = keine.
                            snacks =
                                decodeSnacks(parts.getOrNull(10)),
                            trails =
                                decodeTrails(parts.getOrNull(11)),
                            cheatsEnabled =
                                parts.getOrNull(12) != "0",
                            arenaForm = ArenaForm.fromOrdinal(
                                parts.getOrNull(13)?.toIntOrNull()
                            )
                        )
                    )
                }

                "EVENT" -> {
                    if (parts.size < 4) return null
                    when (parts[1]) {
                        "CAUGHT" -> Message.Caught(
                            parts[2].toInt(), parts[3].toInt(),
                            frozen = parts.getOrNull(4) == "FROZEN"
                        )
                        "FREED" -> Message.Freed(parts[2].toInt(), parts[3].toInt())
                        "CROWN" -> Message.CrownStolen(parts[2].toInt(), parts[3].toInt())
                        "BOMB" -> Message.BombPassed(parts[2].toInt(), parts[3].toInt())
                        "BOOM" -> Message.BombExploded(parts[2].toInt())
                        "POWERUP" -> {
                            val kind = parts[3].toIntOrNull()
                                ?.let { PowerUpKind.entries.getOrNull(it) }
                                ?: return null
                            Message.PowerUpCollected(
                                parts[2].toInt(), kind
                            )
                        }
                        "SHIELD" -> Message.ShieldBlocked(
                            parts[2].toInt(), parts[3].toInt()
                        )
                        "SNACK" -> Message.SnackEaten(
                            parts[2].toInt(),
                            SnackKind.fromOrdinal(
                                parts[3].toIntOrNull()
                            ),
                            parts.getOrNull(4)?.toDoubleOrNull()
                                ?.takeIf { it.isFinite() } ?: 0.0
                        )
                        "TREAT" -> Message.TreatPickedUp(
                            parts[2].toInt(),
                            SnackKind.fromOrdinal(
                                parts[3].toIntOrNull()
                            ),
                            parts.getOrNull(4)?.toDoubleOrNull()
                                ?.takeIf { it.isFinite() } ?: 0.0,
                            stolen = parts.getOrNull(5) == "1"
                        )
                        "DROP" -> Message.TreatDropped(
                            parts[2].toInt(),
                            SnackKind.fromOrdinal(
                                parts[3].toIntOrNull()
                            )
                        )
                        // Unbekannte Events ignorieren (neuerer Host).
                        else -> null
                    }
                }

                "END" -> {
                    if (parts.size < 2) return null
                    val ranking = decodeRanking(parts[1]) ?: return null
                    // Felder 2/3 (Endgrund/Modus) optional: alter
                    // Host = „Zeit um“, Klassisch.
                    val endReason = parts.getOrNull(2)?.toIntOrNull()
                        ?.let { ordinal -> EndReason.entries.getOrNull(ordinal) }
                        ?: EndReason.TIME_UP
                    val mode = GameModeType.fromOrdinal(
                        parts.getOrNull(3)?.toIntOrNull()
                    )
                    // Felder 4-6 (Party) optional.
                    val totalRanking = parts.getOrNull(4)
                        ?.let { decodeRanking(it) } ?: emptyList()
                    val partyRound = parts.getOrNull(5)?.toIntOrNull()
                        ?.coerceAtLeast(0) ?: 0
                    val nextMode = parts.getOrNull(6)?.toIntOrNull()
                        ?.takeIf { it >= 0 }
                        ?.let { GameModeType.entries.getOrNull(it) }
                    Message.End(
                        ranking, endReason, mode,
                        totalRanking, partyRound, nextMode
                    )
                }

                "TOLOBBY" -> Message.ToLobby
                "ERROR" -> if (parts.size < 2) null else Message.Error(unb64(parts[1]))
                "HOSTBYE" -> Message.HostBye
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    // ---------- Helfer ----------

    /** Sekunden-Feld sicher lesen (fehlend/kaputt = 0, nie negativ). */
    private fun decodeSeconds(text: String?): Double =
        text?.toDoubleOrNull()
            ?.takeIf { it.isFinite() }
            ?.coerceIn(0.0, 3600.0) ?: 0.0

    /** Insel als "x,y,radius", "-" = keine. */
    private fun encodeIsland(island: SafeIsland?): String =
        if (island == null) {
            "-"
        } else {
            listOf(
                fmt(island.pos.x), fmt(island.pos.y),
                fmt(island.radius)
            ).joinToString(",")
        }

    private fun decodeIsland(text: String?): SafeIsland? {
        if (text.isNullOrEmpty() || text == "-") return null
        val f = text.split(",")
        if (f.size < 3) return null
        val x = f[0].toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return null
        val y = f[1].toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return null
        val radius = f[2].toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0.0 } ?: return null
        return SafeIsland(Vec2(x, y), radius.coerceIn(1.0, 40.0))
    }

    /** Hindernisse als "x,y,radius,art;...", "-" = keine. */
    private fun encodeObstacles(obstacles: List<Obstacle>): String =
        if (obstacles.isEmpty()) {
            "-"
        } else {
            obstacles.joinToString(";") { obstacle ->
                listOf(
                    fmt(obstacle.pos.x), fmt(obstacle.pos.y),
                    fmt(obstacle.radius),
                    obstacle.kind.ordinal.toString()
                ).joinToString(",")
            }
        }

    private fun decodeObstacles(text: String?): List<Obstacle> {
        if (text.isNullOrEmpty() || text == "-") return emptyList()
        // Kaputte Einträge überspringen statt Snapshot zu verlieren.
        return text.split(";").mapNotNull { entry ->
            val f = entry.split(",")
            if (f.size < 4) return@mapNotNull null
            val x = f[0].toDoubleOrNull()?.takeIf { it.isFinite() }
                ?: return@mapNotNull null
            val y = f[1].toDoubleOrNull()?.takeIf { it.isFinite() }
                ?: return@mapNotNull null
            val radius = f[2].toDoubleOrNull()
                ?.takeIf { it.isFinite() && it > 0.0 }
                ?: return@mapNotNull null
            val kind = f[3].toIntOrNull()
                ?.let { ObstacleKind.entries.getOrNull(it) }
                ?: ObstacleKind.TREE
            Obstacle(Vec2(x, y), radius.coerceIn(1.0, 30.0), kind)
        }
    }

    /** Sternchen als "x,y,art,restsekunden", "-" = keins. */
    private fun encodePowerUp(powerUp: PowerUpSnapshot?): String =
        if (powerUp == null) {
            "-"
        } else {
            listOf(
                fmt(powerUp.pos.x), fmt(powerUp.pos.y),
                powerUp.kind.ordinal.toString(),
                fmt(powerUp.remainingSeconds.coerceAtLeast(0.0))
            ).joinToString(",")
        }

    private fun decodePowerUp(text: String?): PowerUpSnapshot? {
        if (text.isNullOrEmpty() || text == "-") return null
        val f = text.split(",")
        if (f.size < 4) return null
        val x = f[0].toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return null
        val y = f[1].toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return null
        val kind = f[2].toIntOrNull()
            ?.let { PowerUpKind.entries.getOrNull(it) } ?: return null
        return PowerUpSnapshot(
            Vec2(x, y), kind, decodeSeconds(f[3])
        )
    }

    /** Leckereien als "id,art,x,y,rest,gefallen;...", "-" = keine. */
    private fun encodeSnacks(snacks: List<SnackSnapshot>): String =
        if (snacks.isEmpty()) {
            "-"
        } else {
            snacks.joinToString(";") { snack ->
                listOf(
                    snack.id.toString(),
                    snack.kind.ordinal.toString(),
                    fmt(snack.pos.x), fmt(snack.pos.y),
                    fmt(snack.remainingSeconds.coerceAtLeast(0.0)),
                    if (snack.dropped) "1" else "0"
                ).joinToString(",")
            }
        }

    private fun decodeSnacks(text: String?): List<SnackSnapshot> {
        if (text.isNullOrEmpty() || text == "-") return emptyList()
        // Kaputte Einträge überspringen statt Snapshot zu verlieren.
        return text.split(";").mapNotNull { entry ->
            val f = entry.split(",")
            if (f.size < 5) return@mapNotNull null
            val id = f[0].toIntOrNull() ?: return@mapNotNull null
            val kind = f[1].toIntOrNull()
                ?.let { SnackKind.entries.getOrNull(it) }
                ?: return@mapNotNull null
            val x = f[2].toDoubleOrNull()?.takeIf { it.isFinite() }
                ?: return@mapNotNull null
            val y = f[3].toDoubleOrNull()?.takeIf { it.isFinite() }
                ?: return@mapNotNull null
            SnackSnapshot(
                id = id,
                pos = Vec2(x, y),
                kind = kind,
                remainingSeconds = decodeSeconds(f[4]),
                dropped = f.getOrNull(5) == "1"
            )
        }
    }


    /** Spuren als "id:x:y:x:y;...", "-" = keine. */
    private fun encodeTrails(trails: Map<Int, List<Vec2>>): String {
        val entries = trails.filterValues { it.size >= 2 }
        if (entries.isEmpty()) return "-"
        return entries.entries.joinToString(";") { (id, points) ->
            (listOf(id.toString()) + points.flatMap {
                listOf(fmt(it.x), fmt(it.y))
            }).joinToString(":")
        }
    }

    private fun decodeTrails(text: String?): Map<Int, List<Vec2>> {
        if (text.isNullOrEmpty() || text == "-") return emptyMap()
        return text.split(";").mapNotNull { entry ->
            val f = entry.split(":")
            val id = f.firstOrNull()?.toIntOrNull()
                ?: return@mapNotNull null
            val nums = f.drop(1).mapNotNull {
                it.toDoubleOrNull()?.takeIf { v -> v.isFinite() }
            }
            if (nums.size < 4) return@mapNotNull null
            id to nums.chunked(2).mapNotNull {
                if (it.size == 2) Vec2(it[0], it[1]) else null
            }
        }.toMap()
    }

    private fun encodeRankEntry(entry: RankEntry): String = listOf(
        entry.id.toString(),
        fmt(entry.score),
        fmt(entry.crownSeconds),
        entry.crownSteals.toString(),
        entry.catches.toString(),
        entry.frees.toString(),
        entry.bombPasses.toString(),
        entry.bombExplosions.toString(),
        entry.dashes.toString(),
        entry.snacksEaten.toString(),
        fmt(entry.snackPoints),
        entry.treatsCollected.toString(),
        entry.treatsStolen.toString(),
        // Identität hinten dran: alter Client ignoriert sie.
        entry.name?.let { b64(it) } ?: "-",
        entry.figure?.let { encodeFigure(it) } ?: "-",
        if (entry.isBot) "1" else "0",
        // Hinten dran: alter Client ignoriert das Feld.
        entry.freezes.toString()
    ).joinToString(",")

    private fun decodeRanking(text: String): List<RankEntry>? {
        if (text.isEmpty()) return emptyList()
        return text.split(";").map { entry ->
            val f = entry.split(",")
            if (f.size < 2) return null
            RankEntry(
                id = f[0].toInt(),
                score = f[1].toDouble(),
                crownSeconds = f.getOrNull(2)?.toDoubleOrNull() ?: 0.0,
                crownSteals = f.getOrNull(3)?.toIntOrNull() ?: 0,
                catches = f.getOrNull(4)?.toIntOrNull() ?: 0,
                frees = f.getOrNull(5)?.toIntOrNull() ?: 0,
                bombPasses = f.getOrNull(6)?.toIntOrNull() ?: 0,
                bombExplosions = f.getOrNull(7)?.toIntOrNull() ?: 0,
                dashes = f.getOrNull(8)?.toIntOrNull() ?: 0,
                snacksEaten = f.getOrNull(9)?.toIntOrNull() ?: 0,
                snackPoints = f.getOrNull(10)?.toDoubleOrNull() ?: 0.0,
                treatsCollected = f.getOrNull(11)?.toIntOrNull() ?: 0,
                treatsStolen = f.getOrNull(12)?.toIntOrNull() ?: 0,
                name = f.getOrNull(13)
                    ?.takeIf { it != "-" && it.isNotEmpty() }
                    ?.let { unb64(it) },
                figure = f.getOrNull(14)
                    ?.takeIf { it != "-" }
                    ?.let { decodeFigure(it) },
                isBot = f.getOrNull(15) == "1",
                freezes = f.getOrNull(16)?.toIntOrNull()
                    ?.coerceAtLeast(0) ?: 0
            )
        }
    }

    private fun encodeNetPlayer(p: NetPlayer): String = listOf(
        p.id.toString(),
        b64(p.name),
        encodeFigure(p.figure, p.personality),
        if (p.isBot) "1" else "0",
        if (p.isHost) "1" else "0",
        // Fang-Effekt hinten dran: alter Client ignoriert ihn.
        encodeEffect(p.catchEffect),
        p.cheats.toCheatMask().toString(),
        (p.lastPlaceCheat?.ordinal ?: -1).toString()
    ).joinToString(",")

    private fun decodeNetPlayer(entry: String): NetPlayer? {
        val f = entry.split(",")
        if (f.size < 5) return null
        val id = f[0].toIntOrNull() ?: return null
        // Figur steht in f[2] und enthält selbst keine Kommas (Punkte).
        val figure = decodeFigure(f[2]) ?: return null
        return NetPlayer(
            id = id,
            name = unb64(f[1]),
            figure = figure,
            isBot = f[3] == "1",
            isHost = f[4] == "1",
            catchEffect = decodeEffect(f.getOrNull(5)),
            personality = decodePersonality(f[2]),
            cheats = Cheat.fromMask(f.getOrNull(6)?.toIntOrNull()),
            lastPlaceCheat = f.getOrNull(7)?.toIntOrNull()
                ?.takeIf { it >= 0 }
                ?.let { Cheat.entries.getOrNull(it) }
        )
    }

    /**
     * Figur als "farbe.shape.ears.eyes.mouth.acc1.acc2…"
     * (Ordinals) – das ist allein das Aussehen, wie vom
     * Spieler konfiguriert. Mehrere Accessoires stehen als
     * weitere Felder hinten dran (leer = ein NONE-Feld).
     * Alte Clients lesen nur das erste Accessoire und
     * ignorieren den Rest – kein Crash, nur weniger Deko.
     *
     * Die Persönlichkeit (nur Verhalten, nie Aussehen)
     * hängt als "p<ordinal>" hinten dran, wenn angegeben.
     * Alte Clients ignorieren das Nicht-Zahl-Feld bei den
     * Accessoires und zeigen die konfigurierte Gestalt –
     * sie erfinden keine Tier-Optik dazu. Umgekehrt lesen
     * wir das alte Charakter-Feld "c<ordinal>" (v0.15.0,
     * Tier-Charakter) und mappen es auf die Persönlichkeit
     * mit gleichem Ordinal; das Aussehen kommt auch dann
     * nur aus den Gestalt-Feldern.
     */
    fun encodeFigure(
        figure: FigureConfig,
        personality: Personality? = null
    ): String {
        val accessories = figure.accessories
            .filter { it != Accessory.NONE }
            .sortedBy { it.ordinal }
            .ifEmpty { listOf(Accessory.NONE) }
        val fields = listOf(
            figure.bodyColorArgb.toString(),
            figure.bodyShape.ordinal.toString(),
            figure.ears.ordinal.toString(),
            figure.eyes.ordinal.toString(),
            figure.mouth.ordinal.toString()
        ) + accessories.map { it.ordinal.toString() }
        return (if (personality == null) {
            fields
        } else {
            fields + listOf("p" + personality.ordinal)
        }).joinToString(".")
    }

    /** Nur das Aussehen lesen; Persönlichkeit: [decodePersonality]. */
    fun decodeFigure(text: String): FigureConfig? {
        val f = text.split(".")
        val color = f.firstOrNull()?.toLongOrNull() ?: return null
        fun <T> pick(values: List<T>, index: Int, fallback: T): T {
            val ordinal = f.getOrNull(index)?.toIntOrNull() ?: return fallback
            return values.getOrElse(ordinal) { fallback }
        }
        // Ab Feld 5: ein oder mehrere Accessoire-Ordinals (altes Format
        // hatte genau eins). Kaputte/unbekannte Werte werden ignoriert,
        // fehlendes Feld bedeutet „keine Accessoires“. Die
        // Persönlichkeits-Felder "p…"/"c…" sind keine Zahlen
        // und fallen hier automatisch raus.
        val accessories = f.drop(5)
            .mapNotNull { it.toIntOrNull() }
            .mapNotNull { Accessory.entries.getOrNull(it) }
            .filter { it != Accessory.NONE }
            .toSet()
        return FigureConfig(
            bodyColorArgb = color,
            bodyShape = pick(BodyShape.entries, 1, BodyShape.ROUND),
            ears = pick(Ears.entries, 2, Ears.POINTY),
            eyes = pick(Eyes.entries, 3, Eyes.DOTS),
            mouth = pick(Mouth.entries, 4, Mouth.SMILE),
            accessories = accessories
        )
    }

    /**
     * Persönlichkeit aus dem Figur-Feld lesen: neu
     * "p<ordinal>", alt "c<ordinal>" (Tier-Charakter
     * v0.15.0, gleicher Ordinal = gemappte Persönlichkeit).
     * Fehlt/kaputt (alter Client ohne Feld): Standard.
     */
    fun decodePersonality(figureText: String): Personality {
        val fields = figureText.split(".").drop(5)
        val ordinal = fields
            .firstOrNull { it.startsWith("p") }
            ?.drop(1)?.toIntOrNull()
            ?: fields
                .firstOrNull { it.startsWith("c") }
                ?.drop(1)?.toIntOrNull()
        return Personality.fromOrdinal(ordinal)
    }

    /** Fang-Effekt als Effekt-ID (Emoji-Index). */
    fun encodeEffect(effect: CatchEffect): String =
        effect.sanitized().emojiIndex.toString()

    /**
     * Fehlend/kaputt = Standard-Effekt (⭐), nie Absturz. Altes
     * Format "emojiIndex.styleOrdinal" wird toleriert (Stil wird
     * ignoriert, die Animation kommt jetzt vom Emoji selbst).
     */
    fun decodeEffect(text: String?): CatchEffect {
        val emojiIndex = text?.split(".")?.getOrNull(0)?.toIntOrNull()
            ?: return CatchEffect()
        return CatchEffect(emojiIndex).sanitized()
    }

    private fun b64(text: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun unb64(text: String): String =
        String(Base64.getUrlDecoder().decode(text), Charsets.UTF_8)

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.3f", value)
}
