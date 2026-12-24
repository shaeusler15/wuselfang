package com.github.shaeusler15.wuselfang

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

/**
 * Komplette Eltern-Modus-Reise (v0.12.0, schließt die
 * Lücke aus docs/TEST-COVERAGE.md): PIN setzen/eingeben →
 * Eltern-Modus an → zwei Kinder anlegen → Aufgabe anlegen →
 * Kind wählen (PIN) → Aufgabe erledigen → Eltern
 * genehmigen → Guthaben steigt → Kindwechsel nur mit PIN →
 * am Ende Eltern-Modus wieder aus (andere Tests bleiben
 * unberührt). Eindeutige Namen, damit Wiederholungsläufe
 * auf demselben Emulator nicht kollidieren.
 */
class ParentJourneyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun hasText(text: String): Boolean =
        composeRule.onAllNodesWithText(
            text, substring = true, useUnmergedTree = true
        ).fetchSemanticsNodes().isNotEmpty()

    private fun waitText(text: String, timeout: Long = 15_000) {
        composeRule.waitUntil(timeoutMillis = timeout) {
            hasText(text)
        }
    }

    private fun enterPin(pin: String = "1234") {
        pin.forEach { digit ->
            composeRule.onNodeWithText(digit.toString())
                .performClick()
        }
        composeRule.onNodeWithText("OK").performClick()
        composeRule.waitForIdle()
    }

    /** PIN-Gate: erste Einrichtung (2×) oder Eingabe (1×). */
    private fun passParentGate() {
        waitText("Eltern-PIN")
        enterPin()
        if (hasText("PIN nochmal eingeben")) {
            enterPin()
        }
        waitText("Genehmigungen")
    }

    @Test
    fun elternModusKompletteReise() {
        val suffix = (System.currentTimeMillis() % 100000).toString()
        val childA = "KindA$suffix"
        val childB = "KindB$suffix"
        val taskTitle = "Testaufgabe$suffix"

        // Einstellungen → Eltern-Modus → PIN-Gate.
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Eltern-Modus", substring = true)
            .performScrollTo()
            .performClick()
        passParentGate()

        // Eltern-Modus einschalten (falls aus).
        composeRule.onNodeWithTag("parent_mode_switch")
            .performScrollTo()
        if (hasText("Wuselfang spielt sich wie immer")) {
            composeRule.onNodeWithTag("parent_mode_switch")
                .performClick()
            composeRule.waitForIdle()
        }

        // Zwei Kinder anlegen.
        for (name in listOf(childA, childB)) {
            composeRule.onNodeWithTag("parent_new_child_name")
                .performScrollTo()
                .performTextInput(name)
            composeRule.onNodeWithTag("parent_add_child")
                .performScrollTo()
                .performClick()
            composeRule.waitForIdle()
        }

        // Aufgabe für das zuletzt angelegte Kind (B) wäre
        // falsch – Kind A auswählen, dann Aufgabe anlegen.
        composeRule.onNodeWithText(childA)
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("parent_new_task_title")
            .performScrollTo()
            .performTextInput(taskTitle)
        composeRule.onNodeWithTag("parent_add_task")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(taskTitle, substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Fertig → Profilauswahl → Kind A nur mit PIN.
        composeRule.onNodeWithText("Fertig", substring = true)
            .performClick()
        waitText("Wer spielt?")
        composeRule.onNodeWithText(childA, substring = true)
            .performScrollTo()
            .performClick()
        waitText("Hallo $childA")
        enterPin()
        waitText("Hallo $childA! 👋")
        // Basiszeit 10 Minuten sichtbar.
        composeRule.onNodeWithText(
            "Minuten Spielzeit", substring = true
        ).assertIsDisplayed()

        // Aufgabe erledigen.
        composeRule.onNodeWithText("Meine Aufgaben", substring = true)
            .performScrollTo()
            .performClick()
        waitText(taskTitle)
        composeRule.onNodeWithTag("child_task_done")
            .performScrollTo()
            .performClick()
        waitText("Wartet auf Mama/Papa")

        // Eltern genehmigen (PIN-Gate dazwischen).
        composeRule.onNodeWithText("Eltern-Bereich", substring = true)
            .performClick()
        passParentGate()
        composeRule.onNodeWithTag("parent_approve")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        waitText("Nichts zu genehmigen")

        // Guthaben von Kind A: 10 Basis + 15 Aufgabe = 25.
        composeRule.onNodeWithText(childA)
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Guthaben: 25", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Zurück zur Auswahl, Kind A wählen (PIN), dann
        // Kindwechsel zu B – wieder nur mit PIN.
        composeRule.onNodeWithText("Fertig", substring = true)
            .performClick()
        waitText("Wer spielt?")
        composeRule.onNodeWithText(childA, substring = true)
            .performScrollTo()
            .performClick()
        waitText("Hallo $childA")
        enterPin()
        waitText("Hallo $childA! 👋")
        composeRule.onNodeWithText(
            "Noch 25 Minuten", substring = true
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Kind wechseln", substring = true)
            .performScrollTo()
            .performClick()
        waitText("Kind wechseln 🐾")
        composeRule.onNodeWithText(childB, substring = true)
            .performScrollTo()
            .performClick()
        waitText("Hallo $childB")
        enterPin()
        waitText("Hallo $childB! 👋")

        // Aufräumen: Eltern-Modus wieder aus, damit andere
        // Journeys den normalen Start sehen.
        composeRule.onNodeWithText("🔐")
            .performScrollTo()
            .performClick()
        passParentGate()
        composeRule.onNodeWithTag("parent_mode_switch")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Fertig", substring = true)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
    }
}
