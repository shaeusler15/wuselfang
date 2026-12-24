package com.github.shaeusler15.wuselfang

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.ChildProfile
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ParentModeLogic
import com.github.shaeusler15.wuselfang.core.PartySession
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.TimeCountMode
import com.github.shaeusler15.wuselfang.core.TimerScreenKind
import com.github.shaeusler15.wuselfang.core.TimeWarning
import com.github.shaeusler15.wuselfang.data.ParentModeStore
import com.github.shaeusler15.wuselfang.data.ProfileStore
import com.github.shaeusler15.wuselfang.ui.AppBackground
import com.github.shaeusler15.wuselfang.ui.ChangeParentPinScreen
import com.github.shaeusler15.wuselfang.ui.ChildPickerScreen
import com.github.shaeusler15.wuselfang.ui.ChildTasksScreen
import com.github.shaeusler15.wuselfang.ui.FeedbackPlayer
import com.github.shaeusler15.wuselfang.ui.GameScreen
import com.github.shaeusler15.wuselfang.ui.HostScreen
import com.github.shaeusler15.wuselfang.ui.JoinScreen
import com.github.shaeusler15.wuselfang.ui.ParentAreaScreen
import com.github.shaeusler15.wuselfang.ui.ParentGateScreen
import com.github.shaeusler15.wuselfang.ui.ProfileScreen
import com.github.shaeusler15.wuselfang.ui.ResultEntry
import com.github.shaeusler15.wuselfang.ui.crownDetail
import com.github.shaeusler15.wuselfang.ui.ResultScreen
import java.time.LocalDate
import kotlinx.coroutines.delay

private enum class Screen {
    PROFILE, GAME, RESULT, HOST, JOIN,
    PARENT_GATE, PARENT_AREA, PARENT_PIN_CHANGE, CHILD_TASKS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-Edge (targetSdk 35 erzwingt es ohnehin):
        // helle Systemleisten mit dunklen Icons passend zum
        // cremefarbenen Hintergrund. Den Abstand zu Status-/
        // Navigationsleiste hält die Safe Area an der Wurzel
        // (windowInsetsPadding unten) für alle Seiten gleich
        // ein – v0.7.4, vorher lag das HUD unter der
        // System-Uhr (Simons Screenshot).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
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
    // Eltern-Modus (v0.7.0): eigener Store, Normalspiel unberührt.
    val parentStore = remember {
        ParentModeStore(context.applicationContext)
    }
    var parentState by remember {
        mutableStateOf(
            ParentModeLogic.rolloverDay(
                parentStore.load(), LocalDate.now().toEpochDay()
            )
        )
    }
    var selectedChildId by remember { mutableStateOf<String?>(null) }
    // Beim Kind-Wechsel: bisheriges Kind, damit Abbrechen dorthin
    // zurückführt und die Profilauswahl es als aktiv zeigt.
    var switchFromChildId by remember { mutableStateOf<String?>(null) }
    var parentReturnScreen by remember { mutableStateOf(Screen.PROFILE) }
    var timeBanner by remember { mutableStateOf<String?>(null) }

    fun saveParent(newState: com.github.shaeusler15.wuselfang.core.ParentModeState) {
        parentState = newState
        parentStore.save(newState)
    }

    val parentActive = parentState.enabled
    val selectedChild: ChildProfile? =
        if (parentActive) parentState.child(selectedChildId) else null

    // Sounds + Haptik (Sprint 5): ein Spieler für die ganze App,
    // Schalter wirken sofort, im Hintergrund ist Ruhe.
    val feedback = remember { FeedbackPlayer(context.applicationContext) }
    LaunchedEffect(stored.feedback) {
        feedback.settings = stored.feedback
    }
    var appForeground by remember { mutableStateOf(true) }
    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    feedback.foreground = false
                    appForeground = false
                }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    feedback.foreground = true
                    appForeground = true
                }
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

    fun today(): Long = LocalDate.now().toEpochDay()

    fun selectChild(childId: String) {
        val child = parentState.child(childId) ?: return
        selectedChildId = childId
        switchFromChildId = null
        // Name/Figur kommen aus dem Kinderprofil (nicht Zufall).
        stored = stored.copy(
            profile = PlayerProfile(
                name = child.name.ifEmpty { "Wusel" },
                figure = child.figure,
                catchEffect = stored.catchEffect
            )
        )
        screen = Screen.PROFILE
    }

    fun openParentArea(from: Screen) {
        parentReturnScreen = from
        screen = Screen.PARENT_GATE
    }

    /**
     * Session-Eintritt (Erstellen/Beitreten/Training): im
     * Eltern-Modus nur mit >= 5 Minuten effektivem Guthaben,
     * sonst freundlich zu den Aufgaben statt „gesperrt“.
     */
    fun enterSession(target: Screen, start: () -> Unit) {
        // Tageswechsel auch bei laufender App nachholen.
        val rolled = ParentModeLogic.rolloverDay(parentState, today())
        if (rolled != parentState) saveParent(rolled)
        val child = if (rolled.enabled) {
            rolled.child(selectedChildId)
        } else {
            null
        }
        if (child != null && !ParentModeLogic.canEnterSession(child)) {
            screen = Screen.CHILD_TASKS
            return
        }
        start()
        screen = target
    }

    fun canStartNewRound(): Boolean {
        val child = selectedChild ?: return true
        return ParentModeLogic.canStartNewRound(child)
    }

    // Spielzeit-Timer: zählt monotone Vordergrund-Zeit je nach
    // Eltern-Einstellung (v0.7.1): nur in Spiel-Screens oder
    // solange die App mit aktivem Kind offen ist. Bucht
    // sekundenweise ab und speichert sofort. Laufende Runde wird
    // nie abgebrochen; Warnungen bei 5/1 Min.
    val screenKind = when (screen) {
        Screen.GAME, Screen.HOST, Screen.JOIN, Screen.RESULT ->
            TimerScreenKind.SESSION
        Screen.PROFILE, Screen.CHILD_TASKS -> TimerScreenKind.APP
        Screen.PARENT_GATE, Screen.PARENT_AREA,
        Screen.PARENT_PIN_CHANGE -> TimerScreenKind.PARENT
    }
    val timerCounting = parentActive &&
        ParentModeLogic.shouldCountTime(
            mode = parentState.timeCountMode,
            childActive = selectedChild != null,
            screenKind = screenKind,
            foreground = appForeground
        )
    // Eltern-Timer für die Kopfzeilen (Spiel/Lobby/Podium,
    // v0.7.4) statt überlappender Pille unten.
    val parentTimerRemaining = selectedChild?.let {
        ParentModeLogic.effectiveRemainingSeconds(it)
    }
    val parentTimerText = if (timerCounting &&
        parentTimerRemaining != null
    ) {
        "⏰ ${ParentModeLogic.formatRemaining(parentTimerRemaining)}"
    } else {
        null
    }
    val parentTimerAlert = (parentTimerRemaining ?: Long.MAX_VALUE) <= 300
    val currentScreen by rememberUpdatedState(screen)
    LaunchedEffect(timerCounting, selectedChild?.id, parentActive) {
        if (!timerCounting || selectedChild == null) return@LaunchedEffect
        var lastElapsed = SystemClock.elapsedRealtime()
        var remainderMs = 0L
        while (true) {
            delay(250)
            val nowElapsed = SystemClock.elapsedRealtime()
            val deltaMs = nowElapsed - lastElapsed
            lastElapsed = nowElapsed
            if (!appForeground) continue
            remainderMs += deltaMs
            val wholeSeconds = remainderMs / 1000
            if (wholeSeconds <= 0) continue
            remainderMs -= wholeSeconds * 1000
            val childBefore = parentState.child(selectedChildId)
                ?: continue
            val before =
                ParentModeLogic.effectiveRemainingSeconds(childBefore)
            if (before <= 0) continue
            val newState = ParentModeLogic.tick(
                parentState, childBefore.id, wholeSeconds
            )
            saveParent(newState)
            val childAfter = newState.child(childBefore.id) ?: continue
            val after =
                ParentModeLogic.effectiveRemainingSeconds(childAfter)
            when (ParentModeLogic.crossedWarning(before, after)) {
                TimeWarning.FIVE_MINUTES -> {
                    timeBanner = "⏰ Noch 5 Minuten Spielzeit!"
                    feedback.play(SoundId.TIME_TICK)
                }
                TimeWarning.ONE_MINUTE -> {
                    timeBanner = "⏰ Noch 1 Minute – letzte Runde!"
                    feedback.play(SoundId.TIME_TICK)
                }
                TimeWarning.EMPTY -> {
                    timeBanner = if (currentScreen == Screen.PROFILE) {
                        "⏰ Spielzeit leer – verdiene dir neue Minuten! ⭐"
                    } else {
                        "⏰ Spielzeit leer – diese Runde noch zu Ende! ⭐"
                    }
                    feedback.play(SoundId.TIME_TICK)
                    // In Menüs (App-offen-Modus) freundlich zu den
                    // Aufgaben; laufende Runde/Session nie abbrechen.
                    if (newState.timeCountMode == TimeCountMode.APP_OPEN &&
                        currentScreen == Screen.PROFILE
                    ) {
                        screen = Screen.CHILD_TASKS
                    }
                }
                else -> Unit
            }
        }
    }
    LaunchedEffect(timeBanner) {
        if (timeBanner != null) {
            delay(6000)
            timeBanner = null
        }
    }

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
                screen = when (screen) {
                    Screen.PARENT_AREA, Screen.PARENT_GATE ->
                        parentReturnScreen
                    Screen.PARENT_PIN_CHANGE -> Screen.PARENT_AREA
                    else -> Screen.PROFILE
                }
            }

            // Animierter Hintergrund (v0.7.5) füllt immer das
            // ganze Fenster inkl. hinter den Systemleisten;
            // im Spiel/Lobby stark reduziert (still + heller
            // Schleier), damit die Arena Fokus bleibt.
            AppBackground(
                settings = stored.background,
                reduced = screen == Screen.GAME ||
                    screen == Screen.HOST ||
                    screen == Screen.JOIN,
                modifier = Modifier.fillMaxSize()
            )
            // Safe Area für alle Seiten: nichts unter Status-
            // oder Navigationsleiste / Display-Ausschnitt.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
            when {
                // Eltern-Modus an, aber noch kein Kind gewählt:
                // Profilauswahl (Eltern-Bereich bleibt erreichbar).
                parentActive && selectedChild == null &&
                    screen != Screen.PARENT_GATE &&
                    screen != Screen.PARENT_AREA &&
                    screen != Screen.PARENT_PIN_CHANGE ->
                    ChildPickerScreen(
                        state = parentState,
                        onStateChange = { saveParent(it) },
                        onPick = { selectChild(it) },
                        onParentArea = { openParentArea(Screen.PROFILE) },
                        currentChildId = switchFromChildId,
                        onCancel = switchFromChildId?.let { fromId ->
                            { selectChild(fromId) }
                        }
                    )

                screen == Screen.PARENT_GATE -> ParentGateScreen(
                    state = parentState,
                    onStateChange = { saveParent(it) },
                    onUnlocked = { screen = Screen.PARENT_AREA },
                    onBack = { screen = parentReturnScreen }
                )

                screen == Screen.PARENT_AREA -> ParentAreaScreen(
                    state = parentState,
                    todayEpochDay = today(),
                    onStateChange = { newState ->
                        saveParent(newState)
                        // Gelöschtes Kind darf nicht ausgewählt bleiben.
                        if (newState.child(selectedChildId) == null) {
                            selectedChildId = null
                        }
                        if (newState.child(switchFromChildId) == null) {
                            switchFromChildId = null
                        }
                    },
                    onBack = {
                        // Aus dem Eltern-Bereich zurück: Kind-Profil
                        // (Name/Figur) frisch übernehmen.
                        val childId = selectedChildId
                        if (parentState.enabled && childId != null &&
                            parentState.child(childId) != null
                        ) {
                            selectChild(childId)
                        } else {
                            screen = parentReturnScreen
                        }
                    },
                    onChangeParentPin = {
                        screen = Screen.PARENT_PIN_CHANGE
                    }
                )

                screen == Screen.PARENT_PIN_CHANGE ->
                    ChangeParentPinScreen(
                        state = parentState,
                        onStateChange = { saveParent(it) },
                        onDone = { screen = Screen.PARENT_AREA },
                        onBack = { screen = Screen.PARENT_AREA }
                    )

                screen == Screen.CHILD_TASKS && selectedChild != null ->
                    ChildTasksScreen(
                        state = parentState,
                        child = selectedChild,
                        onStateChange = { saveParent(it) },
                        onBack = { screen = Screen.PROFILE },
                        onParentArea = {
                            openParentArea(Screen.CHILD_TASKS)
                        }
                    )

                screen == Screen.PROFILE -> ProfileScreen(
                    stored = stored,
                    feedback = feedback,
                    onChange = { newStored ->
                        stored = newStored
                        store.save(newStored)
                        // Figur-Änderungen ins Kinderprofil übernehmen.
                        val child = selectedChild
                        if (child != null &&
                            newStored.profile.figure != child.figure
                        ) {
                            saveParent(
                                ParentModeLogic.updateChild(
                                    parentState, child.id
                                ) {
                                    it.copy(
                                        figure = newStored.profile.figure
                                    )
                                }
                            )
                        }
                    },
                    onPlay = {
                        enterSession(Screen.GAME) {
                            party = if (stored.gameMode == GameModeType.PARTY) {
                                PartySession()
                            } else {
                                null
                            }
                            partyTotals = emptyList()
                            partyNextMode = null
                            gameKey++
                        }
                    },
                    onCreateGame = {
                        enterSession(Screen.HOST) {}
                    },
                    onJoinGame = {
                        enterSession(Screen.JOIN) {}
                    },
                    child = selectedChild,
                    onOpenTasks = { screen = Screen.CHILD_TASKS },
                    onSwitchChild = {
                        switchFromChildId = selectedChildId
                        selectedChildId = null
                    },
                    onOpenParentMode = {
                        openParentArea(Screen.PROFILE)
                    }
                )

                screen == Screen.HOST -> HostScreen(
                    profile = stored.effectiveProfile,
                    feedback = feedback,
                    joystickSide = stored.joystickSide,
                    controls = stored.controls,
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
                    canStartRound = { canStartNewRound() },
                    parentTimerText = parentTimerText,
                    parentTimerAlert = parentTimerAlert,
                    onExit = { screen = Screen.PROFILE }
                )

                screen == Screen.JOIN -> JoinScreen(
                    profile = stored.effectiveProfile,
                    feedback = feedback,
                    joystickSide = stored.joystickSide,
                    controls = stored.controls,
                    canStartRound = { canStartNewRound() },
                    parentTimerText = parentTimerText,
                    parentTimerAlert = parentTimerAlert,
                    onExit = { screen = Screen.PROFILE }
                )

                screen == Screen.GAME -> key(gameKey) {
                    GameScreen(
                        profile = stored.effectiveProfile,
                        feedback = feedback,
                        joystickSide = stored.joystickSide,
                        controls = stored.controls,
                        roundSeconds = stored.roundSeconds,
                        botSkill = stored.botSkill,
                        botCount = stored.botCount,
                        mode = party?.currentMode ?: stored.gameMode,
                        modifiers = stored.modifiers,
                        parentTimerText = parentTimerText,
                        parentTimerAlert = parentTimerAlert,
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

                screen == Screen.RESULT -> {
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
                                againEnabled = canStartNewRound(),
                                parentTimerText = parentTimerText,
                                onAgain = {
                                    if (canStartNewRound()) {
                                        session.advance()
                                        partyNextMode = null
                                        gameKey++
                                        screen = Screen.GAME
                                    }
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
                                againEnabled = canStartNewRound(),
                                parentTimerText = parentTimerText,
                                onAgain = {
                                    if (canStartNewRound()) {
                                        gameKey++
                                        screen = Screen.GAME
                                    }
                                },
                                onHome = { screen = Screen.PROFILE }
                            )
                        }
                    } else {
                        screen = Screen.PROFILE
                    }
                }

                else -> ProfileScreen(
                    stored = stored,
                    feedback = feedback,
                    onChange = { newStored ->
                        stored = newStored
                        store.save(newStored)
                    },
                    onPlay = { screen = Screen.GAME },
                    onCreateGame = { screen = Screen.HOST },
                    onJoinGame = { screen = Screen.JOIN }
                )
            }

            // Timer-Pille nur noch auf Menü-Seiten (im Spiel,
            // in der Lobby und auf dem Podium steht der Timer
            // in der Kopfzeile, v0.7.4) und über der unteren
            // Daumenleiste statt darüber zu liegen.
            val childInSession = selectedChild
            if (timerCounting && childInSession != null &&
                (screen == Screen.PROFILE ||
                    screen == Screen.CHILD_TASKS)
            ) {
                val remaining =
                    ParentModeLogic.effectiveRemainingSeconds(childInSession)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 92.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            when {
                                remaining <= 60 -> Color(0xFFF9DEDC)
                                remaining <= 300 -> Color(0xFFFFF3D6)
                                else -> Color(0xFFEAF7E3)
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "⏰ ${ParentModeLogic.formatRemaining(remaining)}",
                        fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF3B2F2F)
                    )
                }
            }
            val banner = timeBanner
            if (banner != null && selectedChild != null &&
                screenKind != TimerScreenKind.PARENT
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 136.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF3B2F2F))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = banner, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, color = Color.White
                    )
                }
            }
            }
        }
    }
}
