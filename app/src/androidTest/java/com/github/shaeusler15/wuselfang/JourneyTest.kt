package com.github.shaeusler15.wuselfang

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.BeforeClass
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Emulator-Nutzer-Reisen (v0.10.0 Test-Pipeline): komplette
 * Wege durch die echte App statt Doppelung der Unit-Tests.
 * Läuft nur pro Release / bei Bedarf (siehe Workflow), nicht
 * bei jedem Push.
 */
class JourneyTest {

    companion object {
        // System-Animationen aus, BEVOR die Activity startet:
        // App liest animator_duration_scale beim Start und
        // startet dann keine Endlos-Frame-Schleifen (sonst
        // wird Compose nie idle, jeder Klick blockiert).
        // Workflow disable-animations allein reicht nicht,
        // wenn alte Pipeline läuft.
        @BeforeClass @JvmStatic
        fun disableAnimations() =
            EmulatorTestSupport.disableAnimations()
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun freezeInfiniteAnimations() {
        // Endlos-Animationen (Wusel-Atmen/Hüpfen, Online-
        // Wusel) dürfen Compose in Journeys nie idle werden
        // lassen (ComposeNotIdleException in CI v0.17.1).
        // Uhr einfrieren; pumpUntil schiebt sie begrenzt
        // weiter und lässt Echtzeit-Threads (Host/Netz)
        // dazwischen laufen. waitUntil allein tat das in
        // CI v0.17.4 nicht zuverlässig (20-s-Timeout).
        composeRule.mainClock.autoAdvance = false
    }

    /**
     * Endliche Animationen (Tab-Wechsel, Countdown)
     * gezielt ablaufen lassen. KEIN waitForIdle():
     * bei eingefrorener Uhr (autoAdvance=false) wartet
     * das auf Frame-Callbacks, die nie laufen dürfen –
     * Deadlock bis zum CI-Job-Timeout (v0.17.2, 30 Min).
     * advanceTimeBy ist begrenzt und reicht als Settle.
     */
    private fun idle() {
        // 350 ms Settle als EIN Frame-Sprung
        // (ignoreFrameDuration, v0.18.1): Animationen sind
        // danach fertig, aber der Emulator rendert nicht
        // ~21 schwere Panorama-Frames pro Schritt – das
        // war der Hauptgrund für Journey-Timeouts.
        composeRule.mainClock.advanceTimeBy(
            350, ignoreFrameDuration = true
        )
        Thread.sleep(10)
    }

    /**
     * Begrenztes Warten auf Echtzeit-Ereignisse (Host-
     * Thread, Countdown, Snapshot): Frame-Uhr in kleinen
     * Schritten vorpumpen und dazwischen Echtzeit geben,
     * statt waitUntil bei eingefrorener Uhr. Hartes
     * Deadline-Limit, danach benannter Fehler mit Kontext.
     */
    private fun pumpUntil(
        timeoutMillis: Long,
        description: String,
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            composeRule.mainClock.advanceTimeBy(100, ignoreFrameDuration = true)
            Thread.sleep(25)
        }
        if (condition()) return
        throw AssertionError(
            "Timeout (${timeoutMillis}ms) beim Warten auf: " +
                description + "\n" +
                composeRule.onRoot(useUnmergedTree = true)
                    .printToString()
        )
    }

    private fun hasTag(tag: String): Boolean = try {
        composeRule.onNodeWithTag(tag)
            .fetchSemanticsNode() != null
    } catch (e: AssertionError) {
        false
    }

    private fun hasText(text: String): Boolean =
        composeRule.onAllNodesWithText(
            text, substring = true, useUnmergedTree = true
        ).fetchSemanticsNodes().isNotEmpty()

    // KEIN performScrollTo() (v0.19.5): das wartet auf
    // Scroll-Animation/Idle, bei eingefrorener Test-Uhr
    // (autoAdvance=false) hängt es bis zum 180-s-Timeout
    // (CI v0.19.4, Eltern-Reise 2x). Stattdessen begrenzt
    // per ScrollBy-Semantics-Aktion auf dem nächsten
    // Scroll-Vorfahren scrollen und die Uhr dazwischen
    // pumpen. Semantics-Klicks bräuchten keine Sicht-
    // barkeit, assertIsDisplayed aber schon.
    // Sichtbarkeit (CI v0.19.8, Eltern-Reise Zeile 390,
    // parent_task_<Titel>): alter Helper stoppte, sobald
    // die Knotenmitte irgendwo im FENSTER lag, und gab
    // nach EINEM Schritt ohne Bewegung auf. Die neue,
    // hohe Beitragskarte lag dann noch unterhalb des
    // Scroll-Viewports (Daumenleiste/Tastatur darunter),
    // vom Scroll-Container geclippt -> assertIsDisplayed
    // rot, obwohl der Knoten existierte. Jetzt: echtes
    // Viewport = Bounds des Scroll-Vorfahren, Ziel ganz
    // darin bzw. (center=true / hohe Karte) mittig darin,
    // Schritte auf 3/4 Viewport begrenzt, erst nach 5
    // Schritten ohne Bewegung aufgeben (ScrollBy wirkt
    // asynchron, Uhr ist eingefroren), Richtungswechsel
    // nur bei nachweislich falscher Bewegungsrichtung.
    private fun scrollIntoView(
        node: SemanticsNodeInteraction,
        center: Boolean = false
    ) {
        var sign = 1f
        var flipped = false
        var lastTop = Float.NaN
        var lastSent = 0f
        var noProgress = 0
        for (scrollAttempt in 0 until 40) {
            val target = try {
                node.fetchSemanticsNode()
            } catch (e: AssertionError) {
                null
            } ?: return
            val root = composeRule.onRoot()
                .fetchSemanticsNode() ?: return
            val bounds = target.boundsInRoot
            val rootBounds = root.boundsInRoot
            var ancestor = target.parent
            while (ancestor != null &&
                SemanticsActions.ScrollBy !in ancestor.config) {
                ancestor = ancestor.parent
            }
            val viewport = ancestor?.boundsInRoot ?: rootBounds
            var vpTop = maxOf(viewport.top, rootBounds.top)
            var vpBottom = minOf(viewport.bottom, rootBounds.bottom)
            if (vpBottom <= vpTop) {
                vpTop = rootBounds.top
                vpBottom = rootBounds.bottom
            }
            val vpHeight = vpBottom - vpTop
            // Knoten existiert, ist aber (noch) nicht
            // platziert: bounds 0,0,0,0 (CI v0.19.10,
            // parent_task). Keine LazyColumn/virtualisiert
            // (CenteredScrollColumn = Column+verticalScroll),
            // also Layout abwarten und blind nach unten
            // scrollen, statt aus centerY=0 falsch nach
            // oben zu scrollen und aufzugeben.
            if (bounds.width <= 0f || bounds.height <= 0f) {
                val blind = ancestor
                    ?.config?.get(SemanticsActions.ScrollBy)
                    ?.action
                if (blind != null) {
                    blind(0f, (vpHeight * 0.75f).coerceAtLeast(1f))
                }
                composeRule.mainClock.advanceTimeByFrame()
                idle()
                lastTop = Float.NaN
                noProgress = 0
                continue
            }
            val vpCenter = (vpTop + vpBottom) / 2f
            val centerY = (bounds.top + bounds.bottom) / 2f
            val fullyVisible = bounds.top >= vpTop - 1f &&
                bounds.bottom <= vpBottom + 1f
            val centered = kotlin.math.abs(centerY - vpCenter) <=
                maxOf(24f, vpHeight * 0.08f)
            if (centered && (center || fullyVisible ||
                    bounds.bottom - bounds.top > vpHeight)) {
                return
            }
            if (!center && fullyVisible) return
            if (!lastTop.isNaN()) {
                val moved = bounds.top - lastTop
                if (kotlin.math.abs(moved) < 1f) {
                    noProgress++
                    if (noProgress >= 5) return
                } else {
                    noProgress = 0
                    // Gesendetes +y muss die Oberkante nach
                    // oben ziehen (moved < 0); sonst einmal
                    // das Vorzeichen drehen.
                    if (!flipped && lastSent != 0f &&
                        moved * lastSent > 0f) {
                        sign = -sign
                        flipped = true
                    }
                }
            }
            val scrollBy = ancestor
                ?.config?.get(SemanticsActions.ScrollBy)
                ?.action ?: return
            val dy = centerY - vpCenter
            val maxStep = (vpHeight * 0.75f).coerceAtLeast(1f)
            val step = dy.coerceIn(-maxStep, maxStep)
            lastTop = bounds.top
            lastSent = sign * step
            if (!scrollBy(0f, lastSent)) {
                noProgress++
                if (noProgress >= 5) return
            }
            idle()
        }
    }

    private fun scrollSemantics(node: SemanticsNodeInteraction) {
        scrollIntoView(node)
        idle()
    }

    private fun clickTag(tag: String, scroll: Boolean = true) {
        pumpUntil(15_000, "Tag $tag") { hasTag(tag) }
        if (scroll) scrollSemantics(composeRule.onNodeWithTag(tag))
        composeRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        idle()
    }

    /**
     * Real touch click (not semantics): regression v0.21.0,
     * the floating joystick layer used to swallow the tap
     * on the close button; a semantics click masked that.
     */
    private fun touchTag(tag: String) {
        pumpUntil(15_000, "Tag $tag") { hasTag(tag) }
        composeRule.onNodeWithTag(tag)
            .performTouchInput { click(center) }
        idle()
    }

    /** Content description of the camera button, if present. */
    private fun cameraDescription(): String? = try {
        // SemanticsConfiguration has no getOrNull in this
        // Compose version; guard with `in` and then `get`,
        // as the ScrollBy lookups above already do.
        val config = composeRule.onNodeWithTag("camera_button")
            .fetchSemanticsNode()
            ?.config
        if (config != null &&
            SemanticsProperties.ContentDescription in config
        ) {
            config[SemanticsProperties.ContentDescription]
                .firstOrNull()
        } else {
            null
        }
    } catch (e: AssertionError) {
        null
    }

    private fun clickText(text: String) {
        pumpUntil(15_000, "Text $text") { hasText(text) }
        scrollSemantics(
            composeRule.onNodeWithText(text, substring = true)
        )
        composeRule.onNodeWithText(text, substring = true)
            .performSemanticsAction(SemanticsActions.OnClick)
        idle()
    }


    /**
     * Tab-Leiste sicherstellen (CI v0.19.5 tab_settings
     * not found): liess ein Eltern-Lauf den Modus an,
     * startet die App in der Kinderauswahl ohne Tabs.
     * Dann ueber Familienbereich + Test-PIN den Modus
     * ausmachen, statt 15 s auf einen Tab zu warten,
     * der nie kommt.
     */
    private fun ensureTabBar() {
        pumpUntil(15_000, "Tab-Leiste oder Kinderauswahl") {
            hasTag("tab_settings") || hasText("Wer spielt?")
        }
        if (hasTag("tab_settings")) return
        clickTag("thumb_primary", scroll = false)
        pumpUntil(10_000, "Eltern-PIN") { hasText("Eltern-PIN") }
        "1234".forEach { digit ->
            composeRule.onNodeWithText(digit.toString())
                .performSemanticsAction(SemanticsActions.OnClick)
        }
        composeRule.onNodeWithText("OK")
            .performSemanticsAction(SemanticsActions.OnClick)
        idle()
        if (hasText("PIN nochmal eingeben")) {
            "1234".forEach { digit ->
                composeRule.onNodeWithText(digit.toString())
                    .performSemanticsAction(
                        SemanticsActions.OnClick
                    )
            }
            composeRule.onNodeWithText("OK")
                .performSemanticsAction(SemanticsActions.OnClick)
            idle()
        }
        pumpUntil(10_000, "Eltern-Schalter") {
            hasTag("parent_mode_switch")
        }
        clickTag("parent_mode_switch")
        clickTag("thumb_primary", scroll = false)
        pumpUntil(15_000, "Tab-Leiste nach Eltern-Aus") {
            hasTag("tab_settings")
        }
    }

    @Test(timeout = 180000)
    fun ersterStart_TabsUndWischen() {
        ensureTabBar()
        // Home mit Spiel-Knöpfen + Tab-Leiste.
        pumpUntil(15_000, "Home Start") {
            hasTag("main_tab_bar") &&
                hasTag("create_game_button")
        }
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
        composeRule.onNodeWithText("Spiel erstellen", substring = true)
            .assertIsDisplayed()
        // Tabs antippen.
        clickTag("tab_album", scroll = false)
        clickTag("tab_figure", scroll = false)
        clickTag("tab_settings", scroll = false)
        pumpUntil(10_000, "Optionen Kamera") { hasText("Kamera") }
        clickTag("tab_home", scroll = false)
        // Wischen wechselt den Tab (Home -> Album -> Home).
        // Wischen auf dem Pager (nicht der Tab-Leiste,
        // die keine Geste hat): Home -> Wusel -> Home.
        // Touch-Injektion synchronisiert auf Idle: Uhr kurz
        // laufen lassen (Home-Loops respektieren Animations-
        // Aus), danach wieder einfrieren.
        composeRule.mainClock.autoAdvance = true
        composeRule.onNodeWithTag("main_pager")
            .performTouchInput { swipeLeft() }
        Thread.sleep(600)
        composeRule.onNodeWithTag("main_pager")
            .performTouchInput { swipeRight() }
        Thread.sleep(600)
        composeRule.mainClock.autoAdvance = false
        idle()
        pumpUntil(10_000, "Home nach Wischen") {
            hasTag("create_game_button")
        }
        composeRule.onNodeWithText("Spiel erstellen", substring = true)
            .assertIsDisplayed()
    }

    @Test(timeout = 180000)
    fun alleinGegenBotsUeberErstellenStartenUndAbbrechen() {
        // v0.13.0: kein „Mit Bots üben“-Knopf mehr – Bots
        // laufen über „Spiel erstellen“ (Lobby), allein
        // gegen Bots muss klar startbar sein.
        clickTag("create_game_button")
        pumpUntil(15_000, "Lobby Bot-Wusel") {
            hasText("Bot-Wusel dazunehmen")
        }
        // Persistierte Bot-Anzahl kann 0 sein (früherer
        // Test/Lauf): dann ist Start deaktiviert
        // („Warte auf Mitspieler“). Bots dazunehmen,
        // bis Los geht's aktiv ist.
        var guard = 0
        while (!hasText("Los geht's!") && guard < 8) {
            clickTag("lobby_bot_plus")
            guard++
        }
        pumpUntil(10_000, "Los geht's aktiv") {
            hasText("Los geht's!")
        }
        clickTag("thumb_primary", scroll = false)
        // Bot-Runde läuft (Bereit-Phase + Countdown +
        // Spiel, Host-Thread in Echtzeit): Kamera-/
        // Abbrechen-Icon oben oder schon das Podium zählt.
        // Frame-Uhr vorpumpen, damit Countdown/HUD auch
        // bei eingefrorener Uhr Fortschritt machen.
        pumpUntil(30_000, "Bot-Runde (Kamera/Podium)") {
            hasText("Nochmal") ||
                hasTag("camera_button") ||
                hasTag("exit_button")
        }
        val inGame = hasTag("camera_button")
        if (inGame) {
            // Camera button must cycle endlessly through
            // all modes on repeated real touches at the
            // SAME spot (regression: entering 3D inserted
            // the 3D-control button between camera and
            // close, shifting the camera left, so the next
            // tap hit 3D-control and the camera seemed
            // stuck). Six taps = two full cycles.
            val descriptions = listOf(
                "Kamera: Totale 🗺️",
                "Kamera: Nah dran 🔍",
                "Kamera: 3D 🧊"
            )
            val startIndex = descriptions.indexOf(
                cameraDescription()
            )
            if (startIndex < 0) {
                throw AssertionError(
                    "Unknown camera description: " +
                        cameraDescription()
                )
            }
            val cameraNode = composeRule
                .onNodeWithTag("camera_button")
                .fetchSemanticsNode()
                ?: throw AssertionError("camera_button gone")
            val tapSpot = cameraNode.boundsInRoot.center
            repeat(6) { step ->
                composeRule.onRoot().performTouchInput {
                    click(Offset(tapSpot.x, tapSpot.y))
                }
                idle()
                val expected = descriptions[
                    (startIndex + step + 1) % descriptions.size
                ]
                pumpUntil(
                    10_000,
                    "Kamera-Wechsel zu $expected"
                ) { cameraDescription() == expected }
                val center = composeRule
                    .onNodeWithTag("camera_button")
                    .fetchSemanticsNode()
                    ?.boundsInRoot?.center
                    ?: throw AssertionError(
                        "camera_button gone after tap"
                    )
                if (kotlin.math.abs(center.x - tapSpot.x) > 1f ||
                    kotlin.math.abs(center.y - tapSpot.y) > 1f
                ) {
                    throw AssertionError(
                        "Camera button moved from $tapSpot " +
                            "to $center in mode $expected"
                    )
                }
            }
            touchTag("exit_button")
            // Falls der erste Klick im Countdown/HUD-Umbau
            // verpufft ist: einmal gezielt nachklicken,
            // statt 15 s auf Home zu warten (CI v0.18.0).
            if (hasTag("exit_button") &&
                !hasTag("create_game_button")) {
                touchTag("exit_button")
            }
        } else {
            clickTag("thumb_back", scroll = false)
        }
        pumpUntil(30_000, "zurück auf Home") {
            hasTag("create_game_button")
        }
        composeRule.onNodeWithTag("main_tab_bar")
            .assertIsDisplayed()
    }
    @Test(timeout = 180000)
    fun lobbyErstellenUndVerlassen() {
        clickTag("create_game_button")
        pumpUntil(15_000, "Spiel erstellt") {
            hasText("Spiel erstellt")
        }
        clickTag("thumb_back", scroll = false)
        pumpUntil(15_000, "Tab-Leiste nach Lobby verlassen") {
            hasTag("main_tab_bar")
        }
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
    }

    @Test(timeout = 180000)
    fun kameraEinstellungBleibtNachNeustart() {
        ensureTabBar()
        clickTag("tab_settings", scroll = false)
        // Kamera-Chip per Tag (Text kommt auch im
        // Untertitel vor -> Mehrdeutigkeit), hinscrollen.
        clickTag("camera_chip_close")
        pumpUntil(10_000, "Nah-dran-Hinweis nach Auswahl") {
            hasText("Nah dran 🔍 – Kamera fährt mit")
        }
        // App neu starten (Activity recreate wie Drehen/Neustart).
        composeRule.activityRule.scenario.recreate()
        // Neue Activity = Uhr ggf. wieder autoAdvance:
        // erneut einfrieren, sonst rendert idle() falsch.
        composeRule.mainClock.autoAdvance = false
        idle()
        pumpUntil(10_000, "Tab-Leiste nach Neustart") {
            hasTag("tab_settings")
        }
        clickTag("tab_settings", scroll = false)
        // Persistierte Auswahl muss als Hinweis wieder da
        // sein – pumpen statt einmalig assertExists, weil
        // Scroll-Position/Composition nach Neustart erst
        // ankommen müssen.
        pumpUntil(15_000, "Nah-dran-Hinweis nach Neustart") {
            hasText("Nah dran 🔍 – Kamera fährt mit")
        }
        // Zurück auf Totale für andere Tests.
        clickTag("camera_chip_total")
        pumpUntil(10_000, "Totale-Hinweis") {
            hasText("Totale 🗺️ – ganze Arena sichtbar")
        }
    }
}
