package com.github.shaeusler15.wuselfang

import androidx.activity.compose.LocalActivity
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
import androidx.compose.runtime.CompositionLocalProvider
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
import com.github.shaeusler15.wuselfang.core.AppVersion
import com.github.shaeusler15.wuselfang.core.ChildProfile
import com.github.shaeusler15.wuselfang.core.UpdateLogic
import com.github.shaeusler15.wuselfang.core.SessionState
import com.github.shaeusler15.wuselfang.core.SessionRoundEntry
import com.github.shaeusler15.wuselfang.core.SessionLogic
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ChoreStatus
import com.github.shaeusler15.wuselfang.core.DailyGiftResult
import com.github.shaeusler15.wuselfang.core.KidLogic
import com.github.shaeusler15.wuselfang.core.KidProgress
import com.github.shaeusler15.wuselfang.core.KidSayings
import com.github.shaeusler15.wuselfang.core.OwnRoundStats
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.Sticker
import com.github.shaeusler15.wuselfang.core.ParentModeLogic
import com.github.shaeusler15.wuselfang.core.PartySession
import com.github.shaeusler15.wuselfang.core.RoomKind
import com.github.shaeusler15.wuselfang.core.MainTab
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.PresenceSelf
import com.github.shaeusler15.wuselfang.core.PresenceStatus
import com.github.shaeusler15.wuselfang.core.TimerScreenKind
import com.github.shaeusler15.wuselfang.core.TimeWarning
import com.github.shaeusler15.wuselfang.data.KidStore
import com.github.shaeusler15.wuselfang.data.UpdateFetcher
import com.github.shaeusler15.wuselfang.data.UpdateStore
import com.github.shaeusler15.wuselfang.data.SessionStore
import com.github.shaeusler15.wuselfang.data.ParentModeStore
import com.github.shaeusler15.wuselfang.data.ProfileStore
import com.github.shaeusler15.wuselfang.net.PresenceService
import com.github.shaeusler15.wuselfang.ui.AppBackground
import com.github.shaeusler15.wuselfang.ui.LocalReducedMotion
import com.github.shaeusler15.wuselfang.ui.ChangeParentPinScreen
import com.github.shaeusler15.wuselfang.ui.ChildPickerScreen
import com.github.shaeusler15.wuselfang.ui.ChildTasksScreen
import com.github.shaeusler15.wuselfang.ui.FeedbackPlayer
import com.github.shaeusler15.wuselfang.ui.GameScreen
import com.github.shaeusler15.wuselfang.ui.HostScreen
import com.github.shaeusler15.wuselfang.ui.JoinScreen
import com.github.shaeusler15.wuselfang.ui.MusicPlayer
import com.github.shaeusler15.wuselfang.ui.ParentAreaScreen
import com.github.shaeusler15.wuselfang.ui.ParentGateScreen
import com.github.shaeusler15.wuselfang.ui.ProfileScreen
import com.github.shaeusler15.wuselfang.ui.ResultEntry
import com.github.shaeusler15.wuselfang.ui.crownDetail
import com.github.shaeusler15.wuselfang.ui.snackDetail
import com.github.shaeusler15.wuselfang.ui.ResultScreen
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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
    var kidBanner by remember { mutableStateOf<String?>(null) }

    // Kinder-Paket (v0.8.0): Stickeralbum pro Kind bzw. lokal.
    val kidStore = remember { KidStore(context.applicationContext) }
    val sessionStore = remember {
        SessionStore(context.applicationContext)
    }
    // Sitzungs-Abschluss-Karte (v0.12.0): Stand für Home.
    var sessionState by remember {
        mutableStateOf(sessionStore.load())
    }
    // Update-Hinweis (v0.12.0): bekannte neueste Version,
    // Prüfung höchstens 1x/Tag, offline still.
    val updateStore = remember {
        UpdateStore(context.applicationContext)
    }
    var latestUpdateVersion by remember {
        mutableStateOf(updateStore.latestKnownVersion)
    }
    var dismissedUpdateVersion by remember {
        mutableStateOf(updateStore.dismissedVersion)
    }
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        if (UpdateLogic.checkDue(updateStore.lastCheckMillis, now)) {
            val fetched = withContext(Dispatchers.IO) {
                UpdateFetcher.fetchLatestVersion()
            }
            updateStore.recordCheck(now, fetched)
            if (fetched != null) latestUpdateVersion = fetched
        }
    }
    var kidProgress by remember { mutableStateOf(KidProgress()) }
    var familyWeek by remember {
        mutableStateOf<List<KidProgress>>(emptyList())
    }
    fun kidKey(): String = selectedChildId ?: "local"
    fun refreshFamilyWeek() {
        familyWeek = kidStore.loadAll().values
            .map { KidLogic.rolloverWeek(it, LocalDate.now().toEpochDay()) }
            .filter {
                it.displayName.isNotBlank() || it.totalRounds > 0 ||
                    it.totalTasks > 0
            }
            .sortedBy { it.displayName.lowercase() }
    }
    fun saveKid(key: String, progress: KidProgress) {
        kidStore.save(key, progress)
        if (key == kidKey()) kidProgress = progress
        refreshFamilyWeek()
    }
    fun awardRound(stats: OwnRoundStats): List<Sticker> {
        val key = kidKey()
        val current = kidStore.load(key).copy(
            displayName = stored.profile.name
        )
        val result = KidLogic.awardRound(
            current, stats, LocalDate.now().toEpochDay()
        )
        saveKid(key, result.progress)
        return result.newStickers
    }
    /**
     * Sitzung (v0.11.0): nur mit mindestens zwei echten
     * Menschen, Bots zählen nicht. Persistiert lokal.
     */
    fun recordSessionRound(
        entries: List<ResultEntry>
    ): SessionState? {
        val humans = entries.filter { !it.isBot }
        if (humans.size < 2) return null
        val winnerName = entries.firstOrNull()?.name
        val updated = SessionLogic.recordRound(
            sessionStore.load(),
            humans.map { entry ->
                SessionRoundEntry(
                    name = entry.name,
                    points = entry.score.toInt(),
                    won = entry.name == winnerName,
                    catches = entry.catches,
                    snacks = entry.snacksEaten
                )
            },
            System.currentTimeMillis()
        )
        sessionStore.save(updated)
        sessionState = updated
        return updated
    }
    fun awardFriendJoined() {
        val key = kidKey()
        val current = kidStore.load(key).copy(
            displayName = stored.profile.name
        )
        val result = KidLogic.awardFriendJoined(current)
        saveKid(key, result.progress)
    }
    fun claimDailyGift(): DailyGiftResult {
        val key = kidKey()
        val current = kidStore.load(key).copy(
            displayName = stored.profile.name
        )
        val result = KidLogic.claimDailyGift(
            current, LocalDate.now().toEpochDay()
        )
        saveKid(key, result.progress)
        return result
    }

    fun saveParent(newState: com.github.shaeusler15.wuselfang.core.ParentModeState) {
        val before = parentState
        parentState = newState
        parentStore.save(newState)
        // Gedankte Beiträge (inkl. Vertrauens-Beiträge):
        // Sticker + Jubel für das Kind (v0.8.0). Erkannt am
        // Übergang nach DONE.
        val thankedByChild = newState.tasks
            .filter { task ->
                task.status == ChoreStatus.DONE &&
                    before.tasks.firstOrNull { it.id == task.id }
                        ?.status != ChoreStatus.DONE
            }
            .groupBy { it.childId }
        if (thankedByChild.isNotEmpty()) {
            thankedByChild.forEach { (childId, tasks) ->
                val childName = newState.child(childId)?.name ?: ""
                val current = kidStore.load(childId).copy(
                    displayName = childName
                )
                val result = KidLogic.awardTasks(
                    current, tasks.size,
                    LocalDate.now().toEpochDay()
                )
                saveKid(childId, result.progress)
            }
            val firstChild = thankedByChild.keys.firstOrNull()
                ?.let { newState.child(it) }
            kidBanner = "💛 Danke fürs Helfen, " +
                (firstChild?.name ?: stored.profile.name) + "! " +
                KidSayings.cheer(
                    firstChild?.name ?: stored.profile.name
                )
        }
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
    // Stickeralbum-Stand des aktiven Kindes/Spielers laden.
    LaunchedEffect(selectedChildId) {
        val loaded = KidLogic.rolloverWeek(
            kidStore.load(kidKey()), LocalDate.now().toEpochDay()
        )
        kidProgress = loaded
        refreshFamilyWeek()
    }
    // Danke-Banner (Beitrag gedankt) mit Sound, kurz sichtbar.
    LaunchedEffect(kidBanner) {
        if (kidBanner != null) {
            feedback.play(SoundId.CHEER)
            delay(5000)
            kidBanner = null
        }
    }
    // Leise Menü-Musik (v0.8.0): nur Menü + Vordergrund,
    // im Spiel/Lobby aus, Sounds-aus schaltet sie mit ab.
    val musicPlayer = remember { MusicPlayer() }
    DisposableEffect(musicPlayer) {
        onDispose { musicPlayer.stop() }
    }
    var appForeground by remember { mutableStateOf(true) }
    val activity = LocalActivity.current as? ComponentActivity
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

    // Online-Wusel (v0.16.0): andere Wusel im gleichen WLAN
    // auf Home sehen und selbst sichtbar sein. Nur im
    // Vordergrund und nur wenn eingeschaltet (Standard an);
    // kein Server/Konto, UDP-Broadcast nur im lokalen Netz.
    // In der Kinder-Auswahl (Eltern-Modus, noch kein Kind)
    // bleibt die Bühne leer statt ein falsches Profil zu zeigen.
    val presenceService = remember {
        PresenceService(context.applicationContext)
    }
    var netPresenceStatus by remember {
        mutableStateOf<PresenceStatus?>(null)
    }
    LaunchedEffect(screen) {
        if (screen != Screen.HOST && screen != Screen.JOIN) {
            netPresenceStatus = null
        }
    }
    val presenceStatus = when (screen) {
        Screen.HOST, Screen.JOIN ->
            netPresenceStatus ?: PresenceStatus.LOBBY
        Screen.GAME, Screen.RESULT -> PresenceStatus.PLAYING
        else -> PresenceStatus.HOME
    }
    val presenceSelf = PresenceSelf(
        name = stored.profile.name,
        figure = stored.profile.figure,
        version = AppVersion.NAME,
        status = presenceStatus,
        personality = stored.profile.personality
    )
    val presenceActive = stored.onlineWuselEnabled &&
        appForeground &&
        !(parentActive && selectedChild == null)
    LaunchedEffect(presenceActive, presenceSelf) {
        if (presenceActive) {
            presenceService.start(presenceSelf)
        } else {
            presenceService.stop()
        }
    }
    DisposableEffect(presenceService) {
        onDispose { presenceService.stop() }
    }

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
                catchEffect = stored.catchEffect,
                personality = child.personality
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
     * Eltern-Modus ab 2 Minuten Restzeit (Basiszeit +
     * Zusatzzeit, Tagesmaximum beachtet). Sonst ruhig zur
     * Absprache mit Tagesabschluss – Wusel/Album bleiben
     * immer besuchbar, Beiträge sind nie Bedingung.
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

    // Spielzeit-Timer (V2): zählt monotone Vordergrund-Zeit
    // nur in Spiel-Screens; Menüs, Wusel-Besuch, Album und
    // Absprache zählen nie. Bucht sekundenweise ab (erst
    // Basiszeit, dann Zusatzzeit) und speichert sofort.
    // Laufende Runde wird nie abgebrochen; Warnungen 5/1 Min.
    val screenKind = when (screen) {
        Screen.GAME, Screen.HOST, Screen.JOIN, Screen.RESULT ->
            TimerScreenKind.SESSION
        Screen.PROFILE, Screen.CHILD_TASKS -> TimerScreenKind.APP
        Screen.PARENT_GATE, Screen.PARENT_AREA,
        Screen.PARENT_PIN_CHANGE -> TimerScreenKind.PARENT
    }
    LaunchedEffect(
        screen, stored.feedback, appForeground
    ) {
        musicPlayer.shouldPlay = appForeground &&
            stored.feedback.soundEnabled &&
            stored.feedback.musicEnabled &&
            screen != Screen.GAME &&
            screen != Screen.HOST &&
            screen != Screen.JOIN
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
                    timeBanner = "⏰ Noch 5 Minuten Spielzeit 💛"
                    feedback.play(SoundId.TIME_TICK)
                }
                TimeWarning.ONE_MINUTE -> {
                    timeBanner = "Gleich ist deine Zeit für heute " +
                        "um. Die Runde spielen wir zu Ende 💛"
                    feedback.play(SoundId.TIME_TICK)
                }
                TimeWarning.EMPTY -> {
                    timeBanner = if (currentScreen == Screen.PROFILE) {
                        "Deine Spielzeit für heute ist um. " +
                            "Morgen gibt es neue Basiszeit 🌅"
                    } else {
                        "Zeit für heute um – diese Runde " +
                            "spielen wir zu Ende 💛"
                    }
                    feedback.play(SoundId.TIME_TICK)
                    // Laufende Runde/Session nie abbrechen;
                    // nur der nächste Start ist blockiert.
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

    // Warmes Farbsystem (v0.10.0, core/Design.kt): Creme,
    // Wiesen-Grün, Honig – keine kalten Grauflächen.
    val colors = lightColorScheme(
        primary = Color(0xFF43A85C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE3F4DC),
        onPrimaryContainer = Color(0xFF2E7D4F),
        secondary = Color(0xFFFFB84D),
        onSecondary = Color(0xFF3B2F2F),
        secondaryContainer = Color(0xFFFFE3C2),
        onSecondaryContainer = Color(0xFF6B5B4A),
        tertiary = Color(0xFFFF8FA3),
        background = Color(0xFFFFF6E8),
        surface = Color(0xFFFFFCF4),
        surfaceVariant = Color(0xFFFFF0DC),
        onBackground = Color(0xFF3B2F2F),
        onSurface = Color(0xFF3B2F2F),
        onSurfaceVariant = Color(0xFF6B5B4A),
        outline = Color(0xFFF0DEC3)
    )

    MaterialTheme(colorScheme = colors) {
      CompositionLocalProvider(
        LocalReducedMotion provides stored.reducedMotion
      ) {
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
            // Räume (v0.14.0): Tab-Seiten sind eigene Räume,
            // Familienbereich/Spiel-Einstellungen = Werkstatt,
            // Lobby/Spiel ruhig auf der Bühne.
            var currentTab by remember {
                mutableStateOf(MainTab.HOME)
            }
            var roomPosition by remember {
                androidx.compose.runtime.mutableFloatStateOf(0f)
            }
            val room = when (screen) {
                Screen.PROFILE -> RoomKind.forTab(currentTab)
                Screen.PARENT_GATE, Screen.PARENT_AREA,
                Screen.PARENT_PIN_CHANGE -> RoomKind.WORKSHOP
                Screen.CHILD_TASKS -> RoomKind.COLLECTION
                else -> RoomKind.STAGE
            }
            AppBackground(
                settings = stored.background,
                reduced = screen == Screen.GAME ||
                    screen == Screen.HOST ||
                    screen == Screen.JOIN,
                modifier = Modifier.fillMaxSize(),
                room = room,
                roomPosition = if (screen == Screen.PROFILE) {
                    roomPosition
                } else {
                    RoomKind.entries.indexOf(room).toFloat()
                }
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
                // Profilauswahl (Familienbereich bleibt erreichbar).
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
                        // Aus dem Familienbereich zurück: Kind-Profil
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
                        feedback = feedback,
                        animated = stored.background.animated,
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
                        // Gestalt + Persönlichkeit ins
                        // Kinderprofil übernehmen.
                        val child = selectedChild
                        if (child != null &&
                            (newStored.profile.figure !=
                                child.figure ||
                                newStored.profile.personality !=
                                child.personality)
                        ) {
                            saveParent(
                                ParentModeLogic.updateChild(
                                    parentState, child.id
                                ) {
                                    it.copy(
                                        figure =
                                            newStored.profile.figure,
                                        personality =
                                            newStored.profile
                                                .personality
                                    )
                                }
                            )
                        }
                    },
                    onCreateGame = {
                        enterSession(Screen.HOST) {}
                    },
                    onJoinGame = {
                        enterSession(Screen.JOIN) {}
                    },
                    child = selectedChild,
                    parentState = if (parentActive) parentState else null,
                    onParentStateChange = { saveParent(it) },
                    kidProgress = kidProgress,
                    familyWeek = familyWeek,
                    todayEpochDay = today(),
                    onClaimDailyGift = { claimDailyGift() },
                    onEasterEgg = { sticker ->
                        val key = kidKey()
                        val current = kidStore.load(key).copy(
                            displayName = stored.profile.name
                        )
                        saveKid(
                            key,
                            KidLogic.awardEasterEgg(
                                current, sticker
                            ).progress
                        )
                    },
                    onOpenTasks = { screen = Screen.CHILD_TASKS },
                    onSwitchChild = {
                        switchFromChildId = selectedChildId
                        selectedChildId = null
                    },
                    onOpenParentMode = {
                        openParentArea(Screen.PROFILE)
                    },
                    updateVersion = latestUpdateVersion?.takeIf {
                        UpdateLogic.shouldShow(
                            latestVersion = it,
                            currentVersion = AppVersion.NAME,
                            dismissedVersion =
                                dismissedUpdateVersion,
                            parentModeActive = parentActive
                        )
                    },
                    onOpenUpdate = {
                        try {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent
                                        .ACTION_VIEW,
                                    android.net.Uri.parse(
                                        AppVersion.DOWNLOAD_URL
                                    )
                                )
                            )
                        } catch (e: Exception) {
                            // Kein Browser: still nichts tun.
                        }
                    },
                    onCheckUpdate = {
                        // Manuell (v0.12.1): Drosselung umgehen,
                        // Ergebnis auch für die Home-Karte merken.
                        val fetched = withContext(Dispatchers.IO) {
                            UpdateFetcher.fetchLatestVersion()
                        }
                        updateStore.recordCheck(
                            System.currentTimeMillis(), fetched
                        )
                        if (fetched != null) {
                            latestUpdateVersion = fetched
                        }
                        fetched
                    },
                    showUpdateButton = !parentActive,
                    onDismissUpdate = {
                        latestUpdateVersion?.let { version ->
                            updateStore.dismiss(version)
                            dismissedUpdateVersion = version
                        }
                    },
                    sessionSummary = SessionLogic.summaryToShow(
                        sessionState,
                        System.currentTimeMillis()
                    ),
                    onDismissSessionSummary = {
                        val dismissed =
                            SessionLogic.dismissSummary(sessionState)
                        sessionStore.save(dismissed)
                        sessionState = dismissed
                    },
                    onCurrentTab = { currentTab = it },
                    onRoomPosition = { roomPosition = it },
                    onlinePeers = presenceService.peers
                )

                screen == Screen.HOST -> HostScreen(
                    showLiveRank = stored.showLiveRank,
                    profile = stored.effectiveProfile,
                    feedback = feedback,
                    joystickSide = stored.joystickSide,
                    controls = stored.controls,
                    initialBotCount = stored.botCount,
                    onBotCountChange = { count ->
                        val newStored = stored.copy(botCount = count)
                        stored = newStored
                        store.save(newStored)
                    },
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
                    initialCheatsEnabled = stored.cheatsEnabled,
                    onCheatsEnabledChange = { enabled ->
                        val newStored =
                            stored.copy(cheatsEnabled = enabled)
                        stored = newStored
                        store.save(newStored)
                    },
                    initialArenaForm = stored.arenaForm,
                    onArenaFormChange = { form ->
                        val newStored =
                            stored.copy(arenaForm = form)
                        stored = newStored
                        store.save(newStored)
                    },
                    canStartRound = { canStartNewRound() },
                    parentTimerText = parentTimerText,
                    parentTimerAlert = parentTimerAlert,
                    onRoundAwarded = { awardRound(it) },
                    lifetimeBefore = kidProgress.lifetimePoints,
                    onSessionRound = { recordSessionRound(it) },
                    onFriendJoined = { awardFriendJoined() },
                    onPresenceStatus = { netPresenceStatus = it },
                    cameraMode = stored.cameraMode,
                    threeDControlMode = stored.threeDControlMode,
                    onCycleThreeDControl = {
                        val newStored = stored.copy(
                            threeDControlMode =
                                stored.threeDControlMode.toggled()
                        )
                        stored = newStored
                        store.save(newStored)
                    },
                    onToggleCamera = {
                        val newStored = stored.copy(
                            cameraMode = stored.cameraMode.toggled()
                        )
                        stored = newStored
                        store.save(newStored)
                    },
                    onExit = { screen = Screen.PROFILE }
                )

                screen == Screen.JOIN -> JoinScreen(
                    showLiveRank = stored.showLiveRank,
                    profile = stored.effectiveProfile,
                    feedback = feedback,
                    joystickSide = stored.joystickSide,
                    controls = stored.controls,
                    canStartRound = { canStartNewRound() },
                    parentTimerText = parentTimerText,
                    parentTimerAlert = parentTimerAlert,
                    onRoundAwarded = { awardRound(it) },
                    lifetimeBefore = kidProgress.lifetimePoints,
                    onSessionRound = { recordSessionRound(it) },
                    onFriendJoined = { awardFriendJoined() },
                    onPresenceStatus = { netPresenceStatus = it },
                    cameraMode = stored.cameraMode,
                    threeDControlMode = stored.threeDControlMode,
                    onCycleThreeDControl = {
                        val newStored = stored.copy(
                            threeDControlMode =
                                stored.threeDControlMode.toggled()
                        )
                        stored = newStored
                        store.save(newStored)
                    },
                    onToggleCamera = {
                        val newStored = stored.copy(
                            cameraMode = stored.cameraMode.toggled()
                        )
                        stored = newStored
                        store.save(newStored)
                    },
                    onExit = { screen = Screen.PROFILE }
                )

                screen == Screen.GAME -> key(gameKey) {
                    GameScreen(
                        showLiveRank = stored.showLiveRank,
                        profile = stored.effectiveProfile,
                        feedback = feedback,
                        joystickSide = stored.joystickSide,
                        controls = stored.controls,
                        roundSeconds = stored.roundSeconds,
                        botSkill = stored.botSkill,
                        botCount = stored.botCount,
                        mode = party?.currentMode ?: stored.gameMode,
                        modifiers = stored.modifiers,
                        arenaForm = stored.arenaForm,
                        parentTimerText = parentTimerText,
                        parentTimerAlert = parentTimerAlert,
                        partyRound = party?.roundNumber ?: 0,
                        partyTotals = partyTotals,
                        cameraMode = stored.cameraMode,
                    threeDControlMode = stored.threeDControlMode,
                    onCycleThreeDControl = {
                        val newStored = stored.copy(
                            threeDControlMode =
                                stored.threeDControlMode.toggled()
                        )
                        stored = newStored
                        store.save(newStored)
                    },
                        onToggleCamera = {
                            val newStored = stored.copy(
                                cameraMode =
                                    stored.cameraMode.toggled()
                            )
                            stored = newStored
                            store.save(newStored)
                        },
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
                                        detail = listOfNotNull(
                                            crownDetail(
                                                finishedGame.modeType,
                                                player.crownSeconds,
                                                player.crownSteals
                                            ),
                                            snackDetail(
                                                player.snacksEaten,
                                                player.snackPoints,
                                                player.treatsCollected,
                                                player.treatsStolen
                                            )
                                        ).joinToString(" · ")
                                            .ifEmpty { null },
                                        catches = player.catches,
                                        frees = player.frees,
                                        crownSeconds = player.crownSeconds,
                                        crownSteals = player.crownSteals,
                                        bombPasses = player.bombPasses,
                                        bombExplosions = player.bombExplosions,
                                        dashes = player.dashes,
                                        snacksEaten = player.snacksEaten,
                                        snackPoints = player.snackPoints,
                                        treatsCollected =
                                            player.treatsCollected,
                                        treatsStolen = player.treatsStolen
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
                                onRoundAwarded = { awardRound(it) },
                    lifetimeBefore = kidProgress.lifetimePoints,
                    onSessionRound = { recordSessionRound(it) },
                                againLabel = "Nächste Party-Runde 🎉",
                                againEnabled = canStartNewRound(),
                                waitingText = if (canStartNewRound()) {
                                    null
                                } else {
                                    "Deine Spielzeit für heute ist " +
                                        "um. Morgen gibt es neue " +
                                        "Basiszeit 🌅"
                                },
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
                                onRoundAwarded = { awardRound(it) },
                    lifetimeBefore = kidProgress.lifetimePoints,
                    onSessionRound = { recordSessionRound(it) },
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
                    onCreateGame = { screen = Screen.HOST },
                    onJoinGame = { screen = Screen.JOIN },
                    onCurrentTab = { currentTab = it },
                    onRoomPosition = { roomPosition = it },
                    onlinePeers = presenceService.peers
                )
            }

            val kidCelebration = kidBanner
            if (kidCelebration != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 188.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFF3D6))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = kidCelebration, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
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
}
