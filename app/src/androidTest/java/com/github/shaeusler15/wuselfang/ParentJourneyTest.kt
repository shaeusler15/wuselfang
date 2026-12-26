package com.github.shaeusler15.wuselfang

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.BeforeClass
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.text.AnnotatedString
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
        Thread.sleep(10)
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
                100, ignoreFrameDuration = true
            )
            Thread.sleep(20)
        }
        if (hasText(text)) return
        throw AssertionError(
            "Timeout (${timeout}ms) beim Warten auf Text: $text\n" +
                composeRule.onRoot(useUnmergedTree = true)
                    .printToString()
        )
    }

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

    private fun scrollSemantics(
        node: SemanticsNodeInteraction
    ): SemanticsNodeInteraction {
        scrollIntoView(node)
        idle()
        return node
    }

    private fun enterPin(pin: String = "1234") {
        // Per Tag: Ziffern stehen auch im Kindnamen
        // (KindA12345) und in Zeit-Texten -> mehrere Knoten.
        waitTag("pin_key_OK")
        pin.forEach { digit ->
            composeRule.onNodeWithTag("pin_key_$digit")
                .performSemanticsAction(SemanticsActions.OnClick)
        }
        composeRule.onNodeWithTag("pin_key_OK")
            .performSemanticsAction(SemanticsActions.OnClick)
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
        scrollSemantics(
            composeRule.onNodeWithText(text, substring = true)
        )
        composeRule.onNodeWithText(text, substring = true)
            .performSemanticsAction(SemanticsActions.OnClick)
        idle()
    }

    private fun clickTag(tag: String) {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline &&
            composeRule.onAllNodesWithTag(tag)
                .fetchSemanticsNodes().isEmpty()) {
            composeRule.mainClock.advanceTimeBy(
                100, ignoreFrameDuration = true
            )
            Thread.sleep(20)
        }
        if (composeRule.onAllNodesWithTag(tag)
                .fetchSemanticsNodes().isEmpty()) {
            throw AssertionError(
                "Timeout (15000ms) beim Warten auf Tag: $tag\n" +
                    composeRule.onRoot(useUnmergedTree = true)
                        .printToString()
            )
        }
        scrollSemantics(composeRule.onNodeWithTag(tag))
        composeRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        idle()
    }

    /** Fertig-Knopf per Tag statt Text (mehrdeutig). */
    private fun clickFertig() = clickTag("thumb_primary")

    /** Begrenzt auf Tag warten (eindeutig, kein Text). */
    private fun waitTag(tag: String, timeout: Long = 15_000) {
        val deadline = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < deadline &&
            !hasTag(tag)) {
            composeRule.mainClock.advanceTimeBy(
                100, ignoreFrameDuration = true
            )
            Thread.sleep(20)
        }
        if (!hasTag(tag)) {
            throw AssertionError(
                "Timeout (${timeout}ms) beim Warten auf Tag: $tag\n" +
                    composeRule.onRoot(useUnmergedTree = true)
                        .printToString()
            )
        }
    }

    /**
     * Sichtbarkeit per eindeutigem Tag pruefen. Teiltext-
     * Selektoren trafen mehrere Knoten (Beitragstitel auch
     * in Absprache-Karte, Basiszeit auch in Zusammen-
     * fassung) und checkIsDisplayed warf (CI v0.19.7).
     */
    private fun assertTagDisplayed(tag: String) {
        waitTag(tag)
        // Mittig ins Scroll-Viewport holen (nicht nur
        // Fensterkante, CI v0.19.8 Zeile 390) und die
        // Sichtbarkeits-Pruefung begrenzt wiederholen:
        // ScrollBy/Layout laufen asynchron bei einge-
        // frorener Uhr, ein einzelner Frame kann die
        // Karte noch geclippt zeigen. Assertion bleibt
        // assertIsDisplayed, nur mit Diagnose am Ende.
        repeat(5) { attempt ->
            scrollIntoView(
                composeRule.onNodeWithTag(tag), center = true
            )
            idle()
            try {
                composeRule.onNodeWithTag(tag).assertIsDisplayed()
                return
            } catch (e: AssertionError) {
                if (attempt == 4) {
                    val bounds = try {
                        composeRule.onNodeWithTag(tag)
                            .fetchSemanticsNode()?.boundsInRoot
                    } catch (ignored: AssertionError) {
                        null
                    }
                    throw AssertionError(
                        "Tag $tag nach Scrollen nicht sichtbar, " +
                            "boundsInRoot=$bounds",
                        e
                    )
                }
                idle()
            }
        }
    }

    /** Exakter Knopf-Text (Absprache-Text enthält ihn auch). */
    private fun clickExact(text: String) {
        waitText(text)
        scrollSemantics(composeRule.onNodeWithText(text))
        composeRule.onNodeWithText(text)
            .performSemanticsAction(SemanticsActions.OnClick)
        idle()
    }

    /**
     * Gemeinsame Einrichtung: Kind → Basiszeit (Default
     * 10) → 2 Beiträge wählen → Zusatzzeit-Frage →
     * Absprache-Karte → Abgemacht.
     */
    private fun setupChild(name: String) {
        composeRule.onNodeWithTag("parent_add_child")
            .also { scrollSemantics(it) }
            .performSemanticsAction(SemanticsActions.OnClick)
        idle()
        waitText("Gemeinsam einrichten")
        composeRule.onNodeWithTag("parent_new_child_name")
            .also { scrollSemantics(it) }
            .performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(name)) }
        clickExact("Weiter ›")
        waitText("Basiszeit vereinbaren")
        // Basiszeit gehört dem Kind, wird nie weggenommen.
        waitText("wird nie weggenommen")
        clickExact("Weiter ›")
        waitText("Was möchtest du übernehmen?")
        // Zwei Beiträge auswählen (erste beiden Vorlagen).
        val chips = composeRule.onAllNodesWithTag("setup_contribution")
        chips[0].also { scrollSemantics(it) }.performSemanticsAction(SemanticsActions.OnClick)
        idle()
        chips[1].also { scrollSemantics(it) }.performSemanticsAction(SemanticsActions.OnClick)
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

    private fun hasTag(tag: String): Boolean =
        composeRule.onAllNodesWithTag(tag)
            .fetchSemanticsNodes().isNotEmpty()

    /** Optionen -> Familienbereich -> PIN-Gate -> Modus an. */
    private fun openParentArea() {
        // Tab-Leiste fehlt, wenn ein frueherer Lauf den
        // Eltern-Modus an liess: App startet dann in der
        // Kinderauswahl (keine Tabs, CI v0.19.5
        // tab_settings not found). Von dort direkt ueber
        // Familienbereich-Knopf (thumb_primary) ins Gate.
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline &&
            !hasTag("tab_settings") && !hasText("Wer spielt?")) {
            composeRule.mainClock.advanceTimeBy(
                100, ignoreFrameDuration = true
            )
            Thread.sleep(20)
        }
        if (hasTag("tab_settings")) {
            clickTag("tab_settings")
            clickTag("settings_family")
        } else {
            clickTag("thumb_primary")
        }
        passParentGate()
        composeRule.onNodeWithTag("parent_mode_switch")
            .also { scrollSemantics(it) }
        if (hasText("Wuselfang spielt sich wie immer")) {
            composeRule.onNodeWithTag("parent_mode_switch")
                .performSemanticsAction(SemanticsActions.OnClick)
            idle()
        }
    }

    /** Eltern-Modus wieder aus (andere Tests unberuehrt). */
    private fun closeParentMode() {
        composeRule.onNodeWithContentDescription("Familienbereich")
            .also { scrollSemantics(it) }.performSemanticsAction(SemanticsActions.OnClick)
        idle()
        passParentGate()
        composeRule.onNodeWithTag("parent_mode_switch")
            .also { scrollSemantics(it) }.performSemanticsAction(SemanticsActions.OnClick)
        idle()
        clickFertig()
        composeRule.onNodeWithTag("main_tab_bar").assertIsDisplayed()
    }

    private fun chooseChild(name: String) {
        waitText("Wer spielt?")
        clickTag("child_pick_$name")
        // Begruessung steht nur auf dem PIN-Screen; nach
        // der PIN geht es auf Home (Name oben links +
        // Zeit-Banner), dort gibt es keinen Hallo-Text
        // (CI v0.19.7 Begruessungs-Timeout).
        waitText("Hallo $name! 👋")
        enterPin()
        waitTag("home_name")
        waitTag("time_banner")
    }

    // Reise in zwei Tests gesplittet (v0.18.3, gleiche
    // Abdeckung): ein 300-s-Test mit ~80 Schritten lief
    // im Emulator ins Timeout, zwei Haelften sind robust
    // und Fehler zeigen genauer, wo es haengt.
    @Test(timeout = 180000)
    fun elternEinrichtungBeitragUndDanke() {
        val suffix = (System.currentTimeMillis() % 100000).toString()
        val childA = "KindA$suffix"
        val taskTitle = "Testbeitrag$suffix"
        openParentArea()
        setupChild(childA)
        // Eigenen Beitrag anlegen (Zusatzzeit Default aus).
        clickTag("parent_child_chip_$childA")
        idle()
        composeRule.onNodeWithTag("parent_new_task_title")
            .also { scrollSemantics(it) }
            .performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(taskTitle)) }
        composeRule.onNodeWithTag("parent_add_task")
            .also { scrollSemantics(it) }.performSemanticsAction(SemanticsActions.OnClick)
        idle()
        assertTagDisplayed("parent_task_$taskTitle")
        clickFertig()
        chooseChild(childA)
        waitText("Basiszeit heute: noch 10 Minuten")
        assertTagDisplayed("time_banner")
        if (hasText("Heute in unserer Absprache")) {
            clickExact("Später")
        }
        // Beitrag erledigen -> Feier + wartet auf Danke.
        clickTag("open_agreement")
        waitText(taskTitle)
        waitText("Unsere Beiträge")
        val doneButtons = composeRule.onAllNodesWithTag("child_task_done")
        val count = doneButtons.fetchSemanticsNodes().size
        doneButtons[count - 1].also { scrollSemantics(it) }.performSemanticsAction(SemanticsActions.OnClick)
        idle()
        waitText("wartet auf Danke")
        waitText("Danke für")
        // Eltern danken (PIN-Gate dazwischen).
        clickTag("thumb_primary")
        passParentGate()
        composeRule.onNodeWithTag("parent_thank")
            .also { scrollSemantics(it) }.performSemanticsAction(SemanticsActions.OnClick)
        idle()
        waitText("Gerade wartet nichts auf Danke")
        // Basiszeit bleibt 10, Zusatzzeit 0: keine Bezahlung.
        clickTag("parent_child_chip_$childA")
        idle()
        waitText("Basiszeit heute noch: 10 Minuten")
        waitText("Zusatzzeit: 0 Minuten")
        assertTagDisplayed("parent_time_summary")
        clickFertig()
        // Kind war schon gewaehlt: Fertig fuehrt direkt
        // auf Home, kein Picker (Wer spielt?) mehr.
        waitTag("home_name")
        waitTag("time_banner")
        closeParentMode()
    }

    @Test(timeout = 180000)
    fun elternKindwechselNurMitPin() {
        val suffix = (System.currentTimeMillis() % 100000).toString()
        val childA = "KindA$suffix"
        val childB = "KindB$suffix"
        openParentArea()
        setupChild(childA)
        setupChild(childB)
        clickFertig()
        chooseChild(childA)
        waitText("Basiszeit heute: noch 10 Minuten")
        assertTagDisplayed("time_banner")
        if (hasText("Heute in unserer Absprache")) {
            clickExact("Später")
        }
        clickTag("switch_child")
        waitText("Kind wechseln 🐾")
        clickTag("child_pick_$childB")
        waitText("Hallo $childB! 👋")
        enterPin()
        waitTag("home_name")
        waitTag("time_banner")
        closeParentMode()
    }
}
