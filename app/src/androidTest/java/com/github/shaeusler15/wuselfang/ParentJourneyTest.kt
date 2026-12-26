package com.github.shaeusler15.wuselfang

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Komplette Eltern-Modus-V2-Reise (Familienabsprache):
 * PIN setzen/eingeben → Eltern-Modus an → zwei Kinder
 * gemeinsam einrichten (Basiszeit, Beiträge wählen,
 * Zusatzzeit-Frage, Absprache-Karte) → Beitrag anlegen →
 * Kind wählen (PIN) → Basiszeit sehen → Beitrag erledigen
 * → Feier + „wartet auf Danke“ → Eltern danken → Basiszeit
 * unverändert, keine Zusatzzeit (Default aus) →
 * Kindwechsel nur mit PIN → am Ende Eltern-Modus wieder
 * aus (andere Tests bleiben unberührt). Eindeutige Namen,
 * damit Wiederholungsläufe auf demselben Emulator nicht
 * kollidieren.
 */
class ParentJourneyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun freezeInfiniteAnimations() {
        // Endlos-Animationen (Wusel-Atmen/Hüpfen, Online-
        // Wusel) dürfen Compose in Journeys nie idle werden
        // lassen (ComposeNotIdleException in CI v0.17.1).
        // Uhr einfrieren; waitText pumpt sie begrenzt
        // weiter und lässt Echtzeit-Threads dazwischen
        // laufen (CI v0.17.4: 300-s-Timeout).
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
        // (ignoreFrameDuration, v0.18.1): bei ~80
        // Schritten rendert der Emulator so ~80 statt
        // ~1700 schwere Frames – das 300-s-Timeout
        // (CI v0.18.0) kam von den Frame-Massen, nicht
        // von der Reise selbst. Reise bleibt komplett.
        composeRule.mainClock.advanceTimeBy(
            350, ignoreFrameDuration = true
        )
        Thread.sleep(30)
    }

    private fun hasText(text: String): Boolean =
        composeRule.onAllNodesWithText(
            text, substring = true, useUnmergedTree = true
        ).fetchSemanticsNodes().isNotEmpty()

    /**
     * Begrenztes Warten: Frame-Uhr in kleinen Schritten
     * vorpumpen, dazwischen Echtzeit für Persistenz/
     * Verzögerungen geben. Hartes Limit pro Schritt,
     * damit ein Hänger früh und benannt fehlschlägt
     * statt erst am 300-s-Test-Timeout.
     */
    private fun waitText(text: String, timeout: Long = 10_000) {
        val deadline = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < deadline) {
            if (hasText(text)) return
            // Ein Frame-Sprung pro Runde reicht hier:
            // Eltern-Screens haben keine frame-getriebene
            // Spiellogik, nur endliche Animationen.
            composeRule.mainClock.advanceTimeBy(
                200, ignoreFrameDuration = true
            )
            Thread.sleep(50)
        }
        if (hasText(text)) return
        throw AssertionError(
            "Timeout (${timeout}ms) beim Warten auf Text: $text"
        )
    }

    private fun enterPin(pin: String = "1234") {
        pin.forEach { digit ->
            composeRule.onNodeWithText(digit.toString())
                .performClick()
        }
        composeRule.onNodeWithText("OK").performClick()
        idle()
    }

    /** PIN-Gate: erste Einrichtung (2×) oder Eingabe (1×). */
    private fun passParentGate() {
        waitText("Eltern-PIN")
        enterPin()
        if (hasText("PIN nochmal eingeben")) {
            enterPin()
        }
        waitText("Wartet auf Danke")
    }

    private fun clickText(text: String) {
        waitText(text)
        composeRule.onNodeWithText(text, substring = true)
            .performScrollTo()
            .performClick()
        idle()
    }

    /** Exakter Knopf-Text (Absprache-Text enthält ihn auch). */
    private fun clickExact(text: String) {
        waitText(text)
        composeRule.onNodeWithText(text)
            .performScrollTo()
            .performClick()
        idle()
    }

    /**
     * Gemeinsame Einrichtung: Kind → Basiszeit (Default
     * 10) → 2 Beiträge wählen → Zusatzzeit-Frage →
     * Absprache-Karte → Abgemacht.
     */
    private fun setupChild(name: String) {
        composeRule.onNodeWithTag("parent_add_child")
            .performScrollTo()
            .performClick()
        idle()
        waitText("Gemeinsam einrichten")
        composeRule.onNodeWithTag("parent_new_child_name")
            .performScrollTo()
            .performTextInput(name)
        clickExact("Weiter ›")
        waitText("Basiszeit vereinbaren")
        // Basiszeit gehört dem Kind, wird nie weggenommen.
        waitText("wird nie weggenommen")
        clickExact("Weiter ›")
        waitText("Was möchtest du übernehmen?")
        // Zwei Beiträge auswählen (erste beiden Vorlagen).
        val chips = composeRule.onAllNodesWithTag("setup_contribution")
        chips[0].performScrollTo().performClick()
        idle()
        chips[1].performScrollTo().performClick()
        idle()
        waitText("2 von 2–4 ausgewählt")
        clickExact("Weiter ›")
        waitText("Zusatzzeit für Beiträge?")
        clickExact("Weiter ›")
        waitText("Unsere Absprache")
        // Absprache-Karte nennt Kind und Basiszeit.
        waitText("$name spielt jeden Tag 10 Minuten")
        clickExact("Abgemacht 🤝")
        waitText("Wartet auf Danke")
    }

    @Test(timeout = 300000)
    fun elternModusKompletteReise() {
        val suffix = (System.currentTimeMillis() % 100000).toString()
        val childA = "KindA$suffix"
        val childB = "KindB$suffix"
        val taskTitle = "Testbeitrag$suffix"

        // Einstellungen → Familienbereich → PIN-Gate.
        composeRule.onNodeWithTag("tab_settings").performClick()
        idle()
        composeRule.onNodeWithText("Familienbereich", substring = true)
            .performScrollTo()
            .performClick()
        passParentGate()

        // Eltern-Modus einschalten (falls aus).
        composeRule.onNodeWithTag("parent_mode_switch")
            .performScrollTo()
        if (hasText("Wuselfang spielt sich wie immer")) {
            composeRule.onNodeWithTag("parent_mode_switch")
                .performClick()
            idle()
        }

        // Zwei Kinder gemeinsam einrichten.
        setupChild(childA)
        setupChild(childB)

        // Eigenen Beitrag für Kind A anlegen (Zusatzzeit
        // ist per Default aus, Beitrag zählt trotzdem).
        composeRule.onNodeWithText(childA)
            .performScrollTo()
            .performClick()
        idle()
        composeRule.onNodeWithTag("parent_new_task_title")
            .performScrollTo()
            .performTextInput(taskTitle)
        composeRule.onNodeWithTag("parent_add_task")
            .performScrollTo()
            .performClick()
        idle()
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
        // Basiszeit getrennt sichtbar: noch 10 Minuten.
        composeRule.onNodeWithText(
            "Basiszeit heute: noch 10 Minuten", substring = true
        ).assertIsDisplayed()
        // Freundliche Erinnerung höchstens einmal: wegwischen.
        if (hasText("Heute in unserer Absprache")) {
            clickExact("Später")
        }

        // Unsere Absprache: Beitrag erledigen → Feier +
        // „wartet auf Danke“ (keine Genehmigung).
        composeRule.onNodeWithText("Unsere Absprache", substring = true)
            .performScrollTo()
            .performClick()
        waitText(taskTitle)
        waitText("Unsere Beiträge")
        // Der eigene Beitrag (Kategorie „Für uns zuhause“)
        // steht nach den gewählten „Für mich“-Beiträgen.
        val doneButtons = composeRule.onAllNodesWithTag("child_task_done")
        val count = doneButtons.fetchSemanticsNodes().size
        doneButtons[count - 1].performScrollTo().performClick()
        idle()
        waitText("wartet auf Danke")
        waitText("Danke für")

        // Eltern danken (PIN-Gate dazwischen).
        composeRule.onNodeWithText("Familienbereich", substring = true)
            .performClick()
        passParentGate()
        composeRule.onNodeWithTag("parent_thank")
            .performScrollTo()
            .performClick()
        idle()
        waitText("Gerade wartet nichts auf Danke")

        // Basiszeit von Kind A bleibt 10 Minuten, Zusatzzeit
        // 0 (Default aus) – Danke ist keine Bezahlung.
        composeRule.onNodeWithText(childA)
            .performScrollTo()
            .performClick()
        idle()
        composeRule.onNodeWithText(
            "Basiszeit heute noch: 10 Minuten", substring = true
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Zusatzzeit: 0 Minuten", substring = true
        ).performScrollTo().assertIsDisplayed()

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
            "Basiszeit heute: noch 10 Minuten", substring = true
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
        idle()
        composeRule.onNodeWithText("Fertig", substring = true)
            .performClick()
        idle()
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
    }
}
