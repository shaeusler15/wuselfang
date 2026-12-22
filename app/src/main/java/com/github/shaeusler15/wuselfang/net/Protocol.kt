package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.Role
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
 * Client -> Host: HELLO, INPUT, BYE
 * Host -> Client: WELCOME, LOBBY, START, SNAP, EVENT, END, TOLOBBY,
 *                 ERROR, HOSTBYE
 */
object Protocol {
    const val VERSION = 1
    const val PORT = 47821
    const val SERVICE_TYPE = "_wuselfang._tcp"

    // ---------- Daten ----------

    data class NetPlayer(
        val id: Int,
        val name: String,
        val figure: FigureConfig,
        val isBot: Boolean,
        val isHost: Boolean,
        /** Persönlicher Fang-Effekt (für die Emoji-Animation). */
        val catchEffect: CatchEffect = CatchEffect()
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
        val bombUrgency: Double = 0.0
    )

    data class Snapshot(
        val time: Double,
        val timeLeft: Double,
        val fieldRadius: Double,
        val players: List<SnapPlayer>
    )

    data class RankEntry(
        val id: Int,
        val score: Double,
        /** Kronenklau-Statistik fürs Podium (optional). */
        val crownSeconds: Double = 0.0,
        val crownSteals: Int = 0
    )

    sealed interface Message {
        data class Hello(
            val name: String,
            val figure: FigureConfig,
            val catchEffect: CatchEffect = CatchEffect()
        ) : Message
        data class Input(val x: Double, val y: Double, val dash: Boolean) : Message
        data object Bye : Message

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
            val roundMode: GameModeType = GameModeType.CLASSIC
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
            val countdownSeconds: Double = 0.0
        ) : Message

        data class Snap(val snapshot: Snapshot) : Message

        /** Fang/Infektion/Versteinern; Effekt kommt aus den Spielerdaten. */
        data class Caught(val catcherId: Int, val caughtId: Int) : Message

        /** Versteinerter befreit (alter Client ignoriert die Zeile). */
        data class Freed(val rescuerId: Int, val freedId: Int) : Message

        /** Krone geklaut (alter Client ignoriert die Zeile). */
        data class CrownStolen(val thiefId: Int, val victimId: Int) : Message

        /** Bombe weitergegeben (alter Client ignoriert die Zeile). */
        data class BombPassed(val fromId: Int, val toId: Int) : Message

        /** Bombe explodiert: 💣-Animation am Träger. */
        data class BombExploded(val playerId: Int) : Message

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
            "HELLO|$VERSION|${b64(message.name)}|${encodeFigure(message.figure)}" +
                "|${encodeEffect(message.catchEffect)}"

        is Message.Input ->
            "INPUT|${fmt(message.x)}|${fmt(message.y)}|${if (message.dash) 1 else 0}"

        Message.Bye -> "BYE"

        is Message.Welcome -> "WELCOME|${message.playerId}|${b64(message.roomCode)}"

        is Message.Lobby -> buildString {
            append("LOBBY|").append(message.roundSeconds).append('|').append(message.botCount)
            append('|').append(message.players.joinToString(";") { encodeNetPlayer(it) })
            append('|').append(message.botSkill.ordinal)
            append('|').append(message.mode.ordinal)
            append('|').append(message.partyRound)
            append('|').append(message.roundMode.ordinal)
        }

        is Message.Start ->
            "START|${message.roundSeconds}|${fmt(message.fieldRadius)}" +
                "|${message.mode.ordinal}|${message.partyRound}" +
                "|${message.selectedMode.ordinal}" +
                "|${fmt(message.countdownSeconds.coerceIn(0.0, 10.0))}"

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
                    fmt(p.bombUrgency.coerceIn(0.0, 1.0))
                ).joinToString(",")
            })
        }

        is Message.Caught -> "EVENT|CAUGHT|${message.catcherId}|${message.caughtId}"

        is Message.Freed -> "EVENT|FREED|${message.rescuerId}|${message.freedId}"

        is Message.CrownStolen ->
            "EVENT|CROWN|${message.thiefId}|${message.victimId}"

        is Message.BombPassed ->
            "EVENT|BOMB|${message.fromId}|${message.toId}"

        is Message.BombExploded ->
            "EVENT|BOOM|${message.playerId}|${message.playerId}"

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
                        decodeEffect(parts.getOrNull(4))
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
                    Message.Lobby(
                        parts[1].toInt(), parts[2].toInt(), players,
                        botSkill, mode, partyRound, roundMode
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
                            ?.coerceIn(0.0, 10.0) ?: 0.0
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
                                    ?.coerceIn(0.0, 1.0) ?: 0.0
                            )
                        }
                    }
                    Message.Snap(
                        Snapshot(
                            time = parts[1].toDouble(),
                            timeLeft = parts[2].toDouble(),
                            fieldRadius = parts[3].toDouble(),
                            players = players
                        )
                    )
                }

                "EVENT" -> {
                    if (parts.size < 4) return null
                    when (parts[1]) {
                        "CAUGHT" -> Message.Caught(parts[2].toInt(), parts[3].toInt())
                        "FREED" -> Message.Freed(parts[2].toInt(), parts[3].toInt())
                        "CROWN" -> Message.CrownStolen(parts[2].toInt(), parts[3].toInt())
                        "BOMB" -> Message.BombPassed(parts[2].toInt(), parts[3].toInt())
                        "BOOM" -> Message.BombExploded(parts[2].toInt())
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

    private fun encodeRankEntry(entry: RankEntry): String = listOf(
        entry.id.toString(),
        fmt(entry.score),
        fmt(entry.crownSeconds),
        entry.crownSteals.toString()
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
                crownSteals = f.getOrNull(3)?.toIntOrNull() ?: 0
            )
        }
    }

    private fun encodeNetPlayer(p: NetPlayer): String = listOf(
        p.id.toString(),
        b64(p.name),
        encodeFigure(p.figure),
        if (p.isBot) "1" else "0",
        if (p.isHost) "1" else "0",
        // Fang-Effekt hinten dran: alter Client ignoriert ihn.
        encodeEffect(p.catchEffect)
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
            catchEffect = decodeEffect(f.getOrNull(5))
        )
    }

    /**
     * Figur als "farbe.shape.ears.eyes.mouth.acc1.acc2…" (Ordinals).
     * Mehrere Accessoires stehen als weitere Felder hinten dran
     * (leer = ein NONE-Feld). Alte Clients lesen nur das erste
     * Accessoire und ignorieren den Rest – kein Crash, nur weniger Deko.
     */
    fun encodeFigure(figure: FigureConfig): String {
        val accessories = figure.accessories
            .filter { it != Accessory.NONE }
            .sortedBy { it.ordinal }
            .ifEmpty { listOf(Accessory.NONE) }
        return (listOf(
            figure.bodyColorArgb.toString(),
            figure.bodyShape.ordinal.toString(),
            figure.ears.ordinal.toString(),
            figure.eyes.ordinal.toString(),
            figure.mouth.ordinal.toString()
        ) + accessories.map { it.ordinal.toString() }).joinToString(".")
    }

    fun decodeFigure(text: String): FigureConfig? {
        val f = text.split(".")
        val color = f.firstOrNull()?.toLongOrNull() ?: return null
        fun <T> pick(values: List<T>, index: Int, fallback: T): T {
            val ordinal = f.getOrNull(index)?.toIntOrNull() ?: return fallback
            return values.getOrElse(ordinal) { fallback }
        }
        // Ab Feld 5: ein oder mehrere Accessoire-Ordinals (altes Format
        // hatte genau eins). Kaputte/unbekannte Werte werden ignoriert,
        // fehlendes Feld bedeutet „keine Accessoires“.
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
