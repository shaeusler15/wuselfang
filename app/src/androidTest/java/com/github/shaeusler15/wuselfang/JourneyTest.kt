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

    @Test
    fun ersterStart_TabsUndWischen() {
        // Home mit Spiel-Knöpfen + Tab-Leiste.
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
        composeRule.onNodeWithText("Spiel erstellen", substring = true)
            .assertIsDisplayed()
        // Tabs antippen.
        composeRule.onNodeWithTag("tab_album").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_figure").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kamera").assertExists()
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitForIdle()
        // Wischen wechselt den Tab (Home -> Album -> Home).
        composeRule.onNodeWithTag("main_tab_bar")
            .performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("main_tab_bar")
            .performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Spiel erstellen", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun trainingStartenUndAbbrechen() {
        composeRule.onNodeWithTag("training_button")
            .performScrollTo()
            .performClick()
        try {
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText(
                    "Kamera:", substring = true,
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (error: Throwable) {
            try {
                val bitmap = composeRule.onRoot()
                    .captureToImage()
                    .asAndroidBitmap()
                val dir = java.io.File(
                    androidx.test.platform.app
                        .InstrumentationRegistry
                        .getInstrumentation().targetContext
                        .getExternalFilesDir(null),
                    "screenshots"
                )
                dir.mkdirs()
                java.io.FileOutputStream(
                    java.io.File(dir, "journey-failure.png")
                ).use { out ->
                    bitmap.compress(
                        android.graphics.Bitmap.CompressFormat.PNG,
                        100, out
                    )
                }
            } catch (ignored: Throwable) {
            }
            throw AssertionError(
                "Kamera-Pille fehlt. Baum:\n" +
                    composeRule.onRoot().printToString(),
                error
            )
        }
        // Im Spiel: Kamera-Knopf + Abbrechen unten.
        composeRule.onNodeWithText(
            "Kamera:", substring = true, useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Kamera:", substring = true, useUnmergedTree = true
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Abbrechen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
    }

    @Test
    fun lobbyErstellenUndVerlassen() {
        composeRule.onNodeWithTag("create_game_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Spiel erstellt", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Lobby verlassen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
    }

    @Test
    fun kameraEinstellungBleibtNachNeustart() {
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("📐 Schräg").performClick()
        composeRule.waitForIdle()
        // App neu starten (Activity recreate wie Drehen/Neustart).
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(
            "Schräg 📐 – Arena gekippt", substring = true
        ).assertExists()
        // Zurück auf Totale für andere Tests.
        composeRule.onNodeWithText("🗺️ Totale").performClick()
        composeRule.waitForIdle()
    }
}
