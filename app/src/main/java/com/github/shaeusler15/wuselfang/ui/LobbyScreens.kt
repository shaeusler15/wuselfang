package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.ArenaForm
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.AccessibilityLogic
import com.github.shaeusler15.wuselfang.core.NameHygiene
import com.github.shaeusler15.wuselfang.core.SessionState
import com.github.shaeusler15.wuselfang.core.preferredInput
import com.github.shaeusler15.wuselfang.core.ControlSettings
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.FREED_EFFECT_PARTICLES
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.Haptics
import com.github.shaeusler15.wuselfang.core.OwnRoundStats
import com.github.shaeusler15.wuselfang.core.Sticker
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.liveRank
import com.github.shaeusler15.wuselfang.core.partyLiveRank
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.PresenceStatus
import com.github.shaeusler15.wuselfang.core.RoundCountdown
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.ThreeDControlLogic
import com.github.shaeusler15.wuselfang.core.ThreeDControlMode
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.botRoster
import com.github.shaeusler15.wuselfang.core.startRoleQuestion
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.data.JoystickSide
import com.github.shaeusler15.wuselfang.net.ClientSession
import com.github.shaeusler15.wuselfang.net.GameAdvertiser
import com.github.shaeusler15.wuselfang.net.GameBrowser
import com.github.shaeusler15.wuselfang.net.HostSession
import com.github.shaeusler15.wuselfang.net.NetEffectEvent
import com.github.shaeusler15.wuselfang.net.NetEffectKind
import com.github.shaeusler15.wuselfang.net.NetPhase
import com.github.shaeusler15.wuselfang.net.NetUtil
import com.github.shaeusler15.wuselfang.net.Protocol
import kotlin.math.exp

private val INK = Color(0xFF3B2F2F)
private val GREEN_DARK = Color(0xFF2E7D4F)
private val GREEN_BG = Color(0xFFEAF7E3)
private val SAND_BORDER = Color(0xFFE8DFCF)

// ================= Host =================

@Composable
fun HostScreen(
    showLiveRank: Boolean = true,
    profile: PlayerProfile,
    feedback: FeedbackPlayer? = null,
    joystickSide: JoystickSide,
    controls: ControlSettings = ControlSettings(),
    initialBotSkill: BotSkill = BotSkill.FLOTT,
    onBotSkillChange: (BotSkill) -> Unit = {},
    /** Bot-Anzahl aus den Spiel-Einstellungen (Startwert). */
    initialBotCount: Int = 4,
    onBotCountChange: (Int) -> Unit = {},
    initialMode: GameModeType = GameModeType.CLASSIC,
    onModeChange: (GameModeType) -> Unit = {},
    initialModifiers: ModifierSettings = ModifierSettings.NONE,
    onModifiersChange: (ModifierSettings) -> Unit = {},
    initialCheatsEnabled: Boolean = true,
    onCheatsEnabledChange: (Boolean) -> Unit = {},
    initialArenaForm: ArenaForm = ArenaForm.DEFAULT,
    onArenaFormChange: (ArenaForm) -> Unit = {},
    /** Familienabsprache: neue Runde nur mit Restzeit. */
    canStartRound: () -> Boolean = { true },
    /** Spielzeit für die Kopfzeile, falls aktiv (v0.7.4). */
    parentTimerText: String? = null,
    parentTimerAlert: Boolean = false,
    onRoundAwarded: (OwnRoundStats) -> List<Sticker> = { emptyList() },
    lifetimeBefore: Long = 0,
    onSessionRound: (List<ResultEntry>) -> SessionState? =
        { null },
    onFriendJoined: () -> Unit = {},
    /** Online-Wusel-Status (v0.16.0): Lobby oder spielt. */
    onPresenceStatus: (PresenceStatus) -> Unit = {},
    /** Kamera pro Spieler (v0.9.0), nur lokale Ansicht. */
    cameraMode: CameraMode = CameraMode.DEFAULT,
    onToggleCamera: (() -> Unit)? = null,
    threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    onCycleThreeDControl: (() -> Unit)? = null,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val session = remember {
        HostSession(
            profile,
            initialBotSkill = initialBotSkill,
            initialBotCount = initialBotCount,
            initialMode = initialMode,
            initialModifiers = initialModifiers,
            initialCheatsEnabled = initialCheatsEnabled,
            initialArenaForm = initialArenaForm
        )
    }
    val advertiser = remember { GameAdvertiser(context.applicationContext) }

    DisposableEffect(Unit) {
        session.start()
        onDispose {
            advertiser.stop()
            session.close()
        }
    }

    val state = session.state
    // Online-Wusel (v0.16.0): Status für die Home-Bühne
    // der anderen im WLAN melden.
    LaunchedEffect(state.phase) {
        onPresenceStatus(
            if (state.phase == NetPhase.RUNNING) {
                PresenceStatus.PLAYING
            } else {
                PresenceStatus.LOBBY
            }
        )
    }
    // Feier-Moment (v0.8.0): echter Mitspieler tritt bei.
    var celebration by remember { mutableStateOf<String?>(null) }
    var knownPlayerIds by remember {
        mutableStateOf<Set<Int>?>(null)
    }
    LaunchedEffect(state.players) {
        val humans = state.players.filter { !it.isBot }
        val known = knownPlayerIds
        if (known == null) {
            knownPlayerIds = humans.map { it.id }.toSet()
        } else {
            val joined = humans.firstOrNull {
                it.id !in known && it.id != session.ownId
            }
            if (joined != null) {
                celebration = "${joined.name} ist da! 🎉"
                feedback?.play(SoundId.CHEER)
                onFriendJoined()
            }
            knownPlayerIds = humans.map { it.id }.toSet()
        }
    }
    LaunchedEffect(celebration) {
        if (celebration != null) {
            kotlinx.coroutines.delay(4500)
            celebration = null
        }
    }
    // Spiel im WLAN ankündigen, inkl. gewählter Extras; bei
    // Änderung in der Lobby wird die Ankündigung erneuert.
    LaunchedEffect(state.modifiers) {
        advertiser.start(profile.name, state.modifiers)
    }
    when (state.phase) {
        NetPhase.LOBBY -> HostLobby(
            state = state,
            onRoundSeconds = session::setRoundSeconds,
            onBotCount = { count ->
                session.setBotCount(count)
                onBotCountChange(count)
            },
            onBotSkill = { skill ->
                session.setBotSkill(skill)
                onBotSkillChange(skill)
            },
            onMode = { mode ->
                session.setMode(mode)
                onModeChange(mode)
            },
            onModifiers = { modifiers ->
                // Wirkt ab der nächsten Runde, Clients sehen die
                // Auswahl per Lobby-Update; Auswahl persistieren.
                session.setModifiers(modifiers)
                onModifiersChange(modifiers)
            },
            onCheatsEnabled = { enabled ->
                session.setCheatsEnabled(enabled)
                onCheatsEnabledChange(enabled)
            },
            onArenaForm = { form ->
                session.setArenaForm(form)
                onArenaFormChange(form)
            },
            onStartRolePlayerId = session::setStartRolePlayerId,
            onStart = { if (canStartRound()) session.startRound() },
            startEnabled = canStartRound(),
            parentTimerText = parentTimerText,
            onExit = onExit
        )

        NetPhase.RUNNING -> NetGameView(
            showLiveRank = showLiveRank,
            players = state.players,
            snapshot = state.snapshot,
            snapshotAtNanos = 0L,
            pingMs = state.pingMs,
            pingAtNanos = state.pingAtNanos,
            ownId = session.ownId,
            roundSeconds = state.roundSeconds,
            catchCounter = state.catchCounter,
            feedback = feedback,
            countdownSeconds = state.countdownSeconds,
            roundStartCounter = state.roundStartCounter,
            partyTotals = state.totalRanking,
            mode = state.roundMode,
            partyRound = state.partyRound,
            modifiers = state.modifiers,
            arenaForm = state.arenaForm,
            lastEffect = state.lastEffect,
            message = state.message,
            joystickSide = joystickSide,
            controls = controls,
            parentTimerText = parentTimerText,
            parentTimerAlert = parentTimerAlert,
            cameraMode = cameraMode,
            onToggleCamera = onToggleCamera,
            threeDControlMode = threeDControlMode,
            onCycleThreeDControl = onCycleThreeDControl,
            onSendInput = session::setLocalInput,
            onDash = session::requestLocalDash,
            onLeave = onExit
        )

        NetPhase.ENDED -> ResultScreen(
            feedback = feedback,
            entries = resultEntries(
                state.ranking, state.players, session.ownId, state.roundMode
            ),
            mode = state.roundMode,
            endReason = state.endReason,
            totalEntries = resultEntries(
                state.totalRanking, state.players, session.ownId
            ),
            partyRound = state.partyRound,
            nextMode = state.nextMode,
            againLabel = if (state.partyRound > 0) {
                "Nächste Party-Runde 🎉"
            } else {
                "Nochmal! 🐾"
            },
            onAgain = { if (canStartRound()) session.startRound() },
            againEnabled = canStartRound(),
            waitingText = if (canStartRound()) {
                null
            } else {
                "Deine Spielzeit für heute ist um. Morgen " +
                    "gibt es neue Basiszeit 🌅 Dein Wusel " +
                    "freut sich trotzdem über deinen Besuch!"
            },
            onSecondary = session::backToLobby,
            secondaryLabel = "Zur Lobby",
            onHome = onExit,
            homeLabel = "Lobby verlassen",
            parentTimerText = parentTimerText,
            onRoundAwarded = onRoundAwarded,
            lifetimeBefore = lifetimeBefore,
            onSessionRound = onSessionRound
        )

        NetPhase.ERROR -> MessageScreen(
            title = "Hoppla! 🙈",
            text = state.message ?: "Das Spiel konnte nicht erstellt werden.",
            buttonLabel = "Zum Start",
            onButton = onExit
        )

        else -> MessageScreen(
            title = "Wuselfang 🐾",
            text = "Einen Moment …",
            buttonLabel = "Zum Start",
            onButton = onExit
        )
    }
    celebration?.let { text ->
        FriendCelebration(text)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HostLobby(
    state: HostSession.State,
    onRoundSeconds: (Int) -> Unit,
    onBotCount: (Int) -> Unit,
    onBotSkill: (BotSkill) -> Unit,
    onMode: (GameModeType) -> Unit,
    onModifiers: (ModifierSettings) -> Unit,
    onCheatsEnabled: (Boolean) -> Unit = {},
    onArenaForm: (ArenaForm) -> Unit = {},
    onStartRolePlayerId: (Int?) -> Unit = {},
    onStart: () -> Unit,
    startEnabled: Boolean = true,
    parentTimerText: String? = null,
    onExit: () -> Unit
) {
    val participants = state.players.size + state.botCount
    // Einstellungen kompakt in einer aufklappbaren Karte (v0.5.0):
    // Zusammenfassung immer sichtbar, Details einen Tipp entfernt.
    var settingsOpen by remember { mutableStateOf(false) }
    // Scrollposition bleibt bei Lobby-Änderungen stehen
    // (v0.15.0, Simon: kein Hin-und-her-Springen).
    val lobbyScrollState = rememberScrollState()
    AdaptiveContent(
        bottomBar = {
            // Start unten rechts, Verlassen unten links
            // (Daumen-Ecken auf LARGE, Leiste auf dem Handy).
            ThumbNavBar(
                onBack = onExit,
                backLabel = "Lobby verlassen",
                primaryLabel = when {
                    !startEnabled ->
                        "Zeit für heute um 🌅"
                    participants >= 2 ->
                        "Los geht's! ($participants Teilnehmer) 🐾"
                    else -> "Warte auf Mitspieler …"
                },
                onPrimary = onStart,
                primaryEnabled = participants >= 2 && startEnabled
            )
        }
    ) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(lobbyScrollState)
                .padding(
                    horizontal = LocalContentSidePadding.current,
                    vertical = 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        AppHeader(
            title = "Spiel erstellt! 🎉",
            subtitle = "Alle im gleichen WLAN sehen dein Spiel " +
                "automatisch unter „Spiel beitreten“. Falls nicht: " +
                "Raumcode oder IP eintippen.",
            large = true,
            trailing = if (parentTimerText != null) {
                {
                    Text(
                        parentTimerText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GREEN_DARK
                    )
                }
            } else {
                null
            }
        )

        if (!startEnabled) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFF3D6)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Deine Spielzeit für heute ist um. Morgen " +
                        "gibt es neue Basiszeit 🌅 Die Runde " +
                        "spielen wir immer zu Ende – eine neue " +
                        "startet heute nicht mehr.",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 16.sp, color = INK
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Raumcode", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B5B4A))
                Text(
                    state.roomCode,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = INK
                )
                Text(
                    "Deine IP: ${state.ip ?: "unbekannt – WLAN an?"}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = INK
                )
                Text(
                    "Tipp: Ohne WLAN geht auch ein Handy-Hotspot – alle verbinden sich damit.",
                    fontSize = 14.sp,
                    color = Color(0xFF6B5B4A)
                )
            }
        }

        // Feste Höhe für die Statusmeldung (Platzhalter),
        // damit Erscheinen/Verschwinden nichts verschiebt.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (state.message != null) {
                Text(
                    state.message,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE63946),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text
                        .style.TextOverflow.Ellipsis
                )
            }
        }

        Text("Wer ist dabei? (${state.players.size})", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
        PlayerList(players = state.players, ownId = HostSession.HOST_ID)

        // Bots immer sichtbar (v0.13.0): allein gegen Bots
        // geht auch – Bots dazunehmen und unten losspielen,
        // kein Warten auf Mitspieler nötig.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.5.dp, SAND_BORDER, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Bot-Wusel dazunehmen 🤖",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = INK
            )
            Text(
                if (state.players.size <= 1 && state.botCount > 0) {
                    "Du bist allein? Kein Problem: Mit " +
                        "${state.botCount} Bots kannst du " +
                        "direkt unten losspielen!"
                } else {
                    "Bots füllen die Runde auf – auch allein " +
                        "gegen Bots geht's unten los."
                },
                fontSize = 14.sp,
                color = Color(0xFF6B5B4A)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedButton(
                    onClick = { onBotCount(state.botCount - 1) },
                    enabled = state.botCount > 0,
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(18.dp)
                ) { Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                Text(
                    state.botCount.toString(),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = INK
                )
                OutlinedButton(
                    onClick = { onBotCount(state.botCount + 1) },
                    enabled = state.botCount < 8,
                    modifier = Modifier.size(52.dp)
                        .testTag("lobby_bot_plus"),
                    shape = RoundedCornerShape(18.dp)
                ) { Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                Text(
                    if (state.botCount == 1) "Bot" else "Bots",
                    fontSize = 15.sp,
                    color = Color(0xFF6B5B4A)
                )
            }
            if (state.botCount > 0) {
                Text(
                    "Wie gut sind die Bots? 🤖",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = GREEN_DARK
                )
                BotSkillPicker(
                    selected = state.botSkill, onSelect = onBotSkill
                )
            }
        }

        // Aufklappbare Spiel-Einstellungen mit Zusammenfassung.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.5.dp, SAND_BORDER, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { settingsOpen = !settingsOpen },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Spiel-Einstellungen ⚙️",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = INK
                    )
                    Text(
                        "${state.mode.displayName} · " +
                            "${formatRoundDuration(state.roundSeconds)} · " +
                            "${state.botCount} Bots" +
                            (if (state.botCount > 0) {
                                " (${state.botSkill.label})"
                            } else {
                                ""
                            }) +
                            (if (state.modifiers.anyEnabled) {
                                " · ${state.modifiers.emojiSummary()}"
                            } else {
                                ""
                            }) +
                            (if (state.cheatsEnabled) {
                                " · Cheats 🕹️"
                            } else {
                                " · Cheats aus"
                            }) +
                            " · Arena ${state.arenaForm.displayName}" +
                            " · Start: " + startRoleName(
                                state.startRolePlayerId,
                                state.players, state.botCount
                            ),
                        fontSize = 14.sp,
                        color = Color(0xFF6B5B4A),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text
                            .style.TextOverflow.Ellipsis
                    )
                }
                Text(
                    if (settingsOpen) "⌄" else "›",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = GREEN_DARK
                )
            }

            if (settingsOpen) {
                Text("Spielmodus 🎮", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
                ModePicker(selected = state.mode, onSelect = onMode)

                Text(
                    state.mode.startRoleQuestion,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = GREEN_DARK
                )
                Text(
                    if (state.mode == GameModeType.PARTY) {
                        "Gilt für jede Party-Runde, bis du " +
                            "es hier änderst."
                    } else {
                        "Zufall wie bisher – oder du " +
                            "bestimmst, wer startet."
                    },
                    fontSize = 14.sp,
                    color = Color(0xFF6B5B4A)
                )
                StartRolePicker(
                    players = state.players,
                    botCount = state.botCount,
                    selectedPlayerId = state.startRolePlayerId,
                    onSelect = onStartRolePlayerId
                )

                Text("Arena 🏟️", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
                ArenaFormPicker(
                    selected = state.arenaForm,
                    onSelect = onArenaForm
                )

                Text("Extras 🎁", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
                Text(
                    "Einzeln schaltbar, mit jedem Modus kombinierbar. " +
                        "Alle sehen deine Auswahl in ihrer Lobby.",
                    fontSize = 14.sp,
                    color = Color(0xFF6B5B4A)
                )
                ModifierPicker(
                    modifiers = state.modifiers,
                    onChange = onModifiers
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Cheats 🕹️",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = GREEN_DARK
                        )
                        Text(
                            if (state.cheatsEnabled) {
                                "An – geheime Kommandos wirken, " +
                                    "Letzter bekommt einen Bonus."
                            } else {
                                "Aus – keine Cheat-Effekte, " +
                                    "auch kein Letzten-Bonus."
                            },
                            fontSize = 14.sp,
                            color = Color(0xFF6B5B4A)
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.cheatsEnabled,
                        onCheckedChange = onCheatsEnabled,
                        modifier = Modifier.testTag("cheats_toggle")
                    )
                }

                Text("Rundendauer", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
                RoundDurationPicker(
                    roundSeconds = state.roundSeconds,
                    onRoundSeconds = onRoundSeconds
                )

            }
        }
        }

    }
    }
}

// ================= Client / Beitreten =================

@Composable
fun JoinScreen(
    showLiveRank: Boolean = true,
    profile: PlayerProfile,
    feedback: FeedbackPlayer? = null,
    joystickSide: JoystickSide,
    controls: ControlSettings = ControlSettings(),
    /** Familienabsprache: neue Runde nur mit Restzeit. */
    canStartRound: () -> Boolean = { true },
    /** Spielzeit für die Kopfzeile, falls aktiv (v0.7.4). */
    parentTimerText: String? = null,
    parentTimerAlert: Boolean = false,
    onRoundAwarded: (OwnRoundStats) -> List<Sticker> = { emptyList() },
    lifetimeBefore: Long = 0,
    onSessionRound: (List<ResultEntry>) -> SessionState? =
        { null },
    onFriendJoined: () -> Unit = {},
    /** Online-Wusel-Status (v0.16.0): Lobby oder spielt. */
    onPresenceStatus: (PresenceStatus) -> Unit = {},
    /** Kamera pro Spieler (v0.9.0), nur lokale Ansicht. */
    cameraMode: CameraMode = CameraMode.DEFAULT,
    onToggleCamera: (() -> Unit)? = null,
    threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    onCycleThreeDControl: (() -> Unit)? = null,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val browser = remember { GameBrowser(context.applicationContext) }
    var session by remember { mutableStateOf<ClientSession?>(null) }
    val sessionState = rememberUpdatedState(session)

    DisposableEffect(Unit) {
        browser.start()
        onDispose {
            browser.stop()
            sessionState.value?.leave()
        }
    }

    fun connect(ip: String, port: Int) {
        browser.stop()
        val newSession = ClientSession(profile)
        session = newSession
        newSession.connect(ip, port)
    }

    fun resetToSearch() {
        session?.leave()
        session = null
        browser.start()
    }

    val currentSession = session
    // Online-Wusel (v0.16.0): Suchen zählt noch als Home,
    // erst Lobby/Runde melden ihren Status.
    LaunchedEffect(currentSession) {
        if (currentSession == null) {
            onPresenceStatus(PresenceStatus.HOME)
        }
    }
    if (currentSession == null) {
        JoinSearch(
            browser = browser,
            onConnect = { ip, port -> connect(ip, port) },
            parentTimerText = parentTimerText,
            onExit = onExit
        )
        return
    }

    val state = currentSession.state
    LaunchedEffect(state.phase) {
        onPresenceStatus(
            if (state.phase == NetPhase.RUNNING) {
                PresenceStatus.PLAYING
            } else {
                PresenceStatus.LOBBY
            }
        )
    }
    // Feier-Moment (v0.8.0): weiterer Mitspieler tritt bei.
    var celebration by remember { mutableStateOf<String?>(null) }
    var knownPlayerIds by remember {
        mutableStateOf<Set<Int>?>(null)
    }
    LaunchedEffect(state.players) {
        val humans = state.players.filter { !it.isBot }
        val known = knownPlayerIds
        if (known == null) {
            if (humans.isNotEmpty()) {
                knownPlayerIds = humans.map { it.id }.toSet()
            }
        } else {
            val joined = humans.firstOrNull {
                it.id !in known && it.id != state.ownId
            }
            if (joined != null) {
                celebration = "${joined.name} ist da! 🎉"
                feedback?.play(SoundId.CHEER)
                onFriendJoined()
            }
            knownPlayerIds = humans.map { it.id }.toSet()
        }
    }
    LaunchedEffect(celebration) {
        if (celebration != null) {
            kotlinx.coroutines.delay(4500)
            celebration = null
        }
    }
    // Familienabsprache: startet der Host eine neue Runde,
    // obwohl die Zeit für heute um ist, verlässt das Kind
    // freundlich das Spiel (die laufende Runde wurde immer
    // zu Ende gespielt).
    var previousPhase by remember { mutableStateOf<NetPhase?>(null) }
    LaunchedEffect(state.phase) {
        if (state.phase == NetPhase.RUNNING &&
            previousPhase != NetPhase.RUNNING && !canStartRound()
        ) {
            onExit()
        }
        previousPhase = state.phase
    }
    when (state.phase) {
        NetPhase.CONNECTING -> if (state.players.isEmpty()) {
            MessageScreen(
                title = "Verbinde … 📡",
                text = "Ich klopfe beim Host an.",
                buttonLabel = "Abbrechen",
                onButton = { resetToSearch() }
            )
        } else {
            // Schon in der Lobby (v0.15.0, Simon): kein
            // Vollbild-Reconnect, Lobby bleibt stehen und
            // nur ein dezenter Hinweis zeigt die kurze
            // Wiederverbindung / Host-Änderung.
            Box(modifier = Modifier.fillMaxSize()) {
                ClientLobby(
                    state = state,
                    parentTimerText = parentTimerText,
                    onLeave = { resetToSearch() }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFF3D6))
                        .border(2.dp, Color(0xFFFFB84D),
                            RoundedCornerShape(20.dp))
                        .padding(
                            horizontal = 16.dp, vertical = 8.dp
                        )
                ) {
                    Text(
                        "Host ändert Einstellungen … ⏳",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = INK
                    )
                }
            }
        }

        NetPhase.LOBBY -> ClientLobby(
            state = state,
            parentTimerText = parentTimerText,
            onLeave = { resetToSearch() }
        )

        NetPhase.RUNNING -> NetGameView(
            showLiveRank = showLiveRank,
            players = state.players,
            snapshot = state.snapshot,
            snapshotAtNanos = state.snapshotAtNanos,
            pingMs = state.pingMs,
            pingAtNanos = state.pingAtNanos,
            ownId = state.ownId,
            roundSeconds = state.roundSeconds,
            catchCounter = state.catchCounter,
            feedback = feedback,
            countdownSeconds = state.countdownSeconds,
            roundStartCounter = state.roundStartCounter,
            partyTotals = state.totalRanking,
            mode = state.roundMode,
            partyRound = state.partyRound,
            modifiers = state.modifiers,
            arenaForm = state.arenaForm,
            lastEffect = state.lastEffect,
            message = null,
            joystickSide = joystickSide,
            controls = controls,
            parentTimerText = parentTimerText,
            parentTimerAlert = parentTimerAlert,
            cameraMode = cameraMode,
            onToggleCamera = onToggleCamera,
            threeDControlMode = threeDControlMode,
            onCycleThreeDControl = onCycleThreeDControl,
            onSendInput = currentSession::sendInput,
            onDash = currentSession::requestDash,
            onLeave = onExit
        )

        NetPhase.ENDED -> ResultScreen(
            feedback = feedback,
            entries = resultEntries(
                state.ranking, state.players, state.ownId, state.roundMode
            ),
            mode = state.roundMode,
            endReason = state.endReason,
            totalEntries = resultEntries(
                state.totalRanking, state.players, state.ownId
            ),
            partyRound = state.partyRound,
            nextMode = state.nextMode,
            onAgain = null,
            waitingText = if (canStartRound()) {
                "Warte, ob der Host nochmal startet … ⏳"
            } else {
                "Deine Spielzeit für heute ist um. Morgen " +
                    "gibt es neue Basiszeit 🌅"
            },
            onHome = onExit,
            homeLabel = "Lobby verlassen",
            parentTimerText = parentTimerText,
            onRoundAwarded = onRoundAwarded,
            lifetimeBefore = lifetimeBefore,
            onSessionRound = onSessionRound
        )

        NetPhase.DISCONNECTED, NetPhase.ERROR -> MessageScreen(
            title = "Verbindung weg 🙈",
            text = state.message ?: "Die Verbindung ist abgebrochen.",
            buttonLabel = "Nochmal suchen",
            onButton = { resetToSearch() },
            secondaryLabel = "Zum Start",
            onSecondary = onExit
        )

        NetPhase.CLOSED -> MessageScreen(
            title = "Wuselfang 🐾",
            text = "Bis bald!",
            buttonLabel = "Zum Start",
            onButton = onExit
        )
    }
    celebration?.let { text ->
        FriendCelebration(text)
    }
}

/** Feier-Banner + Konfetti, wenn ein Mitspieler beitritt. */
@Composable
private fun FriendCelebration(text: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        ConfettiOverlay(modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 72.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                .background(Color(0xFFFFF3D6))
                .border(
                    2.dp, Color(0xFFFFB84D),
                    androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 22.dp, vertical = 14.dp)
        ) {
            Text(
                text = "🎉 $text",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = INK
            )
        }
    }
}

@Composable
private fun JoinSearch(
    browser: GameBrowser,
    onConnect: (String, Int) -> Unit,
    parentTimerText: String? = null,
    onExit: () -> Unit
) {
    var manualInput by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf<String?>(null) }
    val ownIp = remember { NetUtil.localIpv4() }

    AdaptiveContent(
        bottomBar = {
            ThumbNavBar(onBack = onExit, backLabel = "‹ Zum Start")
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = LocalContentSidePadding.current,
                vertical = 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AppHeader(
            title = "Spiel beitreten 🐾",
            subtitle = if (browser.searching) {
                "Ich suche offene Spiele in deinem WLAN … 📡"
            } else {
                "Suche angehalten."
            },
            large = true,
            trailing = if (parentTimerText != null) {
                {
                    Text(
                        parentTimerText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GREEN_DARK
                    )
                }
            } else {
                null
            }
        )

        if (browser.games.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Noch kein Spiel gefunden. Hat jemand schon „Spiel erstellen“ " +
                        "gedrückt? Seid ihr im gleichen WLAN (oder Hotspot)? " +
                        "Gäste-WLANs trennen Geräte oft – dann hilft ein Hotspot.",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 15.sp,
                    color = Color(0xFF6B5B4A)
                )
            }
        } else {
            browser.games.forEach { game ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.5.dp, SAND_BORDER, RoundedCornerShape(20.dp))
                        .clickable { onConnect(game.ip, game.port) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🎮", fontSize = 30.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Spiel von ${game.hostName}",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = INK
                        )
                        Text(
                            game.ip +
                                if (game.modifiers.anyEnabled) {
                                    " · ${game.modifiers.emojiSummary()}"
                                } else {
                                    ""
                                },
                            fontSize = 14.sp,
                            color = Color(0xFF6B5B4A)
                        )
                    }
                    Text("Beitreten ›", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text("Oder Raumcode / IP eintippen", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
        OutlinedTextField(
            value = manualInput,
            onValueChange = {
                manualInput = it
                manualError = null
            },
            label = { Text("z. B. 042 oder 192.168.1.42") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (manualError != null) {
            Text(manualError!!, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE63946))
        }
        Button(
            onClick = {
                val parsed = NetUtil.parseHostInput(manualInput, ownIp)
                if (parsed == null) {
                    manualError = "Das sieht nicht nach Raumcode oder IP aus. " +
                        "Raumcode = 3 Ziffern vom Host-Handy."
                } else {
                    onConnect(parsed.first, parsed.second)
                }
            },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(29.dp)
        ) {
            Text("Verbinden 📡", fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
    }
    }
}

@Composable
private fun ClientLobby(
    state: ClientSession.State,
    parentTimerText: String? = null,
    onLeave: () -> Unit
) {
    AdaptiveContent(
        bottomBar = {
            ThumbNavBar(
                onBack = onLeave, backLabel = "Lobby verlassen"
            )
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = LocalContentSidePadding.current,
                vertical = 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AppHeader(
            title = "Du bist drin! 🎉",
            subtitle = "Raumcode ${state.roomCode} · Runde " +
                formatRoundDuration(state.roundSeconds) +
                if (state.botCount > 0) {
                    " · ${state.botCount} Bots 🤖 (${state.botSkill.label})"
                } else {
                    ""
                },
            large = true,
            trailing = if (parentTimerText != null) {
                {
                    Text(
                        parentTimerText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GREEN_DARK
                    )
                }
            } else {
                null
            }
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Spielmodus: ${state.mode.displayName}" +
                        if (state.partyRound > 0) {
                            " · Runde ${state.partyRound}: " +
                                state.roundMode.displayName
                        } else {
                            ""
                        },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = INK
                )
                Text(
                    state.mode.description,
                    fontSize = 15.sp,
                    color = Color(0xFF6B5B4A)
                )
                Spacer(modifier = Modifier.height(8.dp))
                ModifierSummary(modifiers = state.modifiers)
                Text(
                    (if (state.cheatsEnabled) {
                        "Cheats: an 🕹️"
                    } else {
                        "Cheats: aus"
                    }) +
                        " · Arena: ${state.arenaForm.displayName}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = INK
                )
                Text(
                    state.mode.startRoleQuestion + " " +
                        startRoleName(
                            state.startRolePlayerId,
                            state.players, state.botCount
                        ),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = INK
                )
            }
        }
        Text("Wer ist dabei? (${state.players.size})", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = GREEN_DARK)
        PlayerList(players = state.players, ownId = state.ownId)
        Card(
            colors = CardDefaults.cardColors(containerColor = GREEN_BG),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Warte, bis der Host auf „Los geht's!“ drückt … ⏳",
                modifier = Modifier.padding(16.dp),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = INK
            )
        }
    }
    }
}

// ================= Gemeinsame Bausteine =================

/**
 * Display name of the host's start-role choice for lobby
 * summaries: random, a human, or a bot by roster index.
 * A stale id (player left, fewer bots) reads as random,
 * matching the simulation fallback.
 */
private fun startRoleName(
    playerId: Int?,
    players: List<Protocol.NetPlayer>,
    botCount: Int
): String {
    if (playerId == null) return "Zufall 🎲"
    players.firstOrNull { it.id == playerId }
        ?.let { return it.name }
    val botIndex = playerId - HostSession.BOT_ID_BASE
    val bots = botRoster().take(
        botCount.coerceAtMost(
            (HostSession.MAX_PLAYERS - players.size)
                .coerceAtLeast(0)
        )
    )
    return bots.getOrNull(botIndex)
        ?.let { "${it.name} 🤖" } ?: "Zufall 🎲"
}

/**
 * Host picker for the starting special role (v0.22.0):
 * random, any joined player, or any bot in the round.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartRolePicker(
    players: List<Protocol.NetPlayer>,
    botCount: Int,
    selectedPlayerId: Int?,
    onSelect: (Int?) -> Unit
) {
    val bots = botRoster().take(
        botCount.coerceAtMost(
            (HostSession.MAX_PLAYERS - players.size)
                .coerceAtLeast(0)
        )
    )
    val options: List<Pair<Int?, String>> =
        listOf(null to "Zufall 🎲") +
            players.map { player ->
                player.id to player.name +
                    if (player.isHost) " (du)" else ""
            } +
            bots.mapIndexed { index, bot ->
                (HostSession.BOT_ID_BASE + index) to
                    "${bot.name} 🤖"
            }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (playerId, label) ->
            val isSelected = playerId == selectedPlayerId ||
                (playerId != null && selectedPlayerId == playerId)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isSelected) GREEN_BG else Color.White
                    )
                    .border(
                        1.5.dp,
                        if (isSelected) {
                            Color(0xFF8FD694)
                        } else {
                            SAND_BORDER
                        },
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelect(playerId) }
                    .testTag(
                        "start_role_" +
                            (playerId?.toString() ?: "random")
                    )
                    .padding(
                        horizontal = 14.dp, vertical = 10.dp
                    )
            ) {
                Text(
                    label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = INK
                )
            }
        }
    }
}

@Composable
private fun PlayerList(players: List<Protocol.NetPlayer>, ownId: Int) {
    // Doppelte Namen markieren (v0.20.0): Leo, Leo 2 …
    val displayNames = NameHygiene.displayNames(
        players.map { it.name }
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        players.forEachIndexed { index, player ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (player.id == ownId) GREEN_BG else Color.White)
                    .border(
                        1.5.dp,
                        if (player.id == ownId) Color(0xFF8FD694) else SAND_BORDER,
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vorschau = konfigurierte Gestalt; die
                // Persönlichkeit steht nur als Text dabei
                // (Verhalten, kein Aussehen).
                FigurePreview(figure = player.figure, modifier = Modifier.size(46.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = displayNames[index] +
                            (if (player.id == ownId) " (du)" else "") +
                            (if (player.isHost) " 👑" else "") +
                            (if (player.isBot) " 🤖" else "") +
                            " ${player.catchEffect.emoji}" +
                            if (player.cheats.isEmpty()) {
                                ""
                            } else {
                                " " + player.cheats.joinToString("") {
                                    it.emoji
                                }
                            },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = INK
                    )
                    Text(
                        text = "${player.personality.emoji} " +
                            player.personality.label,
                        fontSize = 13.sp,
                        color = INK.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageScreen(
    title: String,
    text: String,
    buttonLabel: String,
    onButton: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    AdaptiveContent(
        bottomBar = {
            ThumbNavBar(
                onBack = onSecondary,
                backLabel = secondaryLabel ?: "‹ Zurück",
                primaryLabel = buttonLabel,
                onPrimary = onButton
            )
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = LocalContentSidePadding.current + 4.dp,
                vertical = 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(40.dp))
        AppHeader(title = title, subtitle = text, large = true)
    }
    }
}

private fun resultEntries(
    ranking: List<Protocol.RankEntry>,
    players: List<Protocol.NetPlayer>,
    ownId: Int,
    mode: GameModeType = GameModeType.CLASSIC
): List<ResultEntry> = ranking.map { entry ->
    val player = players.firstOrNull { it.id == entry.id }
    ResultEntry(
        // Eingefrorene Identität zuerst (v0.13.0): bleibt
        // auch sichtbar, wenn der Spieler schon weg ist.
        name = entry.name ?: player?.name ?: "Wusel",
        figure = entry.figure ?: player?.figure
            ?: com.github.shaeusler15.wuselfang.core.FigureConfig(),
        score = entry.score,
        isOwn = entry.id == ownId,
        detail = listOfNotNull(
            freezeDetail(mode, entry.freezes, entry.frees),
            crownDetail(mode, entry.crownSeconds, entry.crownSteals),
            snackDetail(
                entry.snacksEaten, entry.snackPoints,
                entry.treatsCollected, entry.treatsStolen
            )
        ).joinToString(" · ").ifEmpty { null },
        catches = entry.catches,
        frees = entry.frees,
        crownSeconds = entry.crownSeconds,
        crownSteals = entry.crownSteals,
        bombPasses = entry.bombPasses,
        bombExplosions = entry.bombExplosions,
        dashes = entry.dashes,
        snacksEaten = entry.snacksEaten,
        snackPoints = entry.snackPoints,
        treatsCollected = entry.treatsCollected,
        treatsStolen = entry.treatsStolen,
        isBot = entry.isBot || (player?.isBot ?: false),
        freezes = entry.freezes
    )
}

/**
 * Spielansicht fürs LAN (Host und Client gleich): rendert den letzten
 * Snapshot des Hosts mit Glättung zwischen den Positionen.
 */
@Composable
private fun NetGameView(
    showLiveRank: Boolean = true,
    players: List<Protocol.NetPlayer>,
    snapshot: Protocol.Snapshot?,
    snapshotAtNanos: Long,
    /** Ping-Anzeige (v0.18.4): Client eigen, Host langsamster. */
    pingMs: Int? = null,
    pingAtNanos: Long = 0L,
    ownId: Int,
    roundSeconds: Int,
    catchCounter: Int,
    feedback: FeedbackPlayer? = null,
    countdownSeconds: Double = 0.0,
    roundStartCounter: Int = 0,
    /** Party-Mix: bisherige Gesamtpunkte (Gesamt-Platz live). */
    partyTotals: List<Protocol.RankEntry> = emptyList(),
    mode: GameModeType = GameModeType.CLASSIC,
    partyRound: Int = 0,
    /** Modifier der laufenden Runde (Snapshot ist die Wahrheit). */
    modifiers: ModifierSettings = ModifierSettings.NONE,
    arenaForm: ArenaForm = ArenaForm.DEFAULT,
    lastEffect: NetEffectEvent? = null,
    message: String?,
    joystickSide: JoystickSide,
    controls: ControlSettings = ControlSettings(),
    parentTimerText: String? = null,
    parentTimerAlert: Boolean = false,
    cameraMode: CameraMode = CameraMode.DEFAULT,
    onToggleCamera: (() -> Unit)? = null,
    threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    onCycleThreeDControl: (() -> Unit)? = null,
    onSendInput: (Vec2) -> Unit,
    onDash: () -> Unit,
    onLeave: () -> Unit
) {
    val joystickValue = remember { mutableStateOf(Vec2.ZERO) }
    val arenaTouchValue = remember { mutableStateOf(Vec2.ZERO) }
    val threeDHeading = remember {
        mutableStateOf(ThreeDControlLogic.FIXED_HEADING_RAD)
    }
    val cameraModeForInput = rememberUpdatedState(cameraMode)
    fun worldInput(raw: Vec2): Vec2 =
        if (cameraModeForInput.value == CameraMode.THREE_D) {
            ThreeDControlLogic.screenInputToWorld(
                raw, threeDHeading.value
            )
        } else {
            raw
        }
    val displayPositions = remember { HashMap<Int, Vec2>() }
    var tick by remember { mutableIntStateOf(0) }
    // Eigene Uhr für Emoji-Effekte (unabhängig von Snapshot-Zeit).
    var effectClock by remember { mutableStateOf(0.0) }
    // TalkBack-Ansage (v0.20.0): Rolle/Fang/Zeit.
    var announcement by remember {
        mutableStateOf(
            AccessibilityLogic.roundStartAnnouncement(mode)
        )
    }
    var effects by remember { mutableStateOf<List<ActiveCatchEffect>>(emptyList()) }
    // Laufende Modifier-Animationen (Sternchen/Schild-Abpraller).
    var modifierBursts by remember {
        mutableStateOf<List<ModifierBurst>>(emptyList())
    }
    // Punkte-Popups vom Naschen.
    var scorePopups by remember {
        mutableStateOf<List<ScorePopup>>(emptyList())
    }
    // Zustandsübergänge für Freimal-/Schrumpf-Sounds (nur eigene
    // Figur, dosiert): null/false = noch nicht beobachtet.
    val islandProtectedBefore = remember { mutableStateOf<Boolean?>(null) }
    val shrinkSeen = remember { mutableStateOf(false) }
    val shrinkAnnounced = remember { mutableStateOf(false) }
    val playersState = rememberUpdatedState(players)
    val snapshotForEffect = rememberUpdatedState(snapshot)

    // Neues Ereignis -> Animation + Sound/Haptik. Fang & Co.
    // spielen den Effekt des Akteurs am Ziel; Power-up und
    // Schild-Abpraller bekommen ihre eigene kleine Animation
    // (Sternchen/Schild, nicht der Fang-Effekt des Akteurs).
    LaunchedEffect(lastEffect?.counter) {
        val event = lastEffect ?: return@LaunchedEffect
        val actor = playersState.value.firstOrNull { it.id == event.actorId }
        val targetPos = snapshotForEffect.value?.players
            ?.firstOrNull { it.id == event.targetId }
            ?.let { Vec2(it.x, it.y) }
            ?: displayPositions[event.targetId]
        feedback?.onNetEffect(
            event, ownId,
            event.effectOverrideIndex
                ?: actor?.catchEffect?.emojiIndex ?: 0
        )
        val targetName = playersState.value
            .firstOrNull { it.id == event.targetId }?.name
        announcement = when {
            event.kind == NetEffectKind.CAUGHT &&
                event.actorId == ownId && targetName != null ->
                AccessibilityLogic.caughtAnnouncement(targetName)
            event.kind == NetEffectKind.CAUGHT &&
                event.targetId == ownId && actor != null ->
                AccessibilityLogic.wasCaughtAnnouncement(
                    actor.name
                )
            event.kind == NetEffectKind.FREED &&
                event.targetId == ownId && actor != null ->
                AccessibilityLogic.freedAnnouncement(actor.name)
            event.kind == NetEffectKind.FREED &&
                event.actorId == ownId && targetName != null ->
                AccessibilityLogic.freedOtherAnnouncement(
                    targetName
                )
            else -> announcement
        }
        when (event.kind) {
            NetEffectKind.SNACK, NetEffectKind.TREAT,
            NetEffectKind.TREAT_DROP -> {
                if (targetPos != null) {
                    if (event.kind != NetEffectKind.TREAT_DROP) {
                        scorePopups = scorePopups + ScorePopup(
                            pos = targetPos,
                            text = "+${event.points.toInt()} " +
                                (event.snackKind?.emoji ?: "🍓"),
                            startSeconds = effectClock,
                            targetId = event.targetId
                        )
                    }
                    if (event.kind != NetEffectKind.SNACK) {
                        modifierBursts = modifierBursts +
                            ModifierBurst(
                                pos = targetPos,
                                emoji = event.snackKind?.emoji
                                    ?: "✨",
                                startSeconds = effectClock,
                                targetId = event.targetId
                            )
                    }
                }
            }

            NetEffectKind.POWERUP, NetEffectKind.SHIELD -> {
                if (targetPos != null) {
                    modifierBursts = modifierBursts + ModifierBurst(
                        pos = targetPos,
                        emoji = if (event.kind == NetEffectKind.SHIELD) {
                            "🛡️"
                        } else {
                            event.powerUpKind?.emoji ?: "⭐"
                        },
                        startSeconds = effectClock,
                        targetId = event.targetId,
                        shieldBlock =
                            event.kind == NetEffectKind.SHIELD
                    )
                }
            }

            else -> {
                if (actor != null && targetPos != null) {
                    effects = effects + ActiveCatchEffect(
                        pos = targetPos,
                        effect = event.effectOverrideIndex
                            ?.let { CatchEffect(it) } ?: actor.catchEffect,
                        startSeconds = effectClock,
                        particleCount = if (event.freed) {
                            FREED_EFFECT_PARTICLES
                        } else {
                            com.github.shaeusler15.wuselfang.core
                                .CATCH_EFFECT_PARTICLES
                        },
                        targetId = event.targetId,
                        stoneFreeze =
                            event.kind == NetEffectKind.FROZEN
                    )
                }
            }
        }
    }

    // Start-Countdown lokal herunterzählen (Host simuliert erst
    // nach Ablauf; alter Host = 0 = kein Countdown).
    var countdownRemaining by remember(roundStartCounter) {
        mutableStateOf(countdownSeconds)
    }
    var lastTimeTickSecond by remember(roundStartCounter) {
        mutableIntStateOf(-1)
    }
    var lastBombTickAt by remember(roundStartCounter) {
        mutableStateOf(0.0)
    }
    LaunchedEffect(roundStartCounter) {
        // Neue Runde: Übergangs-Sounds wieder scharf schalten.
        islandProtectedBefore.value = null
        shrinkSeen.value = false
        shrinkAnnounced.value = false
        if (countdownSeconds > 0.0) {
            feedback?.play(SoundId.COUNTDOWN_TICK)
            feedback?.vibrate(Haptics.COUNTDOWN_TICK)
        }
    }

    val snapshotState = rememberUpdatedState(snapshot)
    val sendInputState = rememberUpdatedState(onSendInput)

    LaunchedEffect(Unit) {
        var lastFrame = 0L
        var sinceSend = 1.0
        while (true) {
            withFrameNanos { frame ->
                val dt = if (lastFrame == 0L) {
                    0.016
                } else {
                    ((frame - lastFrame) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                }
                lastFrame = frame

                // Positionen sanft zum Snapshot ziehen (Interpolation).
                val snap = snapshotState.value
                if (snap != null) {
                    val alpha = 1.0 - exp(-dt * 14.0)
                    snap.players.forEach { snapPlayer ->
                        val target = Vec2(snapPlayer.x, snapPlayer.y)
                        val current = displayPositions[snapPlayer.id]
                        displayPositions[snapPlayer.id] = when {
                            current == null -> target
                            current.distanceTo(target) > 35.0 -> target
                            else -> current + (target - current) * alpha
                        }
                    }
                    if (displayPositions.size > snap.players.size) {
                        val seen = snap.players.mapTo(HashSet()) { it.id }
                        displayPositions.keys.retainAll(seen)
                    }
                }

                // Eingabe ~30×/s an den Host (v0.12.3, flüssiger).
                effectClock += dt
                // Nur filtern, wenn wirklich etwas abgelaufen ist
                // (v0.12.3): sonst erzeugt jeder Frame neue Listen
                // und löst unnötige Recompositions aus.
                if (effects.any { it.isDone(effectClock) }) {
                    effects = effects.filter { !it.isDone(effectClock) }
                }
                if (modifierBursts.any { it.isDone(effectClock) }) {
                    modifierBursts = modifierBursts.filter {
                        !it.isDone(effectClock)
                    }
                }
                if (scorePopups.any { it.isDone(effectClock) }) {
                    scorePopups = scorePopups.filter {
                        !it.isDone(effectClock)
                    }
                }
                if (countdownRemaining > -0.6) {
                    val oldCountdown = countdownRemaining
                    countdownRemaining =
                        RoundCountdown.advance(countdownRemaining, dt)
                    feedback?.onCountdownCrossed(
                        oldCountdown, countdownRemaining
                    )
                }
                // Letzte 10 Sekunden + dringende Bombe (nur Träger).
                val snapNow = snapshotState.value
                if (snapNow != null && countdownRemaining <= 0.0) {
                    if (snapNow.timeLeft in 0.05..10.0) {
                        val second = kotlin.math.ceil(snapNow.timeLeft).toInt()
                        if (second != lastTimeTickSecond) {
                            lastTimeTickSecond = second
                            feedback?.play(SoundId.TIME_TICK)
                        }
                    }
                    val ownNow = snapNow.players
                        .firstOrNull { it.id == ownId }
                    if (ownNow?.role == Role.BOMB &&
                        ownNow.bombUrgency > 0.55
                    ) {
                        val interval = 0.85 - ownNow.bombUrgency * 0.55
                        if (effectClock - lastBombTickAt >= interval) {
                            lastBombTickAt = effectClock
                            feedback?.play(SoundId.BOMB_TICK)
                        }
                    }
                    // Freimal betreten/verlassen (eigene Figur):
                    // Schutz an = Plätschern + Stups, Schutz aus =
                    // kleines „Hopp!“. Erster Snapshot zählt nur
                    // als Ausgangslage (Späteinsteiger).
                    if (ownNow != null) {
                        val protectedNow = ownNow.islandProtected
                        val protectedBefore = islandProtectedBefore.value
                        if (protectedBefore != null &&
                            protectedNow != protectedBefore
                        ) {
                            if (protectedNow) {
                                feedback?.play(SoundId.SAFE_ISLAND)
                                feedback?.vibrate(Haptics.SAFE_ISLAND)
                            } else {
                                feedback?.play(SoundId.SAFE_ISLAND_END)
                            }
                        }
                        islandProtectedBefore.value = protectedNow
                    }
                    // Schrumpf-Start einmal ansagen; wer spät
                    // einsteigt und das Feld schon klein ist, hört
                    // nichts nachträglich.
                    val shrinkingNow = snapNow.modifiers.shrinkingField &&
                        snapNow.baseFieldRadius > 0.0 &&
                        snapNow.fieldRadius <
                        snapNow.baseFieldRadius * 0.999
                    if (!shrinkSeen.value) {
                        shrinkSeen.value = true
                        shrinkAnnounced.value = shrinkingNow
                    } else if (shrinkingNow && !shrinkAnnounced.value) {
                        shrinkAnnounced.value = true
                        feedback?.play(SoundId.FIELD_SHRINK)
                    }
                }
                sinceSend += dt
                if (sinceSend >= 1.0 / 30.0) {
                    sinceSend = 0.0
                    val move = worldInput(
                        preferredInput(
                            joystickValue.value,
                            arenaTouchValue.value
                        )
                    )
                    sendInputState.value(move)
                }
                tick++
            }
        }
    }
    if (tick < 0) return

    val snap = snapshot
    val ownSnap = snap?.players?.firstOrNull { it.id == ownId }
    val ageSeconds = if (snapshotAtNanos == 0L) {
        0.0
    } else {
        ((System.nanoTime() - snapshotAtNanos) / 1_000_000_000.0).coerceIn(0.0, 1.0)
    }
    // Restzeit kommt host-autoritativ aus dem Snapshot; nur die
    // kurze Übertragungszeit wird lokal abgezogen.
    val timeLeft = ((snap?.timeLeft ?: roundSeconds.toDouble()) - ageSeconds)
        .coerceAtLeast(0.0)

    val snapshotStale = snapshotAtNanos != 0L &&
        (System.nanoTime() - snapshotAtNanos) > 2_000_000_000L
    val hint = when {
        snapshotStale -> "Verbindung wackelt – ich komme zurück … 📡"
        snap == null -> "Verbinde … 📡"
        ownSnap == null -> "Du schaust zu 👀"
        else -> modeHint(
            mode = mode,
            role = ownSnap.role,
            immune = ownSnap.immune,
            finished = false,
            islandProtected = ownSnap.islandProtected
        )
    }
    val dashRemaining =
        ((ownSnap?.dashReadyIn ?: 0.0) - ageSeconds).coerceAtLeast(0.0)
    // renderPlayers vor dem Layout berechnen (Arena-Overlay).
    val renderPlayers = if (snap == null) {
        emptyList()
    } else {
        snap.players.mapNotNull { snapPlayer ->
            val meta = players.firstOrNull { it.id == snapPlayer.id }
                ?: return@mapNotNull null
            RenderPlayer(
                id = snapPlayer.id,
                name = meta.name,
                figure = meta.figure,
                pos = displayPositions[snapPlayer.id]
                    ?: Vec2(snapPlayer.x, snapPlayer.y),
                vel = Vec2(snapPlayer.vx, snapPlayer.vy),
                role = snapPlayer.role,
                immune = snapPlayer.immune,
                bombUrgency = snapPlayer.bombUrgency,
                onSafeIsland = snap.safeIsland?.contains(
                    Vec2(snapPlayer.x, snapPlayer.y)
                ) ?: false,
                islandProtected = snapPlayer.islandProtected,
                islandProtectionLeft = (
                    snapPlayer.islandProtectionLeft - ageSeconds
                    ).coerceAtLeast(0.0),
                islandCooldownLeft = (
                    snapPlayer.islandCooldownLeft - ageSeconds
                    ).coerceAtLeast(0.0),
                hasShield = snapPlayer.hasShield,
                turboLeft = (snapPlayer.turboLeft - ageSeconds)
                    .coerceAtLeast(0.0),
                doublePointsLeft = (
                    snapPlayer.doublePointsLeft - ageSeconds
                    ).coerceAtLeast(0.0),
                carriedTreat = snapPlayer.carriedTreat,
                cheats = snapPlayer.cheats,
                lastPlaceCheat = snapPlayer.lastPlaceCheat,
                trail = snap.trails[snapPlayer.id] ?: emptyList()
            )
        }
    }
    // Haptik, wenn der Dash wieder bereit ist (v0.7.1).
    var dashWasReady by remember { mutableStateOf(true) }
    val dashReadyNow = dashRemaining <= 0.0
    LaunchedEffect(dashReadyNow) {
        if (dashReadyNow && !dashWasReady) {
            feedback?.vibrate(Haptics.DASH_READY)
        }
        dashWasReady = dashReadyNow
    }
    // TalkBack: eigene Rolle und feste Zeitpunkte.
    var lastRole by remember { mutableStateOf(ownSnap?.role) }
    LaunchedEffect(ownSnap?.role) {
        val role = ownSnap?.role
        if (role != null && lastRole != null && role != lastRole) {
            announcement =
                AccessibilityLogic.roleAnnouncement(role)
        }
        if (role != null) lastRole = role
    }
    val secondsLeft = kotlin.math.ceil(timeLeft).toInt()
    LaunchedEffect(secondsLeft) {
        AccessibilityLogic.timeAnnouncement(secondsLeft)
            ?.let { announcement = it }
    }
    GameLayout(
        roundKey = partyRound to mode,
        exitLabel = "Verlassen",
        onExit = onLeave,
        joystickSide = joystickSide,
        joystickValue = joystickValue,
        dashReady = dashRemaining <= 0.0,
        dashRemainingSeconds = dashRemaining,
        onDash = {
            onDash()
            feedback?.play(SoundId.DASH)
            feedback?.vibrate(Haptics.DASH)
        },
        parentTimerText = parentTimerText,
        parentTimerAlert = parentTimerAlert,
        cameraMode = cameraMode,
        onToggleCamera = onToggleCamera,
        threeDControlMode = threeDControlMode,
        onCycleThreeDControl = onCycleThreeDControl,
        onLookDrag = { dragXPx ->
            threeDHeading.value =
                ThreeDControlLogic.yawAfterDrag(
                    threeDHeading.value, dragXPx
                )
        },
        hud = {
            // Kompakte Kopfzeile (v0.7.4) wie im Training.
            RemainingTimeBadge(
                timeLeftSeconds = timeLeft,
                roundSeconds = roundSeconds.toDouble(),
                modifier = Modifier.width(104.dp)
            )
            val roundScores = snap?.players
                ?.associate { it.id to it.score } ?: emptyMap()
            if (showLiveRank) RankPill(
                rank = liveRank(roundScores, ownId),
                totalRank = if (partyRound > 0) {
                    partyLiveRank(
                        partyTotals.associate { it.id to it.score },
                        roundScores,
                        ownId
                    )
                } else {
                    null
                }
            )
        },
        pills = {
            ModePill(mode, partyRound)
            ModifierPill(snap?.modifiers ?: modifiers)
            PingPill(pingMs, pingAtNanos)
        },
        hintText = if (message != null) "$hint · $message" else hint,
        hintAlert = ownSnap?.role == Role.CATCHER ||
            ownSnap?.role == Role.BOMB,
        controls = controls,
        onSwipeDash = { direction ->
            joystickValue.value = direction
            onSendInput(worldInput(direction))
            onDash()
            feedback?.play(SoundId.DASH)
            feedback?.vibrate(Haptics.DASH)
        },
        arena = {
    ArenaCanvas(
        players = renderPlayers,
        fieldRadius = snap?.fieldRadius ?: 55.0,
        // Basisradius für die Skalierung (Schrumpfen sichtbar);
        // alter Host ohne Basis = aktueller Radius wie früher.
        baseFieldRadius = snap?.baseFieldRadius
            ?.takeIf { it > 0.0 } ?: snap?.fieldRadius ?: 55.0,
        modifiers = snap?.modifiers ?: modifiers,
        arenaForm = snap?.arenaForm ?: arenaForm,
        safeIsland = snap?.safeIsland,
        obstacles = snap?.obstacles ?: emptyList(),
        powerUp = snap?.powerUp?.let { star ->
            RenderPowerUp(
                pos = star.pos,
                kind = star.kind,
                remainingSeconds = (
                    star.remainingSeconds - ageSeconds
                    ).coerceAtLeast(0.0)
            )
        },
        modifierBursts = modifierBursts,
        burstTime = effectClock,
        snacks = snap?.snacks?.map { snack ->
            RenderSnack(
                id = snack.id,
                pos = snack.pos,
                kind = snack.kind,
                remainingSeconds = (
                    snack.remainingSeconds - ageSeconds
                    ).coerceAtLeast(0.0),
                dropped = snack.dropped
            )
        } ?: emptyList(),
        // Popup-Uhr (effectClock) auf Arena-Zeit umrechnen.
        scorePopups = scorePopups.map { popup ->
            popup.copy(
                startSeconds = (snap?.time ?: 0.0) + ageSeconds -
                    (effectClock - popup.startSeconds)
            )
        },
        cameraMode = cameraMode,
        threeDControlMode = threeDControlMode,
        threeDHeadingState = threeDHeading,
        time = (snap?.time ?: 0.0) + ageSeconds,
        mode = mode,
        effects = effects,
        effectTime = effectClock,
        ownId = ownId,
        inputVector = worldInput(
            preferredInput(
                joystickValue.value,
                arenaTouchValue.value
            )
        ),
        onTouchInput = { arenaTouchValue.value = it },
        modifier = Modifier.fillMaxSize()
    )
    CountdownOverlay(
        remainingSeconds = countdownRemaining,
        modifier = Modifier.fillMaxSize()
    )
    TalkBackAnnouncement(announcement)
        }
    )
}
