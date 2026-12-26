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
import androidx.compose.ui.test.swipeUp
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
        // Uhr einfrieren; waitUntil schiebt sie bei Bedarf
        // frameweise weiter, Klicks/Wischen bleiben echt.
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
        composeRule.mainClock.advanceTimeBy(700)
    }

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
        ).performClick()
        // Bot-Runde läuft (Countdown + Spiel): Kamera-/
        // Abbrechen-Icon oben oder schon das Podium zählt.
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithText(
                "Nochmal", substring = true,
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty() ||
                try {
                    composeRule.onNodeWithTag("camera_button")
                        .fetchSemanticsNode() != null
                } catch (e: AssertionError) {
                    false
                }
        }
        val inGame = try {
            composeRule.onNodeWithTag("camera_button")
                .fetchSemanticsNode() != null
        } catch (e: AssertionError) {
            false
        }
        if (inGame) {
            composeRule.onRoot().performTouchInput {
                swipeUp(
                    startY = height * 0.85f,
                    endY = height * 0.6f
                )
            }
            idle()
            composeRule.onNodeWithTag("camera_button")
                .performClick()
            idle()
            composeRule.onNodeWithTag("exit_button")
                .performClick()
        } else {
            composeRule.onNodeWithText(
                "Lobby verlassen", substring = true
            ).performClick()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(
                "Spiel erstellen", substring = true,
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        }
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
        composeRule.onNodeWithText("📐 Schräg").performClick()
        idle()
        // App neu starten (Activity recreate wie Drehen/Neustart).
        composeRule.activityRule.scenario.recreate()
        idle()
        composeRule.onNodeWithTag("tab_settings").performClick()
        idle()
        composeRule.onNodeWithText(
            "Schräg 📐 – Arena gekippt", substring = true
        ).assertExists()
        // Zurück auf Totale für andere Tests.
        composeRule.onNodeWithText("🗺️ Totale").performClick()
        idle()
    }
}
