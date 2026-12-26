package com.github.shaeusler15.wuselfang

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.data.JoystickSide
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.ui.GameScreen
import com.github.shaeusler15.wuselfang.ui.ResultScreen
import org.junit.Rule
import org.junit.Test

/**
 * Alle fünf Modi bis zum Podium (v0.12.0, schließt die
 * Lücke aus docs/TEST-COVERAGE.md). Echte Spiel- und
 * Podium-Screens mit Bots, kurze Runden (6 s + Countdown),
 * damit die Reise pro Release schlank bleibt. Modus-Logik
 * selbst ist unit-getestet – hier zählt der komplette Weg
 * durch die echte UI bis zur Rangliste.
 */
class ModeJourneyTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test(timeout = 180000)
    fun alleModiBisZumPodium() {
        var mode by mutableStateOf(GameModeType.CLASSIC)
        var finished by mutableStateOf<Game?>(null)
        composeRule.setContent {
            val game = finished
            if (game == null) {
                key(mode) {
                    GameScreen(
                        profile = PlayerProfile(name = "Testwusel"),
                        joystickSide = JoystickSide.RIGHT,
                        roundSeconds = 6,
                        botCount = 3,
                        mode = mode,
                        // Zeitraffer: dt-Kappe 50ms/Frame machte
                        // 9s Spielzeit auf langsamem Emulator >45s.
                        timeScale = 8.0,
                        onRoundEnd = { finished = it },
                        onExit = {}
                    )
                }
            } else {
                ResultScreen(
                    game = game,
                    onAgain = {},
                    onHome = {}
                )
            }
        }
        val modes = listOf(
            GameModeType.CLASSIC,
            GameModeType.INFECTION,
            GameModeType.FREEZE,
            GameModeType.CROWN,
            GameModeType.BOMB
        )
        for (next in modes) {
            composeRule.runOnIdle {
                finished = null
                mode = next
            }
            // Countdown (3 s) + Runde (6 s) in Echtzeit;
            // Infektion/Versteinern dürfen früher enden.
            composeRule.waitUntil(timeoutMillis = 20_000) {
                finished != null
            }
            // Kein waitForIdle: Podium-Konfetti/Animationen
            // sind endlos, Idle kommt nie (CI-Hänger).
            // Stattdessen auf den Nochmal-Knopf warten.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText(
                    "Nochmal", substring = true,
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
            }
            // Podium mit Rangliste + Nochmal-Knopf.
            composeRule.onNodeWithText(
                "Nochmal", substring = true, useUnmergedTree = true
            ).assertIsDisplayed()
            val names = composeRule.onAllNodesWithText(
                "Testwusel", substring = true,
                useUnmergedTree = true
            ).fetchSemanticsNodes()
            check(names.isNotEmpty()) {
                "Podium ohne eigenen Namen in $next"
            }
        }
    }
}
