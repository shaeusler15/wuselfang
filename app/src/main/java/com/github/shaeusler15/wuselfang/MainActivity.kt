package com.github.shaeusler15.wuselfang

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.PartySession
import com.github.shaeusler15.wuselfang.data.ProfileStore
import com.github.shaeusler15.wuselfang.ui.FeedbackPlayer
import com.github.shaeusler15.wuselfang.ui.GameScreen
import com.github.shaeusler15.wuselfang.ui.HostScreen
import com.github.shaeusler15.wuselfang.ui.JoinScreen
import com.github.shaeusler15.wuselfang.ui.ProfileScreen
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.ui.ResultEntry
import com.github.shaeusler15.wuselfang.ui.crownDetail
import com.github.shaeusler15.wuselfang.ui.ResultScreen

private enum class Screen { PROFILE, GAME, RESULT, HOST, JOIN }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WuselfangApp()
        }
    }
}

@Composable
private fun WuselfangApp() {
    val context = LocalContext.current
    val store = remember { ProfileStore(context.applicationContext) }
    var stored by remember { mutableStateOf(store.load()) }
    // Sounds + Haptik (Sprint 5): ein Spieler für die ganze App,
    // Schalter wirken sofort, im Hintergrund ist Ruhe.
    val feedback = remember { FeedbackPlayer(context.applicationContext) }
    LaunchedEffect(stored.feedback) {
        feedback.settings = stored.feedback
    }
    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE ->
                    feedback.foreground = false
                androidx.lifecycle.Lifecycle.Event.ON_RESUME ->
                    feedback.foreground = true
                else -> Unit
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
            feedback.stopAll()
        }
    }
    var screen by remember { mutableStateOf(Screen.PROFILE) }
    var lastGame by remember { mutableStateOf<Game?>(null) }
    var gameKey by remember { mutableIntStateOf(0) }
    // Party-Mix im Training: Rotation + Gesamtrangliste.
    var party by remember { mutableStateOf<PartySession?>(null) }
    var partyTotals by remember {
        mutableStateOf<List<Pair<Int, Double>>>(emptyList())
    }
    var partyNextMode by remember { mutableStateOf<GameModeType?>(null) }

    val colors = lightColorScheme(
        primary = Color(0xFF57A773),
        onPrimary = Color.White,
        secondary = Color(0xFFFFB84D),
        background = Color(0xFFFFF9EC),
        surface = Color.White,
        onBackground = Color(0xFF3B2F2F),
        onSurface = Color(0xFF3B2F2F)
    )

    MaterialTheme(colorScheme = colors) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            BackHandler(enabled = screen != Screen.PROFILE) {
                screen = Screen.PROFILE
            }

            when (screen) {
                Screen.PROFILE -> ProfileScreen(
                    stored = stored,
                    feedback = feedback,
                    onChange = { newStored ->
                        stored = newStored
                        store.save(newStored)
                    },
                    onPlay = {
                        party = if (stored.gameMode == GameModeType.PARTY) {
                            PartySession()
                        } else {
                            null
                        }
                        partyTotals = emptyList()
                        partyNextMode = null
                        gameKey++
                        screen = Screen.GAME
                    },
                    onCreateGame = { screen = Screen.HOST },
                    onJoinGame = { screen = Screen.JOIN }
                )

                Screen.HOST -> HostScreen(
                    profile = stored.effectiveProfile,
                    feedback = feedback,
                    joystickSide = stored.joystickSide,
                    initialBotSkill = stored.botSkill,
                    onBotSkillChange = { skill ->
                        val newStored = stored.copy(botSkill = skill)
                        stored = newStored
                        store.save(newStored)
                    },
                    initialMode = stored.gameMode,
                    onModeChange = { mode ->
                        val newStored = stored.copy(gameMode = mode)
                        stored = newStored
                        store.save(newStored)
                    },
                    initialModifiers = stored.modifiers,
                    onModifiersChange = { modifiers ->
                        val newStored = stored.copy(modifiers = modifiers)
                        stored = newStored
                        store.save(newStored)
                    },
                    onExit = { screen = Screen.PROFILE }
                )

                Screen.JOIN -> JoinScreen(
                    profile = stored.effectiveProfile,
                    feedback = feedback,
                    joystickSide = stored.joystickSide,
                    onExit = { screen = Screen.PROFILE }
                )

                Screen.GAME -> key(gameKey) {
                    GameScreen(
                        profile = stored.effectiveProfile,
                        feedback = feedback,
                        joystickSide = stored.joystickSide,
                        roundSeconds = stored.roundSeconds,
                        botSkill = stored.botSkill,
                        botCount = stored.botCount,
                        mode = party?.currentMode ?: stored.gameMode,
                        modifiers = stored.modifiers,
                        partyRound = party?.roundNumber ?: 0,
                        partyTotals = partyTotals,
                        onRoundEnd = { finishedGame ->
                            lastGame = finishedGame
                            party?.let { session ->
                                finishedGame.players.forEach {
                                    session.ensurePlayer(it.id)
                                }
                                partyNextMode = session.recordRound(
                                    finishedGame.players.associate {
                                        it.id to it.score
                                    }
                                )
                                partyTotals = session.totalRanking()
                            }
                            screen = Screen.RESULT
                        },
                        onExit = {
                            party = null
                            screen = Screen.PROFILE
                        }
                    )
                }

                Screen.RESULT -> {
                    val finishedGame = lastGame
                    if (finishedGame != null) {
                        val session = party
                        if (session != null) {
                            ResultScreen(
                                feedback = feedback,
                                entries = finishedGame.ranking().map { player ->
                                    ResultEntry(
                                        player.name, player.figure,
                                        player.score, player.id == 0,
                                        detail = crownDetail(
                                                finishedGame.modeType,
                                                player.crownSeconds,
                                                player.crownSteals
                                            )
                                    )
                                },
                                mode = finishedGame.modeType,
                                endReason = finishedGame.endReason,
                                totalEntries = partyTotals.map { (id, total) ->
                                    val player = finishedGame.playerById(id)
                                    ResultEntry(
                                        player?.name ?: "Wusel",
                                        player?.figure ?: FigureConfig(),
                                        total,
                                        id == 0
                                    )
                                },
                                partyRound = session.roundNumber,
                                nextMode = partyNextMode,
                                againLabel = "Nächste Party-Runde 🎉",
                                onAgain = {
                                    session.advance()
                                    partyNextMode = null
                                    gameKey++
                                    screen = Screen.GAME
                                },
                                onHome = {
                                    party = null
                                    screen = Screen.PROFILE
                                }
                            )
                        } else {
                            ResultScreen(
                                game = finishedGame,
                                feedback = feedback,
                                onAgain = {
                                    gameKey++
                                    screen = Screen.GAME
                                },
                                onHome = { screen = Screen.PROFILE }
                            )
                        }
                    } else {
                        screen = Screen.PROFILE
                    }
                }
            }
        }
    }
}
