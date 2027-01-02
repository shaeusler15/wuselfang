package com.github.shaeusler15.wuselfang

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.github.shaeusler15.wuselfang.core.BackgroundSettings
import com.github.shaeusler15.wuselfang.core.BackgroundTheme
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Personality
import com.github.shaeusler15.wuselfang.core.ThreeDControlMode
import com.github.shaeusler15.wuselfang.core.MainTab
import com.github.shaeusler15.wuselfang.core.RoomKind
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.PresencePeer
import com.github.shaeusler15.wuselfang.core.PresenceStatus
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.SessionSummary
import com.github.shaeusler15.wuselfang.core.SnackKind
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.data.StoredProfile
import com.github.shaeusler15.wuselfang.ui.ArenaCanvas
import com.github.shaeusler15.wuselfang.ui.WuselStage
import com.github.shaeusler15.wuselfang.ui.GameLayout
import com.github.shaeusler15.wuselfang.data.JoystickSide
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.github.shaeusler15.wuselfang.ui.AppBackground
import com.github.shaeusler15.wuselfang.ui.ProfileScreen
import com.github.shaeusler15.wuselfang.ui.SettingsScreen
import com.github.shaeusler15.wuselfang.ui.InfoText
import com.github.shaeusler15.wuselfang.ui.SettingsGroup
import com.github.shaeusler15.wuselfang.core.CompactLabels
import com.github.shaeusler15.wuselfang.ui.RenderPlayer
import com.github.shaeusler15.wuselfang.ui.RenderSnack
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileOutputStream

/**
 * Screenshot-Tests (v0.10.0): Home + Arena (Totale/Nah dran/
 * Schräg) in vier Größen – Außendisplay, Handy, quer,
 * aufgeklappt. Bilder landen als CI-Artefakt zum Anschauen,
 * sie sind kein Pixel-Vergleich (kein fragiles Golden-File).
 */
class ScreenshotTest {

    companion object {
        @BeforeClass @JvmStatic
        fun disableAnimations() =
            EmulatorTestSupport.disableAnimations()
    }

    @get:Rule
    val composeRule = createComposeRule()

    private val sizes = listOf(
        "aussendisplay" to (360 to 420),
        "handy" to (400 to 800),
        "quer" to (800 to 400),
        "aufgeklappt" to (800 to 720)
    )

    private fun save(name: String) {
        val full = composeRule.onRoot().captureToImage()
            .asAndroidBitmap()
        // Halb skalieren: PNG-Kompression großer Bilder war
        // der teuerste Teil der Screenshot-Tests im Emulator.
        val bitmap = if (full.width > 600) {
            Bitmap.createScaledBitmap(
                full, full.width / 2, full.height / 2, true
            )
        } else full
        val instrumentation = InstrumentationRegistry
            .getInstrumentation()
        val context = instrumentation.targetContext
        // AGP zieht additionalTestOutputDir vor dem
        // Deinstallieren herunter (sonst weg).
        val dir = File(
            context.getExternalFilesDir(null), "screenshots"
        )
        dir.mkdirs()
        val file = File(dir, "$name.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        check(file.length() > 0) {
            "Screenshot $name nicht gespeichert"
        }
    }

    @Test(timeout = 90000)
    fun homeInVierGroessen() {
        composeRule.mainClock.autoAdvance = false
        var current by mutableStateOf(sizes.first())
        composeRule.setContent {
            val size = current.second
            Box(Modifier.size(size.first.dp, size.second.dp)) {
                ProfileScreen(
                    stored = StoredProfile(),
                    onChange = {},
                    onCreateGame = {},
                    onJoinGame = {}
                )
            }
        }
        for (entry in sizes) {
            current = entry
            composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
            save("home-${entry.first}")
        }
    }

    @Test(timeout = 90000)
    fun homeKartenInVierGroessen() {
        // Update- + Sitzungs-Abschluss-Karte (v0.12.0).
        composeRule.mainClock.autoAdvance = false
        var current by mutableStateOf(sizes.first())
        composeRule.setContent {
            val size = current.second
            Box(Modifier.size(size.first.dp, size.second.dp)) {
                ProfileScreen(
                    stored = StoredProfile(),
                    onChange = {},
                    onCreateGame = {},
                    onJoinGame = {},
                    updateVersion = "0.13.0",
                    sessionSummary = SessionSummary(
                        winnerName = "Mia",
                        durationMinutes = 32,
                        rounds = 7,
                        totalPoints = 1240
                    )
                )
            }
        }
        for (entry in sizes) {
            current = entry
            composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
            save("home-karten-${entry.first}")
        }
    }

    @Test(timeout = 90000)
    fun optionenGrosseUndKleineSchrift() {
        // Echte Optionen-Seite (v0.18.1 Screenshot-
        // Prüfung): klein vs. große Schrift/Anzeige,
        // kurze Untertitel + Info-Icons statt Scrollwand.
        composeRule.mainClock.autoAdvance = false
        var current by mutableStateOf(Triple("klein", 400 to 800, 1.0f))
        composeRule.setContent {
            val (_, size, fontScale) = current
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale)
            ) {
                Box(Modifier.size(size.first.dp, size.second.dp)) {
                    SettingsScreen(
                        stored = StoredProfile(),
                        feedback = null,
                        onChange = {},
                        onBack = {},
                        inTab = true
                    )
                }
            }
        }
        for (entry in listOf(
            Triple("klein", 400 to 800, 1.0f),
            Triple("gross", 320 to 560, 1.35f)
        )) {
            current = entry
            composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
            save("optionen-schrift-${entry.first}")
        }
    }

    @Test(timeout = 90000)
    fun homeOpaAufloesungGrosseSchrift() {
        // Papas Handy (v0.12.1): schmales Display + große
        // System-Schrift. Figur darf nicht abgeschnitten
        // sein, Tab-Labels einzeilig, alles erreichbar.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = 1.35f
                )
            ) {
                Box(Modifier.size(320.dp, 560.dp)) {
                    ProfileScreen(
                        stored = StoredProfile(),
                        onChange = {},
                            onCreateGame = {},
                        onJoinGame = {}
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
        save("home-opa-grosse-schrift")
    }

    @Test(timeout = 90000)
    fun homeMitOnlineWuseln() {
        // Online-Wusel (v0.16.0): Fake-Wusel aus dem WLAN
        // als kleine NPCs auf der Bühne, eigener Wusel bleibt
        // Hauptfigur, Rest als „+n“. Vier Größen + OPA.
        composeRule.mainClock.autoAdvance = false
        val now = System.currentTimeMillis()
        fun fakePeer(
            id: String,
            name: String,
            color: Long,
            personality: Personality,
            status: PresenceStatus,
            ears: Ears = Ears.POINTY
        ) = PresencePeer(
            sessionId = id,
            name = name,
            // Aussehen aus der Gestalt (Ohren je Wusel
            // konfiguriert), Persönlichkeit nur Verhalten.
            figure = FigureConfig(
                bodyColorArgb = color, ears = ears
            ),
            version = "0.16.0",
            status = status,
            personality = personality,
            address = "192.168.1.42",
            // Schon eingeblendet, noch lange nicht Timeout.
            firstSeenMs = now - 5_000,
            lastSeenMs = now
        )
        val peers = listOf(
            fakePeer(
                "anna-id-1111", "Anna", 0xFFFF8FA3,
                Personality.SCHUECHTERN, PresenceStatus.HOME, Ears.ROUND
            ),
            fakePeer(
                "bert-id-2222", "Bert", 0xFF6EC6E8,
                Personality.FRECH, PresenceStatus.LOBBY, Ears.POINTY
            ),
            fakePeer(
                "clara-id-333", "Clara", 0xFF7ED6A5,
                Personality.NEUGIERIG, PresenceStatus.PLAYING, Ears.ANTENNA
            ),
            fakePeer(
                "dora-id-4444", "Dora", 0xFFFFF176,
                Personality.VERTRAEUMT, PresenceStatus.HOME, Ears.NONE
            ),
            fakePeer(
                "emil-id-5555", "Emil", 0xFFB39DDB,
                Personality.RUHIG, PresenceStatus.HOME, Ears.ROUND
            ),
            fakePeer(
                "fritz-id-666", "Fritz", 0xFFFF7043,
                Personality.MUTIG, PresenceStatus.LOBBY, Ears.HORNS
            ),
            fakePeer(
                "greta-id-777", "Greta", 0xFF4DB6AC,
                Personality.ALBERN, PresenceStatus.HOME, Ears.ANTENNA
            )
        )
        var current by mutableStateOf(
            Triple("handy", 400 to 800, 1.0f)
        )
        composeRule.setContent {
            val (_, size, fontScale) = current
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = fontScale
                )
            ) {
                Box(Modifier.size(size.first.dp, size.second.dp)) {
                    ProfileScreen(
                        stored = StoredProfile(),
                        onChange = {},
                        onCreateGame = {},
                        onJoinGame = {},
                        onlinePeers = peers
                    )
                }
            }
        }
        for (entry in sizes) {
                current = Triple(entry.first, entry.second, 1.0f)
            // NPCs ein paar Schritte laufen lassen.
            composeRule.mainClock.advanceTimeBy(1_500, ignoreFrameDuration = true)
            save("home-online-wusel-${entry.first}")
        }
            current = Triple("opa", 320 to 560, 1.35f)
        composeRule.mainClock.advanceTimeBy(1_500, ignoreFrameDuration = true)
        save("home-online-wusel-opa")
    }

    @Test(timeout = 90000)
    fun spielSteuerungKleinUndNormal() {
        // v0.12.4: unten nur Steuerung, Kamera/Abbrechen
        // als Icons oben. Klein+große Schrift (Papas
        // Handy), Handy normal, quer.
        composeRule.mainClock.autoAdvance = false
        var current by mutableStateOf(
            Triple("opa", 320 to 560, 1.35f)
        )
        composeRule.setContent {
            val (name, size, fontScale) = current
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = fontScale
                )
            ) {
                Box(Modifier.size(size.first.dp, size.second.dp)) {
                    GameLayout(
                        joystickSide = JoystickSide.RIGHT,
                        joystickValue = remember {
                            mutableStateOf(Vec2.ZERO)
                        },
                        dashReady = true,
                        dashRemainingSeconds = 0.0,
                        onDash = {},
                        hud = { Text("⏱ 1:23 · Platz 2") },
                        pills = { Text("Klassisch 🏃") },
                        hintText = "Du bist der Fänger!",
                        hintAlert = true,
                        exitLabel = "Abbrechen",
                        onExit = {},
                        cameraMode = CameraMode.TOTAL,
                        onToggleCamera = {}
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color(0xFFB8E4C0))
                        )
                    }
                }
            }
        }
        for (entry in listOf(
            Triple("opa", 320 to 560, 1.35f),
            Triple("handy", 400 to 800, 1.0f),
            Triple("quer", 800 to 400, 1.0f)
        )) {
            current = entry
            composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
            save("spiel-steuerung-${entry.first}")
        }
    }


    @Test(timeout = 90000)
    fun raeumeAlleTabsTransparenzUndOpa() {
        // Räume-Hintergrund (Panorama v0.17.0): EIN
        // Kinderzimmer, Tabs fahren per Parallax durch
        // die Bereiche Bett/Schrank/Regal/Konsole,
        // transparente Karten/Tab-Leiste darüber (v0.18.0:
        // 55 % Standard, Album gesammelt 96 %, offen 55 %;
        // raum-figure/raum-album zeigen das). Alle
        // 4 Tabs + Übergänge in Handy-Größe, Home in
        // 4 Größen + OPA, Optionen quer/Foldable/OPA.
        composeRule.mainClock.autoAdvance = false
        var currentTab by mutableStateOf(MainTab.HOME)
        var current by mutableStateOf(
            Triple("handy", 400 to 800, 1.0f)
        )
        composeRule.setContent {
            val (_, size, fontScale) = current
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = fontScale
                )
            ) {
                Box(Modifier.size(size.first.dp, size.second.dp)) {
                    AppBackground(
                        settings = BackgroundSettings(
                            theme = BackgroundTheme.CHILDREN,
                            animated = false
                        ),
                        reduced = false,
                        modifier = Modifier.fillMaxSize(),
                        room = RoomKind.forTab(currentTab)
                    )
                    ProfileScreen(
                        stored = StoredProfile(
                            background = BackgroundSettings(
                                theme = BackgroundTheme.CHILDREN,
                                animated = false
                            )
                        ),
                        onChange = {},
                        onCreateGame = {},
                        onJoinGame = {},
                        onCurrentTab = { currentTab = it }
                    )
                }
            }
        }
        // Home in vier Größen + OPA.
        for (entry in sizes) {
                current = Triple(entry.first, entry.second, 1.0f)
            composeRule.mainClock.advanceTimeBy(700, ignoreFrameDuration = true)
            save("raum-home-${entry.first}")
        }
            current = Triple("opa", 320 to 560, 1.35f)
        composeRule.mainClock.advanceTimeBy(700, ignoreFrameDuration = true)
        save("raum-home-opa")
        // Alle Tabs betreten (Handy-Größe).
            current = Triple("handy", 400 to 800, 1.0f)
        composeRule.mainClock.advanceTimeBy(700, ignoreFrameDuration = true)
        for (tab in listOf(
            MainTab.FIGURE, MainTab.ALBUM, MainTab.SETTINGS
        )) {
            composeRule.onNodeWithTag(
                "tab_${tab.name.lowercase()}"
            ).performSemanticsAction(SemanticsActions.OnClick)
            // Zwischenstand mitten im Übergang (v0.17.0):
            // Inhalt schon weiter als der Hintergrund
            // (Parallax 75 %), Karten transparent darüber.
            composeRule.mainClock.advanceTimeBy(180)
            save("raum-uebergang-${tab.name.lowercase()}-handy")
            // Pager-Animation abwarten.
            composeRule.mainClock.advanceTimeBy(1500, ignoreFrameDuration = true)
            save("raum-${tab.name.lowercase()}-handy")
        }
        // Optionen-Bereich (Spielkonsole) in Querformat,
        // Foldable offen und OPA-Auflösung.
        for (entry in listOf(
            Triple("quer", 800 to 400, 1.0f),
            Triple("aufgeklappt", 800 to 720, 1.0f),
            Triple("opa", 320 to 560, 1.35f)
        )) {
            current = entry
            composeRule.mainClock.advanceTimeBy(700, ignoreFrameDuration = true)
            save("raum-optionen-${entry.first}")
        }
    }

    @Test(timeout = 90000)
    fun arenaKamerasInVierGroessen() {
        // 3D-Renderer animiert endlos (Frame-Loop): Uhr anhalten,
        // sonst wird Compose nie idle.
        composeRule.mainClock.autoAdvance = false
        val players = listOf(
            RenderPlayer(
                0, "Simon", FigureConfig(), Vec2(0.0, 10.0),
                Vec2.ZERO, Role.RUNNER, immune = false,
                carriedTreat = SnackKind.CAKE
            ),
            RenderPlayer(
                1, "Bot", FigureConfig(), Vec2(-25.0, -20.0),
                Vec2.ZERO, Role.CATCHER, immune = false
            ),
            RenderPlayer(
                2, "Wusel", FigureConfig(), Vec2(30.0, -35.0),
                Vec2.ZERO, Role.RUNNER, immune = false
            )
        )
        val snacks = listOf(
            RenderSnack(1, Vec2(8.0, 0.0), SnackKind.BERRY, 20.0),
            RenderSnack(2, Vec2(-12.0, 18.0), SnackKind.COOKIE, 20.0),
            RenderSnack(
                3, Vec2(18.0, -12.0), SnackKind.GOLD_BERRY, 12.0,
                dropped = true
            )
        )
        var current by mutableStateOf(
            CameraMode.TOTAL to sizes.first()
        )
        composeRule.setContent {
            val (camera, entry) = current
            val size = entry.second
            Box(
                Modifier.size(size.first.dp, size.second.dp)
            ) {
                ArenaCanvas(
                            players = players,
                            fieldRadius = 67.0,
                            baseFieldRadius = 67.0,
                            time = 10.0,
                            ownId = 0,
                            inputVector = Vec2.ZERO,
                            onTouchInput = {},
                            modifiers = ModifierSettings(snacks = true),
                            snacks = snacks,
                    cameraMode = camera,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        for (camera in CameraMode.entries) {
            for (entry in sizes) {
                    current = camera to entry
                composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
                save(
                    "arena-${camera.name.lowercase()}-" +
                        entry.first
                )
            }
        }
    }

    @Test(timeout = 90000)
    fun persoenlichkeitenUnd3dSteuerung() {
        composeRule.mainClock.autoAdvance = false
        var current by mutableStateOf<Personality?>(
            Personality.FROEHLICH
        )
        composeRule.setContent {
            Box(Modifier.size(400.dp, 500.dp)) {
                val personality = current
                if (personality != null) {
                    // Gleiche Gestalt für alle: Die
                    // Persönlichkeit darf das Aussehen
                    // nicht ändern (Screenshots müssen
                    // dieselbe Wusel zeigen).
                    WuselStage(
                        figure = FigureConfig(ears = Ears.ROUND),
                        personality = personality,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ArenaCanvas(
                        players = listOf(
                            RenderPlayer(
                                0, "Simon",
                                FigureConfig(ears = Ears.HORNS),
                                Vec2(0.0, 10.0), Vec2.ZERO,
                                Role.RUNNER, immune = false
                            )
                        ),
                        fieldRadius = 67.0,
                        baseFieldRadius = 67.0,
                        time = 10.0,
                        ownId = 0,
                        inputVector = Vec2.ZERO,
                        onTouchInput = {},
                        cameraMode = CameraMode.THREE_D,
                        threeDControlMode =
                            ThreeDControlMode.TWO_THUMBS,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        for (personality in Personality.entries) {
            current = personality
            composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
            save(
                "persoenlichkeit-" +
                    personality.name.lowercase()
            )
        }
        current = null
        composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
        save("arena-3d-zwei-daumen")
    }

    @Test(timeout = 90000)
    fun raumVariantenAlleZielgruppen() {
        // Room variants (v0.24.0): every target-group
        // room with its window, one screenshot each.
        composeRule.mainClock.autoAdvance = false
        var theme by mutableStateOf(BackgroundTheme.CHILDREN)
        composeRule.setContent {
            Box(Modifier.size(400.dp, 700.dp)) {
                AppBackground(
                    settings = BackgroundSettings(
                        theme = theme, animated = false,
                        autoEventRooms = false
                    ),
                    reduced = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        for (variant in BackgroundTheme.entries) {
            theme = variant
            composeRule.mainClock.advanceTimeBy(
                300, ignoreFrameDuration = true
            )
            save("raum-variante-${variant.name.lowercase()}")
        }
    }

    @Test(timeout = 90000)
    fun kinderzimmerParallaxZwischenstaende() {
        // Ein setContent pro Test (Compose-Regel):
        // früher hingen diese Gruppen an
        // persoenlichkeitenUnd3dSteuerung und warfen
        // "Cannot call setContent twice per test".
        composeRule.mainClock.autoAdvance = false
        // Kinderzimmer alle Bereiche + Parallax-
        // Zwischenstände (v0.16.1, Parallax v0.17.0:
        // roomPos ist die Inhalts-Position, Hintergrund
        // fährt nur 75 % davon).
        var roomPos by mutableStateOf(0f)
        composeRule.setContent {
            Box(Modifier.size(400.dp, 700.dp)) {
                AppBackground(
                    settings = BackgroundSettings(
                        theme = BackgroundTheme.CHILDREN,
                        animated = false
                    ),
                    reduced = false,
                    modifier = Modifier.fillMaxSize(),
                    roomPosition = roomPos
                )
            }
        }
        for ((pos, name) in listOf(
            0f to "kinderzimmer-home",
            0.25f to "kinderzimmer-parallax-viertel",
            0.5f to "kinderzimmer-zwischenstand",
            0.75f to "kinderzimmer-parallax-dreiviertel",
            1f to "kinderzimmer-wusel",
            1.5f to "kinderzimmer-parallax-mitte",
            2f to "kinderzimmer-album",
            2.5f to "kinderzimmer-parallax-spaet",
            3f to "kinderzimmer-optionen"
        )) {
            roomPos = pos
            composeRule.mainClock.advanceTimeBy(300, ignoreFrameDuration = true)
            save(name)
        }
    }

    @Test(timeout = 90000)
    fun wintermorgenParallaxZwischenstaende() {
        // Winter morning picture (v0.25.0): tabs pan
        // across bed/lamp, curtain, window with the
        // Wusel on the sill and the bird, 75% parallax.
        composeRule.mainClock.autoAdvance = false
        var roomPos by mutableStateOf(0f)
        composeRule.setContent {
            Box(Modifier.size(400.dp, 700.dp)) {
                AppBackground(
                    settings = BackgroundSettings(
                        theme =
                            BackgroundTheme.WINTER_MORNING,
                        animated = false,
                        autoEventRooms = false
                    ),
                    reduced = false,
                    modifier = Modifier.fillMaxSize(),
                    roomPosition = roomPos
                )
            }
        }
        for ((pos, name) in listOf(
            0f to "wintermorgen-home",
            1f to "wintermorgen-wusel",
            2f to "wintermorgen-album",
            3f to "wintermorgen-optionen"
        )) {
            roomPos = pos
            composeRule.mainClock.advanceTimeBy(
                300, ignoreFrameDuration = true
            )
            save(name)
        }
    }

    @Test(timeout = 90000)
    fun eventRaeumeParallaxUndBereiche() {
        // Event rooms (v0.25.1): Easter/Christmas
        // pictures pan 75% across tabs and show the
        // tab areas (stage, mirror, shelf, workshop).
        composeRule.mainClock.autoAdvance = false
        var theme by mutableStateOf(BackgroundTheme.EASTER)
        var roomPos by mutableStateOf(0f)
        composeRule.setContent {
            Box(Modifier.size(400.dp, 700.dp)) {
                AppBackground(
                    settings = BackgroundSettings(
                        theme = theme,
                        animated = false,
                        autoEventRooms = false
                    ),
                    reduced = false,
                    modifier = Modifier.fillMaxSize(),
                    roomPosition = roomPos
                )
            }
        }
        for ((t, pos, name) in listOf(
            Triple(BackgroundTheme.EASTER, 0f, "ostern-home"),
            Triple(BackgroundTheme.EASTER, 1f, "ostern-wusel"),
            Triple(BackgroundTheme.EASTER, 2f, "ostern-album"),
            Triple(
                BackgroundTheme.EASTER, 3f, "ostern-optionen"
            ),
            Triple(
                BackgroundTheme.CHRISTMAS, 0f,
                "weihnachten-home"
            ),
            Triple(
                BackgroundTheme.CHRISTMAS, 3f,
                "weihnachten-optionen"
            )
        )) {
            theme = t; roomPos = pos
            composeRule.mainClock.advanceTimeBy(
                300, ignoreFrameDuration = true
            )
            save(name)
        }
    }

    @Test(timeout = 90000)
    fun lobbyExtrasLayoutStabil() {
        composeRule.mainClock.autoAdvance = false
        // Lobby-Extras togglen: Layout darf nicht springen.
        var extras by mutableStateOf(ModifierSettings.NONE)
        composeRule.setContent {
            Box(Modifier.size(400.dp, 700.dp)) {
                com.github.shaeusler15.wuselfang.ui
                    .ModifierPicker(
                        modifiers = extras,
                        onChange = { extras = it }
                    )
            }
        }
        composeRule.mainClock.advanceTimeBy(300, ignoreFrameDuration = true)
        save("lobby-extras-aus")
            extras = ModifierSettings(
                snacks = true, obstacles = true
            )
        composeRule.mainClock.advanceTimeBy(300, ignoreFrameDuration = true)
        save("lobby-extras-an")
    }

    @Test(timeout = 90000)
    fun podiumHostDreiAktionen() {
        composeRule.mainClock.autoAdvance = false
        // Podium Host: drei Aktionen ohne Scrollen.
        composeRule.setContent {
            Box(Modifier.size(360.dp, 640.dp)) {
                com.github.shaeusler15.wuselfang.ui.ResultScreen(
                    entries = listOf(
                        com.github.shaeusler15.wuselfang.ui
                            .ResultEntry(
                                "Simon", FigureConfig(), 120.0, true
                            ),
                        com.github.shaeusler15.wuselfang.ui
                            .ResultEntry(
                                "Anna", FigureConfig(), 90.0, false
                            )
                    ),
                    onAgain = {},
                    onHome = {},
                    homeLabel = "Lobby verlassen",
                    onSecondary = {},
                    secondaryLabel = "Zur Lobby"
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(600, ignoreFrameDuration = true)
        save("podium-host-drei-aktionen")
    }

    @Test(timeout = 90000)
    fun tabLeisteWuselIcon() {
        composeRule.mainClock.autoAdvance = false
        // Tab-Leiste: eigener Wusel als Icon (v0.16.1),
        // normal + OPA schmal.
        composeRule.setContent {
            Column {
                com.github.shaeusler15.wuselfang.ui.MainTabBar(
                    selected = com.github.shaeusler15.wuselfang
                        .core.MainTab.FIGURE,
                    onSelect = {},
                    ownFigure = FigureConfig(
                        bodyColorArgb = 0xFF7FB069
                    )
                )
                Box(Modifier.size(320.dp, 80.dp)) {
                    com.github.shaeusler15.wuselfang.ui.MainTabBar(
                        selected = com.github.shaeusler15.wuselfang
                            .core.MainTab.HOME,
                        onSelect = {},
                        ownFigure = FigureConfig(
                            bodyColorArgb = 0xFFE07840
                        )
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(400, ignoreFrameDuration = true)
        save("tab-leiste-wusel-icon")
    }

    @Test(timeout = 90000)
    fun foldableDoppelseitenUndWuselLauf() {
        // Wide foldable (v0.25.2): Home + Wusel side by
        // side, then Album + Optionen; the runner dash
        // between Home and Wusel mid-animation.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Box(Modifier.size(800.dp, 720.dp)) {
                ProfileScreen(
                    stored = StoredProfile(),
                    onChange = {},
                    onCreateGame = {},
                    onJoinGame = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(
            600, ignoreFrameDuration = true
        )
        save("foldable-home-wusel")
        composeRule.onNodeWithTag("tab_figure")
            .performSemanticsAction(
                SemanticsActions.OnClick
            )
        composeRule.mainClock.advanceTimeBy(
            320, ignoreFrameDuration = true
        )
        save("wusel-lauf-mitte")
        composeRule.mainClock.advanceTimeBy(
            800, ignoreFrameDuration = true
        )
        composeRule.onNodeWithTag("tab_album")
            .performSemanticsAction(
                SemanticsActions.OnClick
            )
        composeRule.mainClock.advanceTimeBy(
            900, ignoreFrameDuration = true
        )
        save("foldable-album-optionen")
    }
}
