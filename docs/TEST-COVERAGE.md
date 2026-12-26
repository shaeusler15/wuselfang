# Test-Abdeckung (v0.10.0 Pipeline, v0.12.0 komplett)

Jede Funktion → welche Testart sie abdeckt. Grundsatz: Keine
Doppelung – was Unit-Tests schon beweisen, wird im Emulator
nicht nochmal geprüft; Emulator-Tests sind komplette
Nutzer-Reisen durch die echte App.

| Funktion | Unit | UI/Screenshot | Emulator-Reise |
|---|---|---|---|
| Modi (Klassisch/Infektion/Versteinern/Kronenklau/Bombenfangen/Party) | ✅ ModeTest, Sprint4Test, CombinationTest (alle Modi × alle 32 Extra-Kombis) | – | ✅ Alle 5 Modi bis Podium (ModeJourneyTest, kurze Runden) + Training |
| Extras (Schrumpfen/Freimal/Hindernisse/Power-ups/Naschen) | ✅ ModifierTest, SnackCameraTest, CombinationTest | Arena-Screenshots mit Naschen | – |
| Naschen: Spawn/Punkte/Item klauen/Bots/Balance | ✅ SnackCameraTest inkl. 3-Seed-Simulation | Arena-Screenshots (Item-Träger, gefallenes Item) | – |
| 3D-Steuerung Ruhig/Fest/Frei/Zwei Daumen + Persönlichkeiten (v0.15, Korrektur 2026-12-25) | ✅ Dämpfung/Totzone/Dreh-Limit, bildschirmrelative Eingabe, Persönlichkeit/Sprüche, Aussehen-Invarianz bei Persönlichkeitswechsel (alle Gestalt-Kombis, Bounds/Fit/Draht), Migration alter Tier-Charaktere (Name/Ordinal/Presence/Kinder-Codec), Protokoll alt/neu | Persönlichkeiten (gleiche Gestalt) + 3D-Modi Screenshots, Home im Raum | Zwei-Daumen-Gefühl, Streicheln/Drehen auf echtem Gerät |
| Kamera Totale/Nah dran/Schräg (+3D ab v0.11) | ✅ Transformation, Glättung, Minimap, Rand-Pfeile, Tilt-Projektion | Arena-Screenshots alle Kameras × 4 Größen | Kamera-Knopf im Spiel, Einstellung persistiert nach Neustart |
| Tab-Navigation (Home/Album/Figur/Einstellungen, Wischen) | ✅ TabLogic (Reihenfolge/Wischen) | Home-Screenshots 4 Größen | Tabs antippen + Wischen |
| Figur-Editor, Zufalls-Wusel, Fang-Effekte | ✅ FigureBoundsTest, RandomWuselTest, CatchParticlesTest | – | Figur-Tab öffnen |
| Stickeralbum/Tagesüberraschung/Familien-Woche | ✅ KidsTest, Nasch-Sticker in SnackCameraTest | – | Album-Tab öffnen |
| Eltern-Modus V2 Familienabsprache (Basiszeit/Zusatzzeit, Beiträge/Danke, Absprache, Erinnerung/Review, Migration V1→V2, PIN) | ✅ ParentModeTest (58 Tests: Invarianten, Verbrauchsreihenfolge, Deckel, pending ab morgen, Migration-Fixture, Codec V2) | – | ✅ Komplette Reise: PIN, 2 Kinder gemeinsam einrichten (Basis/Beiträge/Zusatzzeit-Frage/Absprache), Beitrag erledigen → wartet auf Danke → Eltern danken, Basis unverändert, Kindwechsel mit PIN (ParentJourneyTest) |
| LAN-Protokoll (alt/neu, Modifier, Naschen) | ✅ ProtocolTest, ModifierProtocolTest, SnackProtocolTest | – | Lobby erstellen/verlassen |
| LAN-Multiplayer (TCP, Join, Späteinsteiger, Party, Moduswechsel in Lobby, Reconnect nach Abbruch) | ✅ MultiplayerIntegrationTest, ModifierIntegrationTest | – | Lücke: echtes WLAN mit 2 Geräten (manuell) |
| Bots (Stärke, Verhalten, Naschen) | ✅ BotSkillTest, SnackCameraTest | – | Training mit Bots |
| Sounds/Haptik/Musik-Definitionen | ✅ SoundTest | – | – |
| Steuerung (Floating/Fixed Joystick, Dash) | ✅ ControlsTest | – | – |
| Responsive Layout (Handy/quer/Foldable/OPA: klein + große Schrift) | ✅ ResponsiveTest | ✅ Screenshots Außendisplay/Handy/quer/aufgeklappt + Home 320×560 fontScale 1,35 | Drehen = Activity-Recreate in Persistenz-Reise |
| Einstellungen/Persistenz | ✅ ProfileStoreTest | – | Kamera-Einstellung nach Neustart |
| Hintergründe + Kinderzimmer-Panorama + Parallax + Transparenz | ✅ BackgroundTest (8 Tests: Raum je Tab, Parallax 0,75 inkl. Zwischenstände, Crop je Tab/Format, Kontrast ≥ 4,5 über dunkelstem/hellstem Panorama-Pixel) | ✅ Raum-Screenshots alle 4 Tabs + Parallax-Übergänge/Zwischenstände + Home 4 Größen + OPA + Optionen quer/Foldable/OPA | – (echtes Wisch-Gefühl manuell, siehe docs/V0.17.0-TESTLISTE.md) |
| Multiplayer-Audit v0.14.0 (alle Modi, Abgang/Reconnect, Caps, Zeilenlimit) | ✅ AuditV014Test + RoleInvariantTest + MultiplayerIntegrationTest | – | Echtes WLAN manuell |
| Live-Rang, Rundendauer | ✅ LiveRankTest, RoundTimeTest | – | – |
| Update-Hinweis (GitHub-Check, Drosselung, Eltern-Gate) | ✅ UpdateCheckTest (Vergleich/Parsing/1×Tag/Gate) | ✅ Home-Karten-Screenshots 4 Größen | – (Netz im Emulator nicht ehrlich prüfbar) |
| Online-Wusel Presence + NPCs (v0.16) | ✅ PresenceTest (Protokoll fremd/kaputt/eigene ID/Timeout/BYE/Deckel), OnlineWuselTest (deterministisch Seed, alle Aktionen, Bodenband, Jagen/Paar), PresenceIntegrationTest (2 Instanzen echtes UDP Loopback) | ✅ Home mit Fake-Online-Wuseln 4 Größen + OPA inkl. „+n“ | Lücke: Broadcast im echten WLAN mit 2 Geräten (manuell) |
| Sitzungs-Abschluss-Karte Home | ✅ SessionSummaryTest (nur nach Pause, einmalig, Persistenz) | ✅ Home-Karten-Screenshots 4 Größen | – |

## Wo läuft was?

- **Unit-Tests** (`app/src/test`): bei jedem Push/PR in
  GitHub Actions (`build`-Job), schlank (~1–2 Min).
- **Emulator-Tests** (`app/src/androidTest`): Journeys +
  Screenshots, nur bei Release (Tag/Version) oder manuell
  per Workflow-Input `run_emulator` (`emulator`-Job,
  API 34, Pixel 6). Screenshots als Artefakt
  `wuselfang-screenshots` (14 Tage). Repo ist public,
  Actions sind kostenlos; Laufzeit bleibt trotzdem schlank,
  weil der Emulator nicht bei jedem Push startet.

## Bekannte Lücken (ehrlich)

- (Geschlossen in v0.12.0: Eltern-Modus-Reise und alle
  Modi bis Podium sind jetzt Emulator-Journeys.)
- Echtes WLAN-Multiplayer mit zwei Geräten (NSD-Discovery)
  bleibt manueller Test – kein Emulator kann das ehrlich
  abbilden. Gleiches gilt für den Presence-Broadcast der
  Online-Wusel (v0.16.0): UDP-Loopback beweist Format und
  Buchführung, aber nicht, ob ein Router/Gäste-WLAN den
  Broadcast durchlässt.
- Screenshots sind Anschauungs-Artefakte, kein Pixel-
  Vergleich (Golden Files wären fragil bei Emoji-Fonts).
