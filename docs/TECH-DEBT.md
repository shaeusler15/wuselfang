# Tech Debt / Refactoring-Notizen

Stand: v0.7.1 (2026-12-23). Audit auf Simons Wunsch („prüfe, ob
noch weitere Tests benötigt werden und ob App/Code noch
Refactoring brauchen“).

## In v0.7.1 gemacht

- Input-Auswahl (Joystick schlägt Feld-Touch) war an vier Stellen
  in der UI dupliziert → `preferredInput()` in `core/Controls.kt`,
  mit Test.
- Neue Steuerungs-Logik (Totzone, Kurve, Empfindlichkeit,
  Wisch-Erkennung, Einstellung) als reine Funktionen in
  `core/Controls.kt` mit `ControlsTest`.
- Responsive-Logik als reine Funktionen in `core/Responsive.kt`
  mit `ResponsiveTest` (Breakpoints compact < 600 dp,
  medium 600–839 dp, expanded ≥ 840 dp; zwei Spalten ab 720 dp).

## Bewusst aufgeschoben (keine große Umschreibung in v0.7.1)

- **Große UI-Dateien aufteilen:** `ui/GameScreen.kt` (~2.100
  Zeilen: Training, Arena-Canvas, Effekte, Podium),
  `ui/ParentModeScreens.kt` (~1.400), `ui/LobbyScreens.kt`
  (~1.200), `ui/ProfileScreen.kt` (~1.000). Sinnvoller Schnitt:
  Arena-Rendering und Effekt-Animationen aus `GameScreen.kt` in
  eigene Dateien, Eltern-Bereich nach Auswahl/Aufgaben/Verwaltung
  trennen. Verhaltensneutral, aber viele Berührungspunkte –
  eigene Version mit Geräte-Test danach.
- **Compose-UI-Tests:** Aktuell nur Unit-Tests für Logik
  (core/net). Layouts (Foldable/Querformat) und Gesten
  (Floating Joystick) sind nur rechnerisch bzw. per Logik-Tests
  geprüft, nicht per Screenshot-/UI-Test. Lohnt sich, sobald
  sich die Layouts stabilisiert haben.
- **Multiplayer auf echten Geräten:** NSD-Discovery und
  Zwei-Handy-Spiel bleiben ungeprüft (Simon hat kein zweites
  Handy); TCP-Integrationstests decken das Protokoll ab.

## Testlage

Kritische Logik ist gut abgedeckt: Modus-Regeln, Modifier-
Interaktionen, Protokoll-Randfälle und alte Formate,
Eltern-Timer/PIN/Codec-Migration, Bots, Persistenz-Fallbacks.
Neue Tests nur für echte Lücken ergänzen, keine Test-Inflation
für Trivialitäten.
