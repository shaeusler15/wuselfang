package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.CatchEffectStyle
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
 * Abwärtskompatibilität (v0.3.0): Fang-Effekt, Spielmodus und
 * Endgrund stehen als Zusatzfelder hinten dran. Alte Clients/Hosts
 * ignorieren sie (Standard: ⭐ aufsteigen, Klassisch, Zeit um),
 * neue tolerieren fehlende/kaputte Werte.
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
        val dashReadyIn: Double
    )

    data class Snapshot(
        val time: Double,
        val timeLeft: Double,
        val fieldRadius: Double,
        val players: List<SnapPlayer>
    )

    data class RankEntry(val id: Int, val score: Double)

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
            /** Spielmodus des Hosts. */
            val mode: GameModeType = GameModeType.CLASSIC
        ) : Message

        data class Start(
            val roundSeconds: Int,
            val fieldRadius: Double,
            val mode: GameModeType = GameModeType.CLASSIC
        ) : Message

        data class Snap(val snapshot: Snapshot) : Message

        /** Fang/Infektion/Versteinern; Effekt kommt aus den Spielerdaten. */
        data class Caught(val catcherId: Int, val caughtId: Int) : Message

        /** Versteinerter befreit (alter Client ignoriert die Zeile). */
        data class Freed(val rescuerId: Int, val freedId: Int) : Message

        data class End(
            val ranking: List<RankEntry>,
            val endReason: EndReason = EndReason.TIME_UP,
            val mode: GameModeType = GameModeType.CLASSIC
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
        }

        is Message.Start ->
            "START|${message.roundSeconds}|${fmt(message.fieldRadius)}" +
                "|${message.mode.ordinal}"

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
                    fmt(p.dashReadyIn)
                ).joinToString(",")
            })
        }

        is Message.Caught -> "EVENT|CAUGHT|${message.catcherId}|${message.caughtId}"

        is Message.Freed -> "EVENT|FREED|${message.rescuerId}|${message.freedId}"

        is Message.End -> buildString {
            append("END|")
            append(message.ranking.joinToString(";") { "${it.id},${fmt(it.score)}" })
            append('|').append(message.endReason.ordinal)
            append('|').append(message.mode.ordinal)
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
                    Message.Lobby(
                        parts[1].toInt(), parts[2].toInt(), players, botSkill, mode
                    )
                }

                "START" -> {
                    if (parts.size < 3) return null
                    Message.Start(
                        parts[1].toInt(),
                        parts[2].toDouble(),
                        GameModeType.fromOrdinal(parts.getOrNull(3)?.toIntOrNull())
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
                                dashReadyIn = f[9].toDouble()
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
                        else -> null
                    }
                }

                "END" -> {
                    if (parts.size < 2) return null
                    val ranking = if (parts[1].isEmpty()) {
                        emptyList()
                    } else {
                        parts[1].split(";").map { entry ->
                            val f = entry.split(",")
                            if (f.size < 2) return null
                            RankEntry(f[0].toInt(), f[1].toDouble())
                        }
                    }
                    // Felder 2/3 (Endgrund/Modus) optional: alter
                    // Host = „Zeit um“, Klassisch.
                    val endReason = parts.getOrNull(2)?.toIntOrNull()
                        ?.let { ordinal -> EndReason.entries.getOrNull(ordinal) }
                        ?: EndReason.TIME_UP
                    val mode = GameModeType.fromOrdinal(
                        parts.getOrNull(3)?.toIntOrNull()
                    )
                    Message.End(ranking, endReason, mode)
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

    /** Fang-Effekt als "emojiIndex.styleOrdinal". */
    fun encodeEffect(effect: CatchEffect): String {
        val safe = effect.sanitized()
        return "${safe.emojiIndex}.${safe.style.ordinal}"
    }

    /** Fehlend/kaputt = Standard-Effekt (⭐ aufsteigen), nie Absturz. */
    fun decodeEffect(text: String?): CatchEffect {
        val f = text?.split(".") ?: return CatchEffect()
        val emojiIndex = f.getOrNull(0)?.toIntOrNull() ?: return CatchEffect()
        val style = f.getOrNull(1)?.toIntOrNull()
            ?.let { ordinal -> CatchEffectStyle.entries.getOrNull(ordinal) }
            ?: CatchEffectStyle.RISE
        return CatchEffect(emojiIndex, style).sanitized()
    }

    private fun b64(text: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun unb64(text: String): String =
        String(Base64.getUrlDecoder().decode(text), Charsets.UTF_8)

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.3f", value)
}
