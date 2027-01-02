package com.github.shaeusler15.wuselfang.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.AppVersion
import com.github.shaeusler15.wuselfang.core.SessionSummary
import com.github.shaeusler15.wuselfang.core.BackgroundTheme
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.ThreeDControlMode
import com.github.shaeusler15.wuselfang.core.DailyGiftResult
import com.github.shaeusler15.wuselfang.core.KidProgress
import com.github.shaeusler15.wuselfang.core.Personality
import com.github.shaeusler15.wuselfang.core.PersonalityLogic
import com.github.shaeusler15.wuselfang.core.MainTab
import com.github.shaeusler15.wuselfang.core.TabLogic
import com.github.shaeusler15.wuselfang.core.Sticker
import com.github.shaeusler15.wuselfang.core.WarmPalette
import com.github.shaeusler15.wuselfang.core.ControlMode
import com.github.shaeusler15.wuselfang.core.ControlSettings
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.CATCH_EFFECT_EMOJIS
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.CheatLogic
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.ChildProfile
import com.github.shaeusler15.wuselfang.core.ParentModeState
import com.github.shaeusler15.wuselfang.core.EffectPreviewLogic
import com.github.shaeusler15.wuselfang.core.RandomWusel
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.SoundPack
import com.github.shaeusler15.wuselfang.core.PresencePeer
import com.github.shaeusler15.wuselfang.data.JoystickSide
import com.github.shaeusler15.wuselfang.data.StoredProfile

/**
 * Bereiche des Startbildschirms (UI-Überarbeitung v0.5.0, Simons
 * Wunsch: „maximal überladen“ war der alte Ein-Bildschirm-Editor).
 * Start zeigt nur Figur/Name, drei Einstiege und die großen
 * Spiel-Buttons unten (daumenfreundlich); alles andere liegt in
 * klar getrennten Bereichen, einen Tipp entfernt.
 */
private enum class ProfileSection { HOME, FIGURE, GAME, SETTINGS, ALBUM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    stored: StoredProfile,
    feedback: FeedbackPlayer? = null,
    onChange: (StoredProfile) -> Unit,
    onCreateGame: () -> Unit,
    onJoinGame: () -> Unit,
    /** Aktives Kinderprofil (Eltern-Modus), null = Normalspiel. */
    child: ChildProfile? = null,
    /** Familienabsprache-Stand für Zeit-Anzeige/Erinnerung. */
    parentState: ParentModeState? = null,
    onParentStateChange: (ParentModeState) -> Unit = {},
    onOpenTasks: () -> Unit = {},
    onSwitchChild: () -> Unit = {},
    onOpenParentMode: () -> Unit = {},
    /** Stickeralbum-Fortschritt (v0.8.0). */
    kidProgress: KidProgress = KidProgress(),
    familyWeek: List<KidProgress> = emptyList(),
    todayEpochDay: Long = 0,
    onClaimDailyGift: () -> DailyGiftResult = {
        DailyGiftResult(kidProgress, sticker = null)
    },
    onEasterEgg: (Sticker) -> Unit = {},
    /** Update-Hinweis (v0.12.0), null = keine Karte. */
    updateVersion: String? = null,
    onOpenUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    /** Manuelle Update-Prüfung (v0.12.1), null = Fehler. */
    onCheckUpdate: suspend () -> String? = { null },
    /** Button nur ohne aktives Kind (Eltern-Gate). */
    showUpdateButton: Boolean = true,
    /** Sitzungs-Abschluss (v0.12.0), null = keine Karte. */
    sessionSummary: SessionSummary? = null,
    onDismissSessionSummary: () -> Unit = {},
    /** Aktueller Tab (Räume-Hintergrund wechselt mit). */
    onCurrentTab: (MainTab) -> Unit = {},
    /** Kontinuierliche Raum-Position 0..3 (Panorama). */
    onRoomPosition: (Float) -> Unit = {},
    /** Andere Wusel im gleichen WLAN (v0.16.0, Home-Bühne). */
    onlinePeers: List<PresencePeer> = emptyList()
) {
    // Tab navigation (v0.10.0, order v0.13.0): Home,
    // Wusel, Album, Optionen far right; swiping switches
    // the tab. Wide screens (v0.25.2, Simon, foldable
    // opened) show two pages instead of four: Home +
    // Wusel side by side, one swipe to Album + Optionen.
    // Reversible: narrow screens keep the old pager.
    var gameSettingsOpen by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val narrowPager = rememberPagerState(
        pageCount = { TabLogic.tabs.size }
    )
    val widePager = rememberPagerState(
        pageCount = { com.github.shaeusler15.wuselfang.core
            .WideTabPages.PAGE_COUNT }
    )
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var wide by remember { mutableStateOf(false) }
    // Cute run Home <-> Wusel (v0.25.2).
    var runTrigger by remember { mutableIntStateOf(0) }
    var runDirection by remember { mutableIntStateOf(1) }
    var lastRunMs by remember {
        androidx.compose.runtime.mutableLongStateOf(0L)
    }
    fun startRun(from: MainTab, to: MainTab) {
        if (!com.github.shaeusler15.wuselfang.core
                .WuselRunLogic.shouldRun(from, to)
        ) {
            return
        }
        // Tab tap and pager target both report the same
        // switch; run only once per switch.
        val now = System.currentTimeMillis()
        val dir = com.github.shaeusler15.wuselfang.core
            .WuselRunLogic.direction(from, to)
        if (now - lastRunMs < 400L && dir == runDirection &&
            runTrigger > 0
        ) {
            return
        }
        lastRunMs = now
        runDirection = dir
        runTrigger++
    }
    fun goTab(tab: MainTab) {
        val from = selectedTab
        selectedTab = tab
        startRun(from, tab)
        scope.launch {
            if (wide) {
                widePager.animateScrollToPage(
                    com.github.shaeusler15.wuselfang.core
                        .WideTabPages.pageForTab(tab)
                )
            } else {
                narrowPager.animateScrollToPage(
                    TabLogic.indexOf(tab)
                )
            }
        }
    }
    // Swiping Home <-> Wusel also starts the run: watch
    // the narrow pager's target page.
    androidx.compose.runtime.LaunchedEffect(narrowPager, wide) {
        if (wide) return@LaunchedEffect
        var lastTarget = narrowPager.targetPage
        androidx.compose.runtime.snapshotFlow {
            narrowPager.targetPage
        }.collect { target ->
            if (target != lastTarget) {
                val from = TabLogic.tabAt(lastTarget)
                val to = TabLogic.tabAt(target)
                if (!narrowPager.isScrollInProgress ||
                    com.github.shaeusler15.wuselfang.core
                        .WuselRunLogic.shouldRun(from, to)
                ) {
                    startRun(from, to)
                }
                lastTarget = target
                selectedTab = to
            }
        }
    }
    // Swiping the wide pager moves the selection to
    // the first tab of the newly shown pair.
    androidx.compose.runtime.LaunchedEffect(widePager, wide) {
        if (!wide) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow {
            widePager.targetPage
        }.collect { page ->
            val pair = com.github.shaeusler15.wuselfang
                .core.WideTabPages.tabsForPage(page)
            if (selectedTab !in pair) {
                selectedTab = pair.first()
            }
        }
    }
    // Room background follows the page (parallax 75%).
    // Game settings count as the workshop (Optionen).
    androidx.compose.runtime.LaunchedEffect(
        narrowPager, widePager, wide, gameSettingsOpen,
        selectedTab
    ) {
        onCurrentTab(
            if (gameSettingsOpen) MainTab.SETTINGS
            else selectedTab
        )
        if (gameSettingsOpen) {
            onRoomPosition(3f)
        } else if (wide) {
            androidx.compose.runtime.snapshotFlow {
                widePager.currentPage +
                    widePager.currentPageOffsetFraction
            }.collect { position ->
                onRoomPosition(
                    com.github.shaeusler15.wuselfang.core
                        .WideTabPages.roomPosition(position)
                )
            }
        } else {
            androidx.compose.runtime.snapshotFlow {
                narrowPager.currentPage +
                    narrowPager.currentPageOffsetFraction
            }.collect { position ->
                onRoomPosition(position.coerceIn(0f, 3f))
            }
        }
    }
    BackHandler(enabled = gameSettingsOpen) {
        gameSettingsOpen = false
    }
    BackHandler(
        enabled = !gameSettingsOpen &&
            selectedTab != MainTab.HOME
    ) {
        goTab(MainTab.HOME)
    }

    if (gameSettingsOpen) {
        GameSettingsScreen(
            stored = stored,
            onChange = onChange,
            onBack = { gameSettingsOpen = false }
        )
        return
    }

    @Composable
    fun tabContent(tab: MainTab) {
        when (tab) {
            MainTab.HOME -> ProfileHome(
                stored = stored,
                feedback = feedback,
                onChange = onChange,
                onOpenSection = { section ->
                    when (section) {
                        ProfileSection.FIGURE ->
                            goTab(MainTab.FIGURE)
                        ProfileSection.ALBUM ->
                            goTab(MainTab.ALBUM)
                        ProfileSection.SETTINGS ->
                            goTab(MainTab.SETTINGS)
                        ProfileSection.GAME ->
                            gameSettingsOpen = true
                        ProfileSection.HOME ->
                            goTab(MainTab.HOME)
                    }
                },
                onCreateGame = onCreateGame,
                onJoinGame = onJoinGame,
                child = child,
                parentState = parentState,
                onParentStateChange = onParentStateChange,
                onOpenTasks = onOpenTasks,
                onSwitchChild = onSwitchChild,
                onOpenParentMode = onOpenParentMode,
                kidProgress = kidProgress,
                todayEpochDay = todayEpochDay,
                onEasterEgg = onEasterEgg,
                updateVersion = updateVersion,
                onOpenUpdate = onOpenUpdate,
                onDismissUpdate = onDismissUpdate,
                sessionSummary = sessionSummary,
                onDismissSessionSummary =
                    onDismissSessionSummary,
                onlinePeers = onlinePeers,
                homeVisible = if (wide) {
                    widePager.currentPage == 0
                } else {
                    narrowPager.currentPage == 0
                }
            )
            MainTab.ALBUM -> StickerAlbumScreen(
                progress = kidProgress,
                familyWeek = familyWeek,
                todayEpochDay = todayEpochDay,
                feedback = feedback,
                onClaimDailyGift = onClaimDailyGift,
                onBack = { goTab(MainTab.HOME) },
                inTab = true
            )
            MainTab.FIGURE -> FigureEditorScreen(
                stored = stored,
                feedback = feedback,
                child = child,
                onChange = onChange,
                onBack = { goTab(MainTab.HOME) },
                inTab = true
            )
            MainTab.SETTINGS -> SettingsScreen(
                stored = stored,
                feedback = feedback,
                onChange = onChange,
                onOpenParentMode = onOpenParentMode,
                onCheckUpdate = onCheckUpdate,
                onOpenUpdate = onOpenUpdate,
                showUpdateButton = showUpdateButton,
                onBack = { goTab(MainTab.HOME) },
                inTab = true
            )
        }
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val isWide = ResponsiveLogic.useTwoTabPages(
            maxWidth.value.toInt(), maxHeight.value.toInt()
        )
        androidx.compose.runtime.LaunchedEffect(isWide) {
            if (isWide != wide) {
                wide = isWide
                // Keep the selected tab visible after
                // folding/unfolding.
                if (isWide) {
                    widePager.scrollToPage(
                        com.github.shaeusler15.wuselfang.core
                            .WideTabPages
                            .pageForTab(selectedTab)
                    )
                } else {
                    narrowPager.scrollToPage(
                        TabLogic.indexOf(selectedTab)
                    )
                }
            }
        }
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                if (isWide) {
                    HorizontalPager(
                        state = widePager,
                        modifier = Modifier.fillMaxSize()
                            .testTag("main_pager_wide"),
                        beyondViewportPageCount = 1
                    ) { page ->
                        Row(modifier = Modifier.fillMaxSize()) {
                            com.github.shaeusler15.wuselfang
                                .core.WideTabPages
                                .tabsForPage(page)
                                .forEachIndexed { index, tab ->
                                    if (index > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .padding(
                                                    vertical = 18.dp
                                                )
                                                .background(
                                                    WarmBorder.copy(
                                                        alpha = 0.55f
                                                    )
                                                )
                                                .width(1.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        tabContent(tab)
                                    }
                                }
                        }
                    }
                } else {
                    HorizontalPager(
                        state = narrowPager,
                        modifier = Modifier.fillMaxSize()
                            .testTag("main_pager"),
                        beyondViewportPageCount = 1
                    ) { page ->
                        tabContent(TabLogic.tabAt(page))
                    }
                }
                // The dashing duplicate, above the pages,
                // never blocking touches.
                WuselRunOverlay(
                    figure = stored.profile.figure,
                    trigger = runTrigger,
                    direction = runDirection,
                    wide = isWide,
                    modifier = Modifier.fillMaxSize()
                )
            }
            MainTabBar(
                ownFigure = stored.profile.figure,
                selected = selectedTab,
                onSelect = { tab ->
                    feedback?.play(SoundId.CLICK)
                    goTab(tab)
                }
            )
        }
    }
}

/**
 * Ruhiger Start, Mobile First (docs/LAYOUT.md): Handy hoch
 * eine scrollbare Spalte, Spiel-Buttons fest unten in der
 * Daumenzone. Tablet/Foldable offen (LARGE) und breites
 * Handy quer: zwei Spalten – Figur/Name links, Einstiege
 * und Aktionen rechts unten bei den Daumen.
 */
@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)
@Composable
private fun ProfileHome(
    stored: StoredProfile,
    feedback: FeedbackPlayer?,
    onChange: (StoredProfile) -> Unit,
    onOpenSection: (ProfileSection) -> Unit,
    onCreateGame: () -> Unit,
    onJoinGame: () -> Unit,
    child: ChildProfile? = null,
    parentState: ParentModeState? = null,
    onParentStateChange: (ParentModeState) -> Unit = {},
    onOpenTasks: () -> Unit = {},
    onSwitchChild: () -> Unit = {},
    onOpenParentMode: () -> Unit = {},
    kidProgress: KidProgress = KidProgress(),
    todayEpochDay: Long = 0,
    onEasterEgg: (Sticker) -> Unit = {},
    updateVersion: String? = null,
    onOpenUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    sessionSummary: SessionSummary? = null,
    onDismissSessionSummary: () -> Unit = {},
    onlinePeers: List<PresencePeer> = emptyList(),
    /** Home-Tab sichtbar? Sonst NPC-Animation pausieren. */
    homeVisible: Boolean = true
) {
    val profile = stored.profile

    // Einheitliche Kopfzeile (v0.7.4): Titel + Version rechts.
    val header: @Composable () -> Unit = {
        AppHeader(
            title = "Wuselfang 🐾",
            large = true,
            trailing = {
                Text(
                    text = "v${AppVersion.NAME}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF6B5B4A)
                )
            }
        )
    }
    // Große System-Schrift / kleines Display (Papas Handy,
    // v0.12.1): Bühne und Sprechblase schrumpfen sinnvoll,
    // statt die Figur abzuschneiden; Rest scrollt.
    val compactHome =
        LocalDensity.current.fontScale > 1.15f
    val figureAndName: @Composable () -> Unit = {
        // Figur wird lebendig (v0.8.0): Begrüßung mit Name,
        // wechselnde Sprüche, Hüpfen, Antippen = Kichern +
        // Herzchen. Ändern geht über den 🎨-Knopf/Einstieg.
        var tapCount by remember { mutableIntStateOf(0) }
        // Easter Eggs (v0.11.1): Purzelbaum, Konfetti, Mini-Wusel.
        val somersault = remember {
            androidx.compose.animation.core.Animatable(0f)
        }
        var confetti by remember { mutableStateOf(false) }
        var miniWusel by remember { mutableStateOf(false) }
        var miniHearts by remember { mutableStateOf(false) }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        androidx.compose.runtime.LaunchedEffect(Unit) {
            // Mini-Wusel huscht selten vorbei.
            while (true) {
                kotlinx.coroutines.delay(
                    (25_000L..50_000L).random()
                )
                miniWusel = true
                kotlinx.coroutines.delay(4_500)
                miniWusel = false
                miniHearts = false
            }
        }
        val context = androidx.compose.ui.platform
            .LocalContext.current
        var saying by remember(
            profile.name, profile.personality, todayEpochDay
        ) {
            // Er merkt sich dich (v0.15.0): letzter Besuch
            // entscheidet über die Rückkehr-Freude.
            val prefs = context.getSharedPreferences(
                "wusel_memory", android.content.Context.MODE_PRIVATE
            )
            val lastSeen = prefs.getLong("last_seen_ms", 0L)
            val now = System.currentTimeMillis()
            prefs.edit().putLong("last_seen_ms", now).apply()
            mutableStateOf(
                PersonalityLogic.greeting(
                    profile.personality,
                    profile.name,
                    java.util.Calendar.getInstance()
                        .get(java.util.Calendar.HOUR_OF_DAY),
                    returning = lastSeen > 0L &&
                        now - lastSeen > 3_600_000L
                )
            )
        }
        var trickTrigger by remember {
            androidx.compose.runtime.mutableIntStateOf(0)
        }
        val tapTimes = remember { mutableListOf<Long>() }
        androidx.compose.runtime.LaunchedEffect(tapCount) {
            if (tapCount == 0) {
                // Ruhig wechselnde Sprüche, nicht nervig.
                var idleIndex = 0
                while (true) {
                    kotlinx.coroutines.delay(14000)
                    idleIndex++
                    saying = PersonalityLogic.idleSaying(
                        profile.personality,
                        todayEpochDay + idleIndex
                    )
                }
            }
        }
        // Endlos-Hüpfen nur bei aktiven System-Animationen,
        // sonst steht der Wusel ruhig (idle für Tests).
        val animationsEnabled = rememberAnimationsEnabled()
        val hop = if (animationsEnabled) {
            val hopTransition = rememberInfiniteTransition(
                label = "figureHop"
            )
            val hopValue by hopTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "hop"
            )
            hopValue
        } else {
            0f
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(WarmPeachSoft.copy(alpha = WarmPalette.SURFACE_ALPHA))
                .border(
                    1.5.dp, WarmBorder,
                    RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 14.dp, vertical = if (compactHome) 7.dp else 10.dp)
        ) {
            Text(
                text = "💬 $saying",
                fontSize = if (compactHome) 15.sp else 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3B2F2F)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactHome) 170.dp else 228.dp),
            contentAlignment = Alignment.Center
        ) {
            // Wusel direkt im Raum (v0.15.0, Simon): keine
            // eigene Bühnen-Karte, Bodenschatten verankert.
            WuselStage(
                figure = profile.figure,
                personality = profile.personality,
                trickTrigger = trickTrigger,
                onTap = {
                    tapCount++
                    val nowMs = System.currentTimeMillis()
                    tapTimes += nowMs
                    feedback?.play(SoundId.GIGGLE)
                    when {
                        PersonalityLogic.isTripleTap(tapTimes) -> {
                            // Versteckte Reaktion + Konfetti.
                            tapTimes.clear()
                            saying = profile.personality
                                .hiddenSaying
                            confetti = true
                            feedback?.play(SoundId.CHEER)
                            onEasterEgg(Sticker.EGG_CONFETTI)
                            scope.launch {
                                kotlinx.coroutines.delay(2_600)
                                confetti = false
                            }
                        }
                        tapCount % 5 == 0 -> {
                            saying = profile.personality
                                .trickSaying
                            trickTrigger++
                            onEasterEgg(Sticker.EGG_SOMERSAULT)
                        }
                        else -> saying = PersonalityLogic
                            .tapSaying(
                                profile.personality,
                                tapCount.toLong()
                            )
                    }
                },
                onPetHappy = {
                    saying = profile.personality.petSaying
                    feedback?.play(SoundId.GIGGLE, 0.7)
                },
                onTrick = {
                    saying = profile.personality
                        .trickSaying
                    feedback?.play(SoundId.CHEER)
                },
                modifier = Modifier
                    .size(if (compactHome) 150.dp else 205.dp)
                    .offset(y = (-4 * hop).dp)
                    .rotate(somersault.value)
            )
            if (tapCount > 0) {
                Text(
                    text = "💖 ✨ 💖",
                    fontSize = 24.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                )
            }
            if (confetti) {
                ConfettiRain()
            }
            if (miniWusel && animationsEnabled) {
                val miniTransition = rememberInfiniteTransition(
                    label = "miniWusel"
                )
                val miniX by miniTransition.animateFloat(
                    initialValue = -140f,
                    targetValue = 140f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 4500),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "miniX"
                )
                Text(
                    text = if (miniHearts) "💖🐭💖" else "🐭💨",
                    fontSize = 26.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = miniX.dp, y = (-8).dp)
                        .clickable {
                            miniHearts = true
                            saying = "Hihi, Mini-Wusel! 🐭💖"
                            feedback?.play(SoundId.GIGGLE)
                            onEasterEgg(Sticker.EGG_MINI_WUSEL)
                        }
                        .padding(8.dp)
                )
            }
            // Online-Wusel (v0.16.0): andere Wusel aus dem
            // gleichen WLAN als kleine NPCs unten auf dem
            // Bühnenboden; eigener Wusel bleibt Hauptfigur.
            if (stored.onlineWuselEnabled) {
                OnlineWuselLayer(
                    peers = onlinePeers,
                    compact = compactHome,
                    feedback = feedback,
                    animate = homeVisible && animationsEnabled,
                    modifier = Modifier.fillMaxSize()
                )
                OnlineWuselStatusPill(
                    peerCount = onlinePeers.size,
                    compact = compactHome,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .widthIn(max = if (compactHome) 185.dp else 220.dp)
                )
            }
            // Name links oben auf der Bühne (v0.13.0, Simon):
            // nur Anzeige, ändern geht im Figur-Bereich.
            // Einzeilig + Ellipsis, damit große Schrift
            // (Papas Handy) nichts abschneidet.
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .widthIn(max = if (compactHome) 110.dp else 150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = WarmPalette.SURFACE_ALPHA))
                    .border(
                        1.5.dp, Color(0xFFE8DFCF),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("home_name")
            ) {
                Text(
                    profile.name,
                    fontSize = if (compactHome) 15.sp else 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF3B2F2F),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (child != null) {
            TimeBanner(
                child,
                extraTimeEnabled = parentState?.extraTimeEnabled == true
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenTasks,
                    modifier = Modifier.height(52.dp)
                        .testTag("open_agreement"),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(
                        "Unsere Absprache 💛", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onSwitchChild,
                    modifier = Modifier.height(52.dp)
                        .testTag("switch_child"),
                    shape = RoundedCornerShape(26.dp)
                ) { Text("Kind wechseln") }
                OutlinedButton(
                    onClick = onOpenParentMode,
                    modifier = Modifier.height(52.dp)
                        .semantics {
                            contentDescription = "Familienbereich"
                        },
                    shape = RoundedCornerShape(26.dp)
                ) { Text("🔐") }
            }
        }
    }
    val entries: @Composable () -> Unit = {
        // Freundliche Beitrags-Erinnerung: nur auf Home,
        // höchstens einmal pro Beitrag und Tag.
        if (child != null && parentState != null) {
            FamilyReminderCard(
                state = parentState,
                child = child,
                todayEpochDay = todayEpochDay,
                onStateChange = onParentStateChange,
                onOpenAgreement = onOpenTasks
            )
        }
        // Hinweis-Karten (v0.12.0) oben bei den Einstiegen,
        // in beiden Layouts gleich, nie über den Spiel-Knöpfen.
        if (updateVersion != null) {
            UpdateCard(
                newVersion = updateVersion,
                onOpen = onOpenUpdate,
                onDismiss = onDismissUpdate
            )
        }
        if (sessionSummary != null) {
            SessionSummaryCard(
                summary = sessionSummary,
                onDismiss = onDismissSessionSummary
            )
        }
        // v0.13.0 (Simon): keine doppelten Knöpfe mehr auf
        // Home – Figur/Album/Optionen sind unten im Menü,
        // Spiel-Einstellungen sitzen als ⚙️ neben
        // „Mit Bots üben“. Hier bleiben nur Hinweis-Karten.
    }
    val actions: @Composable () -> Unit = {
        // Ein klarer nächster Schritt: Erstellen ist der
        // große grüne Haupt-Knopf, Beitreten Honig, Üben
        // ruhig daneben – Farben statt Text erklären.
        // v0.12.2 (Simon): Spiel-Buttons flacher, damit sie
        // prozentual weniger Bildschirmhöhe einnehmen
        // (54/54/50 statt 64/64/58 dp, Touch-Ziel ≥ 48 dp).
        WarmButton(
            modifier = Modifier.testTag("create_game_button"),
            text = "Spiel erstellen 🎉",
            heightDp = 54,
            onClick = {
                feedback?.play(SoundId.CLICK)
                onCreateGame()
            }
        )
        // v0.15.0 (Simon): kein kleiner Einstellungs-Knopf
        // mehr neben Beitreten – Spiel-Einstellungen über
        // Optionen/Lobby, Beitreten volle Breite.
        WarmButton(
            modifier = Modifier.testTag("join_game_button"),
            text = "Spiel beitreten 🐾",
            topColor = Color(0xFFFFC46B),
            bottomColor = Color(0xFFE08A2E),
            contentColor = WarmInk,
            heightDp = 54,
            onClick = {
                feedback?.play(SoundId.CLICK)
                onJoinGame()
            }
        )
    }

    WithWindowSize { widthDp, heightDp ->
        if (ResponsiveLogic.useTwoColumns(widthDp, heightDp)) {
            // LARGE / breites Querformat: Figur links mittig,
            // Einstiege + Spiel-Buttons rechts unten in der
            // Daumenzone (Zwei-Daumen-Bedienung).
            AdaptiveContent(twoColumn = true) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal =
                                LocalContentSidePadding.current,
                            vertical = 16.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        header()
                        Spacer(modifier = Modifier.weight(1f))
                        figureAndName()
                        Spacer(modifier = Modifier.weight(1.4f))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        entries()
                        actions()
                    }
                }
            }
        } else {
            // MOBILE (Referenzfall): eine Spalte, Inhalt
            // scrollt, Spiel-Buttons fest unten beim Daumen.
            AdaptiveContent(
                bottomBar = {
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) { actions() }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal =
                                LocalContentSidePadding.current,
                            vertical = 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    header()
                    figureAndName()
                    entries()
                }
            }
        }
    }
}
/**
 * Kopfzeile der Unterbereiche: nur Titel (v0.7.2). Zurück sitzt
 * unten in der Daumenzone ([ThumbNavBar]), nicht mehr oben.
 */
@Composable
private fun SectionHeader(title: String) {
    SubScreenTitle(title)
}

/** Figur-Editor als eigener Bereich (Vorschau bleibt sichtbar). */
@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class
)
@Composable
private fun FigureEditorScreen(
    stored: StoredProfile,
    feedback: FeedbackPlayer?,
    onChange: (StoredProfile) -> Unit,
    onBack: () -> Unit,
    child: ChildProfile? = null,
    /** Als Tab: keine eigene Zurück-Leiste (Tab-Leiste unten). */
    inTab: Boolean = false
) {
    val profile = stored.profile
    val figure = profile.figure
    var effectPreviewTrigger by remember { mutableIntStateOf(0) }
    // Zufall-Schutz (v0.12.2) auch im Editor.
    var showRandomConfirm by remember { mutableStateOf(false) }
    var randomUndo by remember {
        mutableStateOf<com.github.shaeusler15.wuselfang.core.RandomUndo?>(null)
    }
    if (showRandomConfirm) {
        RandomConfirmDialog(
            onCancel = { showRandomConfirm = false },
            onConfirm = {
                showRandomConfirm = false
                randomUndo =
                    com.github.shaeusler15.wuselfang.core.RandomUndo(profile)
                val random = RandomWusel.create()
                onChange(
                    stored.copy(
                        profile = if (child != null) {
                            profile.copy(
                                figure = random.figure,
                                personality = random.personality
                            )
                        } else {
                            random.copy(cheats = profile.cheats)
                        }
                    )
                )
            }
        )
    }

    fun updateFigure(newFigure: FigureConfig) {
        onChange(stored.copy(profile = profile.copy(figure = newFigure)))
    }

    // Zufalls-Button (v0.7.2 wieder im Editor, fehlte nach dem
    // Settings-Umbau): würfelt Name + Figur neu, der Fang-Effekt
    // bleibt unverändert. Im Eltern-Modus bleibt der Kindername
    // stehen, nur die Figur wird neu gewürfelt.
    val randomButton: @Composable () -> Unit = {
        OutlinedButton(
            onClick = {
                feedback?.play(SoundId.CLICK)
                showRandomConfirm = true
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = WarmCard.copy(
                    alpha = WarmPalette.WUSEL_GROUP_ALPHA
                )
            )
        ) {
            Text(
                if (child != null) {
                    "🎲 Zufallsfigur"
                } else {
                    "🎲 Zufall – neuer Name & neuer Wusel"
                },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
        randomUndo?.let { undo ->
            OutlinedButton(
                onClick = {
                    onChange(stored.copy(profile = undo.undo()))
                    randomUndo = null
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
                    .testTag("random_undo_button"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = WarmCard.copy(
                        alpha = WarmPalette.WUSEL_GROUP_ALPHA
                    )
                )
            ) {
                Text(
                    com.github.shaeusler15.wuselfang.core.RandomGuard.UNDO,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    val preview: @Composable (Int) -> Unit = { previewDp ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((previewDp + 16).dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFFEAF7E3))
                .border(2.dp, Color(0xFFB8E4C0), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            var editorTrick by remember {
                androidx.compose.runtime.mutableIntStateOf(0)
            }
            WuselStage(
                figure = figure,
                personality = profile.personality,
                trickTrigger = editorTrick,
                onTap = { feedback?.play(SoundId.GIGGLE) },
                onPetHappy = {
                    feedback?.play(SoundId.GIGGLE, 0.7)
                },
                onTrick = { feedback?.play(SoundId.CHEER) },
                modifier = Modifier.size(previewDp.dp)
            )
            CatchEffectPreview(
                effect = stored.catchEffect,
                trigger = effectPreviewTrigger,
                modifier = Modifier.matchParentSize()
            )
        }
    }
    val options: @Composable () -> Unit = {
        // Name ändern geht hier im Figur-Bereich (v0.13.0):
        // auf Home steht er nur noch auf der Bühne.
        SettingsGroup(
            icon = "✏️", title = "Dein Name",
            alpha = WarmPalette.WUSEL_GROUP_ALPHA
        ) {
            if (child != null) {
                Text(
                    profile.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF3B2F2F)
                )
            } else {
                OutlinedTextField(
                    value = profile.name,
                    onValueChange = { newName ->
                        onChange(
                            stored.copy(
                                profile = profile.copy(
                                    name = newName.take(16)
                                )
                            )
                        )
                    },
                    label = { Text("Dein Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = WarmCard.copy(
                            alpha = WarmPalette.WUSEL_GROUP_ALPHA
                        ),
                        unfocusedContainerColor = WarmCard.copy(
                            alpha = WarmPalette.WUSEL_GROUP_ALPHA
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
SettingsGroup(
    icon = profile.personality.emoji,
    title = "Persönlichkeit",
    subtitle = profile.personality.label + " – " +
        profile.personality.description,
    alpha = WarmPalette.WUSEL_GROUP_ALPHA
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Personality.entries.forEach { personality ->
            FilterChip(
                selected = profile.personality == personality,
                onClick = {
                    // Bewusste Auswahl, kein Zufall: kein
                    // Bestätigungsdialog nötig. Ändert nur
                    // Sprüche/Trick/Verhalten, nie das
                    // Aussehen (Gestalt bleibt unverändert).
                    onChange(
                        stored.copy(
                            profile = profile.copy(
                                personality = personality
                            )
                        )
                    )
                    feedback?.play(SoundId.GIGGLE)
                },
                label = {
                    Text(
                        "${personality.emoji} " +
                            personality.label
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = WarmCard.copy(
                        alpha = WarmPalette.WUSEL_GROUP_ALPHA
                    ),
                    selectedContainerColor = WarmMeadowSoft.copy(
                        alpha = WarmPalette.WUSEL_GROUP_ALPHA
                    )
                )
            )
        }
    }
    InfoText(
        "Nur Sprüche & Trick, nicht das Aussehen",
        "Die Persönlichkeit ändert nur Sprüche, " +
            "Lieblingstrick und Verhalten – dein " +
            "Aussehen unten bleibt genau so, wie du " +
            "es gestaltet hast. Lieblingstrick: " +
            "${profile.personality.trickName} – " +
            "lange streicheln oder hier antippen. " +
            "Drehen geht mit dem Finger auf der Vorschau.",
        "Persönlichkeit"
    )
}
SettingsGroup(
    icon = "🎨", title = "Aussehen",
    alpha = WarmPalette.WUSEL_GROUP_ALPHA
) {
SectionLabel("Körperfarbe")
BODY_COLORS.chunked(5).forEach { rowColors ->
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        rowColors.forEach { argb ->
            val selected = figure.bodyColorArgb == argb
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (selected) 4.dp else 1.dp,
                        color = if (selected) {
                            Color(0xFF2E7D4F)
                        } else {
                            Color(0xFFD8CFC0)
                        },
                        shape = CircleShape
                    )
                    .clickable {
                        updateFigure(figure.copy(bodyColorArgb = argb))
                    },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Text(
                        "✓",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }
        }
    }
}

OptionChips(
    label = "Körperform",
    options = BodyShape.entries,
    selected = figure.bodyShape,
    labelOf = { it.label },
    onSelect = { updateFigure(figure.copy(bodyShape = it)) }
)
OptionChips(
    label = "Ohren & Co.",
    options = Ears.entries,
    selected = figure.ears,
    labelOf = { it.label },
    onSelect = { updateFigure(figure.copy(ears = it)) }
)
OptionChips(
    label = "Augen",
    options = Eyes.entries,
    selected = figure.eyes,
    labelOf = { it.label },
    onSelect = { updateFigure(figure.copy(eyes = it)) }
)
OptionChips(
    label = "Mund",
    options = Mouth.entries,
    selected = figure.mouth,
    labelOf = { it.label },
    onSelect = { updateFigure(figure.copy(mouth = it)) }
)
AccessoryChips(
    selected = figure.accessories,
    onChange = { updateFigure(figure.copy(accessories = it)) }
)
}

SettingsGroup(
    icon = stored.catchEffect.emoji, title = "Mein Fang-Effekt",
    subtitle = "Antippen spielt Animation + Sound sofort ab",
    alpha = WarmPalette.WUSEL_GROUP_ALPHA
) {
CatchEffectPicker(
    effect = stored.catchEffect,
    onSelect = { selected ->
        // Antippen = sofort Animation + Sound (v0.7.2), auch
        // erneutes Antippen desselben Effekts.
        onChange(stored.copy(catchEffect = selected))
        effectPreviewTrigger =
            EffectPreviewLogic.triggerOnSelect(effectPreviewTrigger)
        feedback?.playCatchEffect(selected.emojiIndex)
    }
)
}

SettingsGroup(
    icon = "🕹️", title = "Cheats",
    subtitle = if (profile.cheats.isEmpty()) {
        "Psst … hier knobeln"
    } else {
        profile.cheats.joinToString(" ") {
            it.emoji + " " + it.label
        }
    },
    alpha = WarmPalette.WUSEL_GROUP_ALPHA
) {
    var cheatInput by remember { mutableStateOf("") }
    var cheatFeedback by remember { mutableStateOf<String?>(null) }
    Text(
        "Es gibt geheime Kommandos … Hinweise " +
            "verstecken sich im Album und in " +
            "Sprechblasen. Gleiches Kommando " +
            "nochmal schaltet wieder aus. 🤫",
        fontSize = 14.sp,
        color = Color(0xFF6B5B4A)
    )
    OutlinedTextField(
        value = cheatInput,
        onValueChange = { cheatInput = it.take(24) },
        label = { Text("Geheimes Kommando") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = WarmCard.copy(
                alpha = WarmPalette.WUSEL_GROUP_ALPHA
            ),
            unfocusedContainerColor = WarmCard.copy(
                alpha = WarmPalette.WUSEL_GROUP_ALPHA
            )
        ),
        modifier = Modifier.fillMaxWidth()
            .testTag("cheat_input")
    )
    OutlinedButton(
        onClick = {
            val (newCheats, cheat) =
                CheatLogic.toggle(profile.cheats, cheatInput)
            if (cheat == null) {
                cheatFeedback =
                    "Hmm … das war kein Kommando. Weiter knobeln! 🧩"
                feedback?.play(SoundId.CLICK)
            } else {
                onChange(
                    stored.copy(
                        profile = profile.copy(cheats = newCheats)
                    )
                )
                cheatFeedback = if (cheat in newCheats) {
                    cheat.emoji + " " + cheat.label + " ist an! 🎉"
                } else {
                    cheat.emoji + " " + cheat.label + " ist aus."
                }
                feedback?.play(SoundId.CHEER)
            }
            cheatInput = ""
        },
        modifier = Modifier.fillMaxWidth().height(52.dp)
            .testTag("cheat_submit"),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = WarmCard.copy(
                alpha = WarmPalette.WUSEL_GROUP_ALPHA
            )
        )
    ) {
        Text("Ausprobieren ✨", fontWeight = FontWeight.Bold)
    }
    cheatFeedback?.let { text ->
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2E7D4F)
        )
    }
    if (profile.cheats.isNotEmpty()) {
        Text(
            "Aktiv: " + profile.cheats.joinToString(", ") {
                it.emoji + " " + it.label
            },
            fontSize = 14.sp,
            color = Color(0xFF6B5B4A)
        )
    }
}
Spacer(modifier = Modifier.height(4.dp))
    }

    WithWindowSize { widthDp, heightDp ->
        if (ResponsiveLogic.useTwoColumns(widthDp, heightDp)) {
            // Foldable/Tablet/quer: Vorschau links, Optionen rechts.
            AdaptiveContent(
                twoColumn = true,
                bottomBar = if (inTab) {
                    null
                } else {
                    {
                        ThumbNavBar(
                            onBack = onBack,
                            primaryLabel = "Fertig ✓",
                            onPrimary = onBack
                        )
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = LocalContentSidePadding.current,
                            top = 16.dp, bottom = 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Kopfzeile endet am Inhaltsrand, die
                    // Optionen-Scrollfläche rechts reicht bis
                    // an den Bildschirmrand (v0.7.5).
                    Box(
                        modifier = Modifier.padding(
                            end = LocalContentSidePadding.current
                        )
                    ) { SectionHeader("Dein Wusel 🎨") }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement =
                                Arrangement.spacedBy(14.dp)
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            preview(220)
                            randomButton()
                            Spacer(modifier = Modifier.weight(1.2f))
                        }
                        CenteredScrollColumn(
                            modifier = Modifier
                                .weight(1.4f)
                                .fillMaxHeight(),
                            startPadding = 0.dp,
                            endPadding =
                                LocalContentSidePadding.current
                        ) { options() }
                    }
                }
            }
        } else {
            AdaptiveContent(
                bottomBar = if (inTab) {
                    null
                } else {
                    {
                        ThumbNavBar(
                            onBack = onBack,
                            primaryLabel = "Fertig ✓",
                            onPrimary = onBack
                        )
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal =
                                LocalContentSidePadding.current
                        ),
                        verticalArrangement =
                            Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader("Dein Wusel 🎨")
                        // Handy quer: kleinere Vorschau, mehr
                        // Platz für die Optionen darunter.
                        preview(if (heightDp < 500) 96 else 132)
                        randomButton()
                    }
                    CenteredScrollColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { options() }
                }
            }
        }
    }
}

/** Spiel-Einstellungen: Modus, Dauer, Bots (Startwert für die Lobby). */
@Composable
private fun GameSettingsScreen(
    stored: StoredProfile,
    onChange: (StoredProfile) -> Unit,
    onBack: () -> Unit
) {
    AdaptiveContent(
        bottomBar = {
            ThumbNavBar(
                onBack = onBack,
                primaryLabel = "Fertig ✓",
                onPrimary = onBack
            )
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = LocalContentSidePadding.current
            )
        ) { SectionHeader("Spiel-Einstellungen ⚙️") }
        CenteredScrollColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            spacing = 16.dp
        ) {
            Text(
                "Startwert für deine Lobby. Bots nimmst du dort dazu –\n" +
                    "auch allein gegen Bots kannst du losspielen.",
                fontSize = 15.sp,
                color = Color(0xFF6B5B4A)
            )

            SettingsGroup(
                icon = "🎮", title = "Spielmodus",
                subtitle = stored.gameMode.displayName
            ) {
                ModePicker(
                    selected = stored.gameMode,
                    onSelect = { onChange(stored.copy(gameMode = it)) }
                )
            }

            SettingsGroup(
                icon = "🏟️", title = "Arena",
                subtitle = stored.arenaForm.displayName
            ) {
                ArenaFormPicker(
                    selected = stored.arenaForm,
                    onSelect = {
                        onChange(stored.copy(arenaForm = it))
                    }
                )
            }

            SettingsGroup(
                icon = "🎁", title = "Extras",
                subtitle = if (stored.modifiers.anyEnabled) {
                    stored.modifiers.emojiSummary()
                } else {
                    "Keine aktiv – antippen zum Einschalten"
                }
            ) {
                ModifierPicker(
                    modifiers = stored.modifiers,
                    onChange = { onChange(stored.copy(modifiers = it)) }
                )
            }

            SettingsGroup(
                icon = "⏰", title = "Runde & Bots",
                subtitle = formatRoundDuration(stored.roundSeconds) +
                    " · ${stored.botCount} Bots (${stored.botSkill.label})"
            ) {
                SectionLabel("Rundendauer")
                RoundDurationPicker(
                    roundSeconds = stored.roundSeconds,
                    onRoundSeconds = {
                        onChange(stored.copy(roundSeconds = it))
                    }
                )
                SectionLabel("Wie viele Bots? 🤖")
                BotCountStepper(
                    count = stored.botCount,
                    onCount = { onChange(stored.copy(botCount = it)) }
                )
                SectionLabel("Wie gut sind die Bots? 🤖")
                BotSkillPicker(
                    selected = stored.botSkill,
                    onSelect = { onChange(stored.copy(botSkill = it)) }
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Mit Freunden: Einer erstellt das Spiel, alle " +
                        "anderen treten im gleichen WLAN bei (oder per " +
                        "Handy-Hotspot). Allein? Spiel erstellen, " +
                        "Bot-Wusel wie Mimi, Poldi und Lotti " +
                        "dazunehmen und losspielen.",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 15.sp,
                    color = Color(0xFF6B5B4A)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
    }
}

/** Einstellungen: Joystick-Seite, Sounds, Vibration. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen(
    stored: StoredProfile,
    feedback: FeedbackPlayer?,
    onChange: (StoredProfile) -> Unit,
    onOpenParentMode: () -> Unit = {},
    onCheckUpdate: suspend () -> String? = { null },
    onOpenUpdate: () -> Unit = {},
    showUpdateButton: Boolean = true,
    onBack: () -> Unit,
    /** Als Tab: keine eigene Zurück-Leiste (Tab-Leiste unten). */
    inTab: Boolean = false
) {
    // Große Schrift/Anzeige: kurze Untertitel statt
    // Scrollwand (Screenshot-Prüfung v0.18.1).
    val large = rememberLargeText()
    AdaptiveContent(
        bottomBar = if (inTab) {
            null
        } else {
            {
                ThumbNavBar(
                    onBack = onBack,
                    primaryLabel = "Fertig ✓",
                    onPrimary = onBack
                )
            }
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = LocalContentSidePadding.current
            )
        ) { SectionHeader("Optionen") }
        CenteredScrollColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {

        SettingsGroup(
            icon = "🕹️", title = "Steuerung",
            subtitle = if (large) {
                if (stored.controls.mode ==
                    ControlMode.FLOATING
                ) "Daumen-Joystick" else "Fest"
            } else if (stored.controls.mode ==
                ControlMode.FLOATING
            ) {
                "Joystick folgt dem Daumen · Wisch = Flitz 💨"
            } else {
                "Fester Joystick " +
                    if (stored.joystickSide == JoystickSide.RIGHT) {
                        "rechts, Flitz!-Knopf links"
                    } else {
                        "links, Flitz!-Knopf rechts"
                    }
            }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = stored.controls.mode ==
                        ControlMode.FLOATING,
                    onClick = {
                        onChange(
                            stored.copy(
                                controls = stored.controls.copy(
                                    mode = ControlMode.FLOATING
                                )
                            )
                        )
                    },
                    label = { Text("Folgt dem Daumen") }
                )
                FilterChip(
                    selected = stored.controls.mode ==
                        ControlMode.FIXED,
                    onClick = {
                        onChange(
                            stored.copy(
                                controls = stored.controls.copy(
                                    mode = ControlMode.FIXED
                                )
                            )
                        )
                    },
                    label = { Text("Fester Joystick") }
                )
            }
            Text(
                "Empfindlichkeit",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3B2F2F)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("🐢", fontSize = 18.sp)
                Slider(
                    value = stored.controls.sensitivity,
                    onValueChange = { value ->
                        onChange(
                            stored.copy(
                                controls = stored.controls.copy(
                                    sensitivity = value
                                ).sanitized()
                            )
                        )
                    },
                    valueRange = ControlSettings.MIN_SENSITIVITY..
                        ControlSettings.MAX_SENSITIVITY,
                    modifier = Modifier.weight(1f)
                )
                Text("🐆", fontSize = 18.sp)
            }
            if (stored.controls.mode == ControlMode.FIXED) {
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = stored.joystickSide ==
                            JoystickSide.LEFT,
                        onClick = {
                            onChange(
                                stored.copy(
                                    joystickSide = JoystickSide.LEFT
                                )
                            )
                        },
                        label = { Text("Links") }
                    )
                    FilterChip(
                        selected = stored.joystickSide ==
                            JoystickSide.RIGHT,
                        onClick = {
                            onChange(
                                stored.copy(
                                    joystickSide =
                                        JoystickSide.RIGHT
                                )
                            )
                        },
                        label = { Text("Rechts (Standard)") }
                    )
                }
            }
        }

        SettingsGroup(
            icon = "📷", title = "Kamera",
            subtitle = if (large) when (stored.cameraMode) {
                CameraMode.CLOSE -> "Nah dran 🔍"
                CameraMode.THREE_D -> "3D 🧊"
                CameraMode.TOTAL -> "Totale 🗺️"
            } else when (stored.cameraMode) {
                CameraMode.CLOSE ->
                    "Nah dran 🔍 – Kamera fährt mit deinem Wusel mit"
                CameraMode.THREE_D ->
                    "3D 🧊 – Kamera hinter deinem Wusel"
                CameraMode.TOTAL ->
                    "Totale 🗺️ – ganze Arena sichtbar"
            }
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = stored.cameraMode == CameraMode.TOTAL,
                    onClick = {
                        onChange(
                            stored.copy(cameraMode = CameraMode.TOTAL)
                        )
                    },
                    label = { Text("🗺️ Totale") },
                    modifier = Modifier.testTag("camera_chip_total")
                )
                FilterChip(
                    selected = stored.cameraMode == CameraMode.CLOSE,
                    onClick = {
                        onChange(
                            stored.copy(cameraMode = CameraMode.CLOSE)
                        )
                    },
                    label = { Text("🔍 Nah dran") },
                    modifier = Modifier.testTag("camera_chip_close")
                )
                FilterChip(
                    selected = stored.cameraMode == CameraMode.THREE_D,
                    onClick = {
                        onChange(
                            stored.copy(
                                cameraMode = CameraMode.THREE_D
                            )
                        )
                    },
                    label = { Text("🧊 3D") },
                    modifier = Modifier.testTag("camera_chip_three_d")
                )
            }
            SectionLabel("3D-Steuerung 🧊")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThreeDControlMode.entries.forEach { mode ->
                    FilterChip(
                        selected = stored.threeDControlMode == mode,
                        onClick = {
                            onChange(
                                stored.copy(
                                    threeDControlMode = mode
                                )
                            )
                        },
                        label = {
                            Text("${mode.emoji} ${mode.label}")
                        }
                    )
                }
            }
            Text(
                stored.threeDControlMode.description +
                    " – im Spiel über den Knopf oben " +
                    "neben der Kamera wechselbar.",
                fontSize = 14.sp,
                color = Color(0xFF6B5B4A)
            )
            InfoText(
                "Kamera erklärt",
                "Nah dran zoomt auf deinen Wusel wie bei " +
                    "slither.io – mit Minimap und Rand-Pfeilen. " +
                    "Jeder Spieler stellt es für sich ein, auch " +
                    "mitten im Spiel über den Kamera-Knopf unten.",
                "Kamera"
            )
        }

        SettingsGroup(
            icon = "🔊", title = "Ton & Vibration",
            subtitle = if (large) {
                stored.feedback.soundPack.displayName
            } else {
                "Soundpaket: " +
                    stored.feedback.soundPack.displayName
            }
        ) {
            // Soundpakete (v0.13.0): Antippen wählt + spielt
            // eine Vorschau (Jubel + Kichern im Paket).
            Text(
                "Soundpaket",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3B2F2F)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoundPack.entries.forEach { pack ->
                    FilterChip(
                        selected = stored.feedback.soundPack == pack,
                        onClick = {
                            onChange(
                                stored.copy(
                                    feedback = stored.feedback.copy(
                                        soundPack = pack
                                    )
                                )
                            )
                            feedback?.playPackPreview(pack)
                        },
                        label = { Text(pack.displayName) },
                        modifier = Modifier.testTag(
                            "sound_pack_${pack.name.lowercase()}"
                        )
                    )
                }
            }
            InfoText(
                "Soundpakete erklärt",
                "Echte Kinderstimmen: kurze echte Aufnahmen " +
                    "(hui, wow, hihihi) wie beim echten Fangen " +
                    "im Raum. Hui & Wow: synthetisierte " +
                    "Kinderstimmen. Klassisch: die alten Sounds. " +
                    "Tierisch: Miau, Wuff und Zwitschern.",
                "Soundpaket"
            )
            SettingsToggleRow(
                title = "Sounds",
                subtitle = if (stored.feedback.soundEnabled) {
                    "An"
                } else {
                    "Aus"
                },
                checked = stored.feedback.soundEnabled,
                onCheckedChange = { enabled ->
                    onChange(
                        stored.copy(
                            feedback = stored.feedback.copy(
                                soundEnabled = enabled
                            )
                        )
                    )
                    if (enabled) feedback?.play(SoundId.CLICK)
                }
            )
            SettingsToggleRow(
                title = "Vibration",
                subtitle = if (stored.feedback.vibrationEnabled) {
                    "An"
                } else {
                    "Aus"
                },
                checked = stored.feedback.vibrationEnabled,
                onCheckedChange = { enabled ->
                    onChange(
                        stored.copy(
                            feedback = stored.feedback.copy(
                                vibrationEnabled = enabled
                            )
                        )
                    )
                }
            )
        }

        SettingsGroup(
            icon = "🎵",
            title = "Musik",
            subtitle = if (stored.feedback.musicEnabled) {
                "Leise Menü-Musik an"
            } else {
                "Aus"
            }
        ) {
            SettingsToggleRow(
                title = "Menü-Musik",
                subtitle = "Fröhlich und leise, im Spiel aus",
                checked = stored.feedback.musicEnabled,
                onCheckedChange = { enabled ->
                    onChange(
                        stored.copy(
                            feedback = stored.feedback.copy(
                                musicEnabled = enabled
                            )
                        )
                    )
                }
            )
        }

        SettingsGroup(
            icon = stored.background.theme.emoji,
            title = "Hintergrund",
            subtitle = stored.background.theme.label +
                if (stored.background.animated) {
                    " · leicht animiert"
                } else {
                    " · still"
                }
        ) {
            // Room variants with preview (v0.24.0): nine
            // rooms for different target groups, three
            // per row, applied to the whole app at once.
            BackgroundTheme.entries.chunked(3)
                .forEach { rowThemes ->
                    Row(
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            val selected =
                                stored.background.theme == theme
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment =
                                    Alignment.CenterHorizontally,
                                verticalArrangement =
                                    Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(
                                            RoundedCornerShape(14.dp)
                                        )
                                        .border(
                                            width = if (selected) {
                                                3.dp
                                            } else {
                                                1.dp
                                            },
                                            color = if (selected) {
                                                Color(0xFF2E7D4F)
                                            } else {
                                                Color(0xFFD8CFC0)
                                            },
                                            shape =
                                                RoundedCornerShape(
                                                    14.dp
                                                )
                                        )
                                        .clickable {
                                            feedback?.play(
                                                SoundId.CLICK
                                            )
                                            onChange(
                                                stored.copy(
                                                    background =
                                                        stored
                                                            .background
                                                            .copy(
                                                                theme =
                                                                    theme
                                                            )
                                                )
                                            )
                                        }
                                ) {
                                    BackgroundPreview(
                                        theme = theme,
                                        modifier =
                                            Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = "${theme.emoji} " +
                                        theme.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) {
                                        FontWeight.ExtraBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = Color(0xFF3B2F2F),
                                    maxLines = 2
                                )
                            }
                        }
                        // Keep the last row aligned.
                        repeat(3 - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            SettingsToggleRow(
                title = "Event-Räume automatisch",
                subtitle = if (
                    stored.background.autoEventRooms
                ) {
                    "Ostern & Weihnachten schalten sich " +
                        "in der Saison selbst ein"
                } else {
                    "Aus – nur deine eigene Wahl zählt"
                },
                checked = stored.background.autoEventRooms,
                onCheckedChange = { enabled ->
                    onChange(
                        stored.copy(
                            background = stored.background.copy(
                                autoEventRooms = enabled
                            )
                        )
                    )
                }
            )
            SettingsToggleRow(
                title = "Hintergrund-Animation",
                subtitle = if (stored.background.animated) {
                    "Wetter, Vögel & Licht bewegen sich langsam"
                } else {
                    "Still – spart Akku"
                },
                checked = stored.background.animated,
                onCheckedChange = { enabled ->
                    onChange(
                        stored.copy(
                            background = stored.background.copy(
                                animated = enabled
                            )
                        )
                    )
                }
            )
        }

        SettingsGroup(
            icon = "🐾", title = "Online-Wusel",
            subtitle = if (large) {
                if (stored.onlineWuselEnabled) "An" else "Aus"
            } else if (stored.onlineWuselEnabled) {
                "Andere Wusel im WLAN auf Home sehen"
            } else {
                "Aus – niemand sieht deinen Wusel"
            }
        ) {
            SettingsToggleRow(
                title = "Wusel im WLAN zeigen",
                subtitle = if (stored.onlineWuselEnabled) {
                    "An"
                } else {
                    "Aus"
                },
                checked = stored.onlineWuselEnabled,
                onCheckedChange = { enabled ->
                    onChange(
                        stored.copy(
                            onlineWuselEnabled = enabled
                        )
                    )
                    if (enabled) feedback?.play(SoundId.CLICK)
                },
                switchTag = "online_wusel_switch"
            )
            InfoText(
                "Nur dein WLAN, keine Daten nach außen",
                "„Online“ heißt hier nur: App geöffnet im " +
                    "gleichen WLAN. Andere Wusel laufen dann " +
                    "klein auf deiner Home-Bühne herum – und " +
                    "deiner bei ihnen. Gesendet werden nur " +
                    "Name, Aussehen und ob du gerade in einer " +
                    "Lobby wartest oder spielst, und nur " +
                    "solange die App offen ist. Kein Server, " +
                    "kein Konto, keine Daten nach außen – " +
                    "nur dein WLAN. In Gäste-WLANs kann das " +
                    "blockiert sein, dann bleibt die Bühne leer.",
                "Online-Wusel"
            )
        }

        // Barrierefreiheit (QA-Quick-Wins v0.20.0):
        // Live-Rang ausblendbar, weniger Bewegung.
        SettingsGroup(
            icon = "♿", title = "Barrierefreiheit",
            subtitle = if (large) {
                "Rang & Bewegung"
            } else {
                "Live-Rang und ruhigere Anzeige"
            }
        ) {
            SettingsToggleRow(
                title = "Live-Rang zeigen",
                subtitle = if (stored.showLiveRank) {
                    "Platz während der Runde sichtbar"
                } else {
                    "Aus – Platz erst auf dem Podium"
                },
                checked = stored.showLiveRank,
                onCheckedChange = { enabled ->
                    onChange(stored.copy(showLiveRank = enabled))
                },
                switchTag = "live_rank_switch"
            )
            SettingsToggleRow(
                title = "Weniger Bewegung",
                subtitle = if (stored.reducedMotion) {
                    "An – Partikel & Konfetti ruhen"
                } else {
                    "Aus – alles wuselt wie gewohnt"
                },
                checked = stored.reducedMotion,
                onCheckedChange = { enabled ->
                    onChange(stored.copy(reducedMotion = enabled))
                },
                switchTag = "reduced_motion_switch"
            )
            InfoText(
                "TalkBack sagt Rolle, Fang und Zeit an",
                "Mit TalkBack liest die App im Spiel vor, " +
                    "wenn du Fänger wirst, die Bombe hast, " +
                    "gefangen oder befreit wirst, und meldet " +
                    "30 und 10 Sekunden Restzeit sowie das " +
                    "Rundenende mit deinem Platz.",
                "Barrierefreiheit"
            )
        }

        HelpPrivacySection()

        ReleaseLogSection()

        SettingsNavRow(
            icon = "👨‍👩‍👧",
            title = "Familienbereich",
            value = if (large) "Kinder & Basiszeit" else
                "Kinderprofile, unsere Absprache, Basiszeit",
            onClick = onOpenParentMode,
            tag = "settings_family"
        )

        if (showUpdateButton) {
            SettingsGroup(
                icon = "🔄", title = "Update",
                subtitle = "Installiert: v${AppVersion.NAME}"
            ) {
                var checking by remember {
                    mutableStateOf(false)
                }
                var result by remember {
                    mutableStateOf<
                        com.github.shaeusler15.wuselfang.core
                            .UpdateLogic.ManualResult?
                    >(null)
                }
                var latest by remember {
                    mutableStateOf<String?>(null)
                }
                val scope =
                    androidx.compose.runtime
                        .rememberCoroutineScope()
                if (result ==
                    com.github.shaeusler15.wuselfang.core
                        .UpdateLogic.ManualResult
                        .UPDATE_AVAILABLE
                ) {
                    WarmButton(
                        text = com.github.shaeusler15.wuselfang
                            .core.CompactLabels.install(
                                rememberLargeText(), latest),
                        onClick = {
                            feedback?.play(SoundId.CLICK)
                            onOpenUpdate()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    WarmButton(
                        text = if (checking) {
                            com.github.shaeusler15.wuselfang.core
                                .CompactLabels.checking(
                                    rememberLargeText())
                        } else {
                            com.github.shaeusler15.wuselfang.core
                                .CompactLabels.update(
                                    rememberLargeText())
                        },
                        onClick = {
                            if (!checking) {
                                feedback?.play(SoundId.CLICK)
                                checking = true
                                result = null
                                scope.launch {
                                    latest = onCheckUpdate()
                                    result = com.github
                                        .shaeusler15.wuselfang
                                        .core.UpdateLogic
                                        .manualResult(
                                            latest,
                                            AppVersion.NAME
                                        )
                                    checking = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                result?.let { state ->
                    Text(
                        text = com.github.shaeusler15
                            .wuselfang.core.UpdateLogic
                            .manualMessage(state, latest),
                        fontSize = 15.sp,
                        color = Color(0xFF3B2F2F)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            "Wuselfang v${AppVersion.NAME} 🐾",
            fontSize = 14.sp,
            color = Color(0xFF6B5B4A)
        )
        }
    }
    }
}

/**
 * Bot-Anzahl fürs Training (1-8, Standard 5) als Stepper wie in der
 * Host-Lobby. 1 Bot = Duell, ab 7 Spielern gibt es zwei Fänger.
 */
@Composable
private fun BotCountStepper(count: Int, onCount: (Int) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { onCount(Balance.clampTrainingBots(count - 1)) },
            enabled = count > Balance.MIN_TRAINING_BOTS,
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) { Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Text(
            count.toString(),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF3B2F2F)
        )
        OutlinedButton(
            onClick = { onCount(Balance.clampTrainingBots(count + 1)) },
            enabled = count < Balance.MAX_TRAINING_BOTS,
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) { Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Text(
            when (count) {
                1 -> "Duell – nur du und ein Bot!"
                Balance.MAX_TRAINING_BOTS -> "Ganz schön wuselig!"
                else -> "im Bot-Training"
            },
            fontSize = 15.sp,
            color = Color(0xFF6B5B4A)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF2E7D4F)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun <T> OptionChips(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(labelOf(option)) }
                )
            }
        }
    }
}


/**
 * Accessoires als Mehrfachauswahl: Chips togglen, mehrere gleichzeitig
 * sind erlaubt. „Keins“ leert die Auswahl und ist aktiv, wenn leer.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AccessoryChips(
    selected: Set<Accessory>,
    onChange: (Set<Accessory>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel("Accessoires (mehrere möglich) 🎀")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Accessory.entries.forEach { accessory ->
                    val isSelected = if (accessory == Accessory.NONE) {
                        selected.isEmpty()
                    } else {
                        accessory in selected
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onChange(
                                when {
                                    accessory == Accessory.NONE -> emptySet()
                                    accessory in selected -> selected - accessory
                                    else -> selected + accessory
                                }
                            )
                        },
                        label = {
                            Text(
                                if (isSelected && accessory != Accessory.NONE) {
                                    "✓ " + accessory.label
                                } else {
                                    accessory.label
                                }
                            )
                        }
                    )
            }
        }
    }
}

/**
 * Fang-Effekt einstellen: 12 Emojis, jedes mit eigener
 * Signatur-Animation (💣 Explosion, 😍 Herz-Umarmung, 🎉 Konfetti
 * …). Antippen wählt aus und spielt sofort Animation + Sound
 * über der Figur (v0.7.2) – kein extra Vorschau-Knopf mehr.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CatchEffectPicker(
    effect: CatchEffect,
    onSelect: (CatchEffect) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CATCH_EFFECT_EMOJIS.forEach { emoji ->
                    val index = CATCH_EFFECT_EMOJIS.indexOf(emoji)
                    FilterChip(
                        selected = effect.emojiIndex == index,
                        onClick = {
                            onSelect(effect.copy(emojiIndex = index))
                        },
                        label = { Text(emoji, fontSize = 20.sp) }
                    )
            }
        }
        Text(
            text = "${effect.emoji} ${effect.name}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2E7D4F)
        )
    }
}

/** Konfetti-Regen (Easter Egg, v0.11.1). */
@Composable
fun ConfettiRain() {
    // Ohne System-Animationen steht das Konfetti still
    // statt endlos zu fallen (v0.18.1, idle für Tests).
    val fall = if (rememberAnimationsEnabled()) {
        val transition = rememberInfiniteTransition(
            label = "confetti"
        )
        val fallValue by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600),
                repeatMode = RepeatMode.Restart
            ),
            label = "fall"
        )
        fallValue
    } else {
        0.35f
    }
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val colors = listOf(
            Color(0xFFFF8FA3), Color(0xFFFFB84D),
            Color(0xFF43A85C), Color(0xFF6EC6E8),
            Color(0xFFFFD93D)
        )
        for (i in 0 until 70) {
            val seedX = ((i * 73) % 100) / 100f
            val seedY = ((i * 37) % 100) / 100f
            val y = ((seedY + fall) % 1f) * size.height
            val x = seedX * size.width +
                kotlin.math.sin((fall * 6 + i).toDouble()).toFloat() * 14f
            drawCircle(
                color = colors[i % colors.size],
                radius = 5f + (i % 4),
                center = androidx.compose.ui.geometry.Offset(x, y)
            )
        }
    }
}

/** Zufall-Schutz-Dialog (v0.12.2), kinderfreundlich. */
@Composable
private fun RandomConfirmDialog(
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(
                com.github.shaeusler15.wuselfang.core.RandomGuard.TITLE,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Text(
                com.github.shaeusler15.wuselfang.core.RandomGuard.MESSAGE,
                fontSize = 16.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("random_confirm_button")
            ) {
                Text(
                    com.github.shaeusler15.wuselfang.core.RandomGuard.CONFIRM,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("random_cancel_button")
            ) {
                Text(
                    com.github.shaeusler15.wuselfang.core.RandomGuard.CANCEL,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
