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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
            composeRule.mainClock.advanceTimeBy(200, ignoreFrameDuration = true)
            Thread.sleep(50)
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

    @Test(timeout = 180000)
    fun ersterStart_TabsUndWischen() {
        // Home mit Spiel-Knöpfen + Tab-Leiste.
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
        composeRule.onNodeWithText("Spiel erstellen", substring = true)
            .assertIsDisplayed()
        // Tabs antippen.
        composeRule.onNodeWithTag("tab_album").performClick()
        idle()
        composeRule.onNodeWithTag("tab_figure").performClick()
        idle()
        composeRule.onNodeWithTag("tab_settings").performClick()
        idle()
        composeRule.onNodeWithText("Kamera").assertExists()
        composeRule.onNodeWithTag("tab_home").performClick()
        idle()
        // Wischen wechselt den Tab (Home -> Album -> Home).
        composeRule.onNodeWithTag("main_tab_bar")
            .performTouchInput { swipeLeft() }
        idle()
        composeRule.onNodeWithTag("main_tab_bar")
            .performTouchInput { swipeRight() }
        idle()
        composeRule.onNodeWithText("Spiel erstellen", substring = true)
            .assertIsDisplayed()
    }

    @Test(timeout = 180000)
    fun alleinGegenBotsUeberErstellenStartenUndAbbrechen() {
        // v0.13.0: kein „Mit Bots üben“-Knopf mehr – Bots
        // laufen über „Spiel erstellen“ (Lobby), allein
        // gegen Bots muss klar startbar sein.
        composeRule.onNodeWithTag("create_game_button")
            .performScrollTo()
            .performClick()
        idle()
        composeRule.onNodeWithText(
            "Bot-Wusel dazunehmen", substring = true
        ).assertExists()
        composeRule.onNodeWithText(
            "Los geht's!", substring = true
        ).assertIsDisplayed().performClick()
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
            // Kein Wisch auf der Wurzel (v0.18.1): der konnte
            // als Joystick-/Tab-Geste enden und den
            // Abbrechen-Klick ins Leere laufen lassen.
            composeRule.onNodeWithTag("camera_button")
                .performClick()
            idle()
            // Kamerawechsel muss sichtbar ankommen.
            pumpUntil(10_000, "Kamera-Knopf nach Wechsel") {
                hasTag("camera_button") && hasTag("exit_button")
            }
            composeRule.onNodeWithTag("exit_button")
                .performClick()
            idle()
            // Falls der erste Klick im Countdown/HUD-Umbau
            // verpufft ist: einmal gezielt nachklicken,
            // statt 15 s auf Home zu warten (CI v0.18.0).
            if (hasTag("exit_button") &&
                !hasTag("create_game_button")) {
                composeRule.onNodeWithTag("exit_button")
                    .performClick()
                idle()
            }
        } else {
            composeRule.onNodeWithText(
                "Lobby verlassen", substring = true
            ).performClick()
        }
        pumpUntil(30_000, "zurück auf Home") {
            hasTag("create_game_button")
        }
        composeRule.onNodeWithTag("main_tab_bar")
            .assertIsDisplayed()
    }
    @Test(timeout = 180000)
    fun lobbyErstellenUndVerlassen() {
        composeRule.onNodeWithTag("create_game_button")
            .performScrollTo()
            .performClick()
        idle()
        composeRule.onNodeWithText("Spiel erstellt", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Lobby verlassen").performClick()
        idle()
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
    }

    @Test(timeout = 180000)
    fun kameraEinstellungBleibtNachNeustart() {
        composeRule.onNodeWithTag("tab_settings").performClick()
        idle()
        // Kamera-Gruppe kann unter der Falz liegen:
        // erst hinscrollen, dann klicken (CI v0.18.0:
        // Nah-dran-Hinweis nicht gefunden).
        composeRule.onNodeWithText("🔍 Nah dran")
            .performScrollTo()
            .performClick()
        idle()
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
        composeRule.onNodeWithTag("tab_settings").performClick()
        idle()
        // Persistierte Auswahl muss als Hinweis wieder da
        // sein – pumpen statt einmalig assertExists, weil
        // Scroll-Position/Composition nach Neustart erst
        // ankommen müssen.
        pumpUntil(15_000, "Nah-dran-Hinweis nach Neustart") {
            hasText("Nah dran 🔍 – Kamera fährt mit")
        }
        composeRule.onNodeWithText(
            "Nah dran 🔍 – Kamera fährt mit", substring = true
        ).performScrollTo().assertIsDisplayed()
        // Zurück auf Totale für andere Tests.
        composeRule.onNodeWithText("🗺️ Totale")
            .performScrollTo()
            .performClick()
        idle()
        pumpUntil(10_000, "Totale-Hinweis") {
            hasText("Totale 🗺️ – ganze Arena sichtbar")
        }
    }
}
