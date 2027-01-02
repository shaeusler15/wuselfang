# Changelog

Alle nennenswerten Änderungen an Wuselfang. Format angelehnt an
[Keep a Changelog](https://keepachangelog.com/de/1.1.0/).
Ältere Versionen stehen in den
[GitHub Releases](https://github.com/shaeusler15/wuselfang/releases)
und in `docs/SPEC.md`.

## [0.25.2] – 2027-01-02

### Added

- Cute run between Home and Wusel tabs: a duplicate
  Wusel dashes across with fast alternating feet,
  ghost copies, dust puffs and a landing squash with
  sparkles, then takes its place (tap and swipe,
  both directions; core/WuselRunLogic in Tabs.kt,
  ui/WuselRun.kt).
- Wide screens (foldable opened, width >= 600dp and
  height >= 480dp) show two tab pages instead of
  four: Home + Wusel side by side, one swipe to
  Album + Optionen. Narrow and landscape-phone
  layouts unchanged; easy to revert.
- Winter-morning window life is now clearly visible
  and photographic: chimney smoke wisps, twinkling
  village windows, drifting mist, snow sparkles,
  stronger cloud-light and bird movement.
- Children's-room window outside in the same cute
  style as the room: tiny houses with glowing
  windows and smoke, picket fence, flowers.
- Tapping the window cycles day part
  (dawn/day/dusk/night) and season-typical weather
  for the session, with a small label; taps are
  observed in the initial pass and never consumed,
  so buttons/scrolling keep working.

## [0.25.1] – 2027-01-02

### Added

- Event rooms "Ostern" (Easter) and "Weihnachten"
  (Christmas): final panoramas like the children's
  room with the four tab areas integrated in the
  picture (Home, Wusel mirror/wardrobe, Album
  shelf, Optionen workshop/tools) and a large
  centre window; the canvas area overlay was
  removed. Window life stays photographic and
  subtle over the painted outside (glass, weather,
  distant soft birds, cloud-light drift, warm
  light breathing), never a cartoon repaint.
  75% parallax, cards stay 55/96.
- Manually selectable all year in options; with
  "Event-Räume automatisch" (default on, opt-out
  toggle) they switch on in season (Easter two
  weeks before Easter Sunday to Easter Monday,
  Christmas 1-26 Dec, same windows as decoration)
  and the stored manual choice returns afterwards.
- Binary WebP assets (2048x960, q78) must be
  uploaded via GitHub web UI before snapshot push
  (wuselfang-v0.25.1-browser-upload/README.md).

## [0.25.0] – 2027-01-02

### Added

- New room background "Wintermorgen" (winter
  morning), based on Simon's New Year picture: cozy
  room with a big window, snowy village at sunrise,
  three Wusel and a blue tit on the sill. The
  greeting text at the bottom of the original was
  cropped away for the background asset
  (1792x1050 WebP, docs/ASSETS.md). Tabs pan across
  the picture with the same 75% parallax as the
  children's panorama; seasonal weather particles
  and the glass pane (reflections, condensation,
  frost, raindrops) are drawn over the painted
  window without repainting the outside. Cards stay
  at the usual 55/96 opacity. Tenth room variant,
  selectable in options with preview; stored choice
  migrates like the others. The WebP is a binary
  asset and must be uploaded via the GitHub web UI
  before the snapshot push (see
  wuselfang-v0.25.0-browser-upload/README.md).

## [0.24.6] – 2026-12-31

### Fixed

- Toolchain step 5 combined into this patch fix:
  v0.24.5 CI failed because activity-compose
  1.13.1 is built against the Compose 1.13
  generation, while the old Compose BOM
  2024.12.01 shipped an older foundation whose
  FlowRow binary signature no longer matched
  (emulator NoSuchMethodError), and the new
  activity lint rejected casting LocalContext to
  an activity. Fix properly instead of reverting
  activity-compose: Compose BOM
  2024.12.01 -> 2026.12.00, compileSdkMinor 1
  (Compose 1.13 requires compiling against SDK
  37.1; targetSdk stays 35), and GameScreen/MainActivity
  now use LocalActivity. Patch only, no visible app
  change.

## [0.24.5] – 2026-12-31

### Changed

- Toolchain step 4 of the major chain (see
  `docs/TOOLCHAIN.md`), patch only, no visible app
  change: activity-compose 1.9.3 -> 1.13.1.
  compileSdk stays 37, targetSdk stays 35, other
  libraries unchanged. Next step: Compose BOM
  2026.12.00 + compileSdkMinor 1, as its own patch.

## [0.24.4] – 2026-12-31

### Changed

- Toolchain step 3 of the major chain (see
  `docs/TOOLCHAIN.md`), patch only, no visible app
  change: compileSdk 36 -> 37 and core-ktx
  1.17.0 -> 1.20.0 (core-ktx 1.20 needs compileSdk
  37 and AGP 9.1+, both in place after step 2).
  targetSdk stays 35 until its own behaviour review.
  Next step: activity-compose 1.13.1, as its own patch.

## [0.24.3] – 2026-12-31

### Changed

- Toolchain step 2 of the major chain (see
  `docs/TOOLCHAIN.md`), patch only, no visible app
  change: AGP 8.13.2 -> 9.5.3 and Gradle wrapper
  9.5.1 -> 9.6.0 (AGP 9.5 needs Gradle 9.6.0+).
  AGP 9 built-in Kotlin: `org.jetbrains.kotlin.android`
  removed from root and app build files; the Compose
  compiler plugin 2.5.0 stays and aligns the Kotlin
  Gradle plugin to 2.5.0 (AGP 9.0-9.5 would otherwise
  default to KGP 2.2.10). No kapt in this project,
  `kotlin { compilerOptions }` already had the new
  shape. compileSdk stays 36, targetSdk stays 35,
  libraries unchanged. Next step: compileSdk 37 +
  core-ktx 1.20.0, as its own patch.

## [0.24.2] – 2026-12-31

### Changed

- Toolchain step 1 of the major chain (see
  `docs/TOOLCHAIN.md`), patch only, no visible app
  change: Gradle wrapper 8.14.9 -> 9.5.1. AGP stays
  8.13.2 (it breaks on Gradle 9.6+, which removed an
  internal API it uses, so 9.5.1 is the highest safe
  Gradle for now), Kotlin stays 2.5.0 (fully
  compatible with Gradle 8.14-9.8.1), compileSdk
  stays 36, targetSdk stays 35, libraries unchanged.
  Next step: AGP 9.5.3 + Gradle 9.6.0 with built-in
  Kotlin, as its own patch.

## [0.24.1] – 2026-12-30

### Changed

- Pipeline fix only, no visible app change. Every
  GitHub Action is pinned to a full commit SHA with a
  version comment (Dependabot keeps the pins current);
  `upload-sarif` moved from v3 to the same v4.39.7 as
  CodeQL init/analyze. Gradle updated 8.14.3 -> 8.14.9
  (latest patch of the 8.14 line: AGP 8.13.2 breaks on
  Gradle 9.6+, Kotlin 2.5.0 supports 8.14-9.8.1, and
  JaCoCo stays on the proven default; Gradle 9 needs
  the AGP 9 major step first). New `verifyCoreCoverage`
  gate: unit-test line coverage of `core/` must stay
  at or above 60%, the actual value is printed in CI.
  Gradle wrapper bootstrapped by a one-time manual
  workflow job (the wrapper JAR is binary and cannot
  travel through the text snapshot push), then every
  job builds via `./gradlew` with wrapper validation.

## [0.24.0] – 2026-12-30

### Added

- In-app release log ("Was ist neu?") in the options:
  every version with date, title and readable highlights,
  newest first and open, older versions expandable.
- Room variants for target groups replace the landscape
  backgrounds: children's room (panorama), teen room for
  boys, teen room for girls, living room for adults,
  grandparents, gamer room, nature room, baby room and
  cool & neutral. Each room has a window with the
  seasonal atmosphere. Stored landscape choices migrate
  to the closest room (sunset to living room, mountains
  to cool & neutral, desert to grandparents, meadow to
  nature room, rooms to children's room).

### Changed

- The seasonal window is now a real glass pane instead
  of a flat picture: diagonal reflections, specular
  streak, inner edge shadow, frame with depth and a
  brass handle, sill with shadow and snow in winter,
  warm light spilling into the room, condensation with
  droplets and a wiped arc in the cold, frost ferns in
  winter, raindrops with runnels on the glass while it
  rains, and the warm room mirrored in the pane after
  dark. Outside is layered and cuter: distant hills,
  shaded clouds, sun rays, moon craters, a tree with
  layered foliage, blossom/apples/golden leaves/snow
  caps by season, and birds with crest, feather arcs,
  eye sparkle, feet and shadow.

## [0.23.0] – 2026-12-30

### Added

- Seasonal atmosphere in the children's room: the
  window now shows simulated weather for the season
  and time of day (snow in winter, rain in autumn,
  sun in summer, moon and stars at night, dawn and
  dusk glow), cute birds visit in spring and summer,
  falling leaves in autumn and blossom petals in
  spring. At Christmas (1–26 Dec) string lights, a
  wreath and gifts appear; around Easter an egg
  garland, painted eggs and a little bunny. No
  internet or weather service - the weather is a
  gentle simulation from the calendar day. Respects
  reduced motion and animations off (calm still
  picture).

## [0.22.0] – 2026-12-29

### Added

- Host can choose who starts with the special role in
  the lobby: random (as before), any joined player, or
  any bot. Applies to every mode – catcher in Classic,
  first infected in Infection, freezer in Freeze, crown
  carrier in Crown, bomb carrier in Bomb – and to every
  Party-Mix round until changed in the lobby. With
  several catchers (7+ players) the chosen player is
  one of them, the rest are drawn randomly. Clients see
  the choice in their lobby; a chosen player who leaves
  (or a bot that is removed) falls back to random.

## [0.21.5] – 2026-12-29

### Fixed

- Compile error in `JourneyTest`: `cameraDescription()`
  called `getOrNull` on `SemanticsConfiguration`, which
  does not exist in this Compose version. It now guards
  with `in` and then `get`, as the existing `ScrollBy`
  lookups in the same file already do. Includes all
  0.21.4 changes below.

## [0.21.4] – 2026-12-29

### Fixed

- Camera button next to the close button now cycles
  reliably and endlessly through all camera modes
  (total, close, 3D, total, ...). Entering 3D used to
  insert the 3D-control button between camera and close,
  shifting the camera button left by one button width;
  repeated taps on the same spot then hit the 3D-control
  button instead, so the camera seemed stuck in 3D. The
  3D-control button now sits at the far left of the
  header, and the header row is top-aligned, so camera
  and close keep a fixed position in every mode.

## [0.21.3] – 2026-12-29

### Fixed

- Corrected the arena-form protocol test expectation:
  start and snapshot now explicitly use
  `baseFieldRadius = 55.0`, matching the value decoded
  from the wire instead of relying on the `0.0` default
  (snapshot decoding falls back to the current field
  radius when no positive base radius is sent).

## [0.21.2] – 2026-12-29

### Fixed

- Compile error in `Game.kt`: the special-treat spawn
  passed `arenaForm` positionally into
  `SnackLogic.randomSnackPosition`, where it landed in
  the `clusterCenter: Vec2?` parameter. Now passed as
  the named `arenaForm` argument, so treats spawn inside
  the selected arena shape.

## [0.21.1] – 2026-12-29

### Fixed

- Synced the local build configuration with the merged
  toolchain update (PR #6) so pushing this version does
  not downgrade it again: Android Gradle Plugin 8.13.2,
  Kotlin/Compose plugin 2.5.0, core-ktx 1.17.0,
  compileSdk 36 (targetSdk stays 35), Gradle 8.14.3 in
  CI. Migrated `jvmTarget` from the deprecated
  `kotlinOptions` block to the typed
  `kotlin.compilerOptions` DSL. Includes all 0.21.0
  changes below.

## [0.21.0] – 2026-12-29

### Behoben

- Schließen-Knopf (✕) im Spiel funktioniert wieder: Die
  Kopfzeile lag im Hochformat unter der
  Floating-Joystick-Ebene, die den Tipp abfing, bevor der
  Knopf klicken konnte. Kopfzeile liegt jetzt wie im
  Querformat über der Steuer-Ebene; die Journey-Testreise
  tippt den Knopf jetzt echt per Touch statt per
  Semantics-Klick (der den Fehler verdeckt hatte).
- Joystick-Empfindlichkeit: Am sichtbaren Joystick-Rand
  gibt es jetzt bei jeder Empfindlichkeit volle
  Geschwindigkeit. Vorher wurde die Auslenkung mit der
  Empfindlichkeit multipliziert, bei niedriger
  Empfindlichkeit waren am Rand nur ca. 44 % Tempo
  erreichbar. Empfindlichkeit ändert jetzt nur noch
  Kurve/Reichweite (hoch = Vollgas vor dem Rand,
  niedrig = feiner in der Mitte, Vollgas am Rand),
  nie die Höchstgeschwindigkeit.

### Hinzugefügt

- Arena-Form wählbar in den Spiel-Einstellungen und in
  der Host-Lobby: Eckig ▭ (wie jetzt, füllt den
  Bildschirm) oder Rund ⭕ (wie früher, ein Kreis).
  Auswahl bleibt gespeichert, der Host gibt sie an alle
  Mitspieler weiter (Lobby, Start, Snapshot; alte
  Versionen sehen weiter eckig). Simulation, Platzierung
  (Insel/Hindernisse/Power-ups/Naschen), Bots, Kameras
  (Totale/Nah dran/3D), Schrumpf-Rand und Minimap
  folgen der gewählten Form.

## [0.20.0] – 2026-12-26

### Hinzugefügt

- QA-Quick-Wins (Simons Auswahl): Hilfe-Seite in den
  Optionen (drei Bildschritte Gleiches WLAN –
  Erstellen – Beitreten, Hotspot, Gäste-WLAN, „kein
  Spiel gefunden“) und Datenschutz-Seite (lokal,
  WLAN-Broadcast, Update-Check, Backup,
  Berechtigungen, Daten löschen).
- Modus-Bildkarten vor Rundenstart: großes Bild-Emoji,
  ein Kindersatz und volle Regel-Erklärung in der
  Modus-Auswahl (Lobby + Spiel-Einstellungen).
- Doppelte Namen werden sichtbar markiert („Leo“,
  „Leo 2“, …) in Lobby und Podium/Gesamtrangliste.
- Namensfilter lokal: Steuerzeichen/Zeilenumbrüche
  raus, offensichtliche Beleidigungen (auch mit
  Trennern/Leetspeak) werden durch „Wusel“ ersetzt –
  beim Speichern, in der Presence und hostseitig für
  alle Clients.
- Live-Rang ausblendbar (Optionen → Barrierefreiheit,
  Standard an wie bisher, Punkteformel unverändert).
- Weniger-Bewegung-Schalter (Standard aus): Partikel,
  Konfetti, Blinken und Hintergrund-Animation ruhen;
  System-Animationsskala gilt weiter.
- Größere Spiel-Icons: Rang-/Modus-/Ping-Pillen,
  Rollen-Hinweis, Kamera-/Abbrechen-Knöpfe (52 dp)
  und Flitz-Knopf.
- TalkBack-Ansagen im Spiel (Training + LAN): Rolle,
  Fang/Befreiung, Bombe, 30/10 s Restzeit, Rundenstart
  mit Modus und Rundenende mit Platz, als Live-Region.
- F-Droid-Metadaten vorbereitet
  (`fastlane/metadata/android/`, de-DE/en-US, Icon,
  Changelog 66; Screenshots noch offen, siehe
  `docs/FDROID.md`), Geräte-Testmatrix
  (`docs/GERAETE-TESTMATRIX.md`) und PR-Ablauf mit
  Entscheidung zu Dependabot-PR #1/#2
  (`docs/PULL-REQUESTS.md`: beide nicht mergen,
  schließen – #1 ist in der neuen Pipeline enthalten,
  #2 wird einzeln von Hand gemacht).

## [0.19.11] – 2026-12-26

### Behoben

- Emulator-Tests v0.19.10 (1 Eltern-Reise rot,
  `parent_task_<Titel>` boundsInRoot=0,0,0,0): Keine
  LazyColumn/Virtualisierung im Elternbereich
  (`CenteredScrollColumn` = Column + verticalScroll,
  alles komponiert), der Tag-Knoten an der Card war
  aber nicht platziert und meldete Rect.Zero. Der
  Scroll-Helper rechnete daraus centerY=0, scrollte
  falsch nach oben und gab auf. Jetzt sitzt der Tag
  an der inneren Spalte der Beitragskarte (immer
  echtes Layout), und der Helper (Eltern- + Journey-
  Test) behandelt Zero-Bounds gesondert: Layout per
  Frame abwarten, blind nach unten scrollen, erst
  dann zentrieren. Assertion unverändert.

## [0.19.10] – 2026-12-26

### Behoben

- Multiplayer-Tests (CI v0.19.9: 413 Tests, 2 rot,
  Reconnect in Lobby + Party-Mix, Figur auf Pos. 0,0):
  Die Wartebedingungen „Lobby/Runde läuft + Spielerzahl“
  waren schon vor dem Verbindungsabbruch wahr, die Tests
  liefen also mitten im Reconnect weiter – Lobby-Start
  wurde verweigert (Host allein, Bots 0), Party-Input
  ging an die tote Verbindung. Jetzt warten alle drei
  Reconnect-Tests deterministisch auf die neue
  Verbindungs-ID des Hosts (`ownId != oldId`) plus
  eigenen Eintrag in Spielerliste/Snapshot. Spiel-
  verhalten unverändert, nur Test-Code.

## [0.19.9] – 2026-12-26

### Behoben

- Emulator-Tests v0.19.8 (20 Tests, 1 rot, Eltern-Reise
  `assertTagDisplayed` Zeile 390, neue Beitragskarte):
  Der Scroll-Helper stoppte, sobald die Kartenmitte
  irgendwo im Fenster lag, und gab nach einem Schritt
  ohne Bewegung auf – die hohe Karte lag dann noch
  unterhalb des Scroll-Viewports (Daumenleiste/
  Tastatur), geclippt und nicht „displayed“. Helper
  (Eltern- und Journey-Test) nutzt jetzt die Bounds
  des Scroll-Vorfahren als Viewport, holt das Ziel
  ganz bzw. mittig hinein, begrenzt Schritte auf
  3/4 Viewport und gibt erst nach 5 Schritten ohne
  Bewegung auf. `assertTagDisplayed` scrollt zentriert
  und wiederholt die Prüfung begrenzt (Assertion
  unverändert, mit Bounds-Diagnose). Spielverhalten
  unverändert, nur Test-Code.

## [0.19.8] – 2026-12-26

### Behoben

- Emulator-Tests v0.19.7 (2 Eltern-Reisen rot):
  Teiltext-Selektoren trafen mehrere Knoten
  (Beitragstitel auch in der Absprache-Karte,
  Basiszeit auch in der Zusammenfassung, PIN-Ziffern
  auch im Kindnamen), `checkIsDisplayed` warf.
  Jetzt eindeutige Tags (`parent_task_<Titel>`,
  `time_banner`, `parent_time_summary`, `pin_key_*`,
  `open_agreement`, `switch_child`).
- Begrüßungs-Timeout: „Hallo <Kind>! 👋“ steht nur
  auf dem PIN-Screen, nach der PIN geht es auf Home.
  Test wartet dort auf `home_name`/`time_banner`;
  nach dem Danke führt „Fertig“ direkt auf Home
  (kein Picker mehr). Spielverhalten unverändert,
  nur Test-Tags in der UI.

## [0.19.7] – 2026-12-26

### Behoben

- Unit-Test „Alle Modifier mit allen Modi Bot
  Simulation bleibt gueltig“ (CI v0.19.6: 413 Tests,
  1 rot, lokal reproduziert): Die Bomben-Zündschnur
  lief ungesät (`BombMode` mit `Random.Default`),
  entschied zufällig über Explosion/Punkte und damit
  über den Letzten-Cheat. Wurde Mini vergeben, klemmt
  die Figur mit halbem Radius an den Arena-Rand, der
  Test forderte aber den vollen Radius. Modus jetzt
  mit Seed erzeugbar (`create(random)`), Test seedet
  die Zündschnur und prüft den Randabstand mit der
  echten Figurengröße. Spielverhalten unverändert.

## [0.19.6] – 2026-12-26

### Behoben

- Emulator-Tests v0.19.5 (20 Tests, 2 rot): Eltern-Reise
  fand KindA… als 2 Knoten (Chip + Namensfeld). Kinder
  jetzt per eindeutigem Tag (`parent_child_chip_<Name>`,
  `child_pick_<Name>`), Namensfeld eigener Tag.
- `tab_settings` nicht gefunden: Tab-Tag saß innen und
  konnte im gemergten Semantics-Knoten untergehen, jetzt
  außen mit mergeDescendants. Zusätzlich starten
  Journey/Eltern robust aus der Kinderauswahl, falls ein
  Lauf den Eltern-Modus an ließ (dann gibt es keine
  Tab-Leiste).

## [0.19.5] – 2026-12-26

### Behoben

- Emulator-Tests v0.19.4 (4 rot): Journey-Klick auf
  `create_game_button` fand kein OnClick, weil der
  Test-Tag auf der äußeren WarmButton-Box saß, klickbar
  aber nur die innere war. Klickbar ist jetzt die äußere
  Box (Rolle Button), Tag und OnClick auf demselben
  Knoten, TalkBack sieht einen echten Button.
- Eltern-Reise hing 2x im 180-s-Timeout in
  `openParentArea`/`clickTag`/`scrollSemantics`:
  `performScrollTo()` wartet auf Scroll-Animation/Idle,
  bei eingefrorener Test-Uhr kommt die nie. Scrollen
  jetzt begrenzt (max. 16 Schritte) per
  ScrollBy-Semantics-Aktion auf dem nächsten
  Scroll-Vorfahren, Uhr wird dazwischen gepumpt,
  kein Hängen mehr möglich.

## [0.19.4] – 2026-12-26

### Behoben

- Unit-Test „Client-Bewegung wird vom Host simuliert“
  (CI v0.19.3: 413 Tests, 1 rot, Start 0,0, zuletzt
  0,0): Der Fänger spawnt in der Arena-Mitte, der
  Test-Helfer berechnete die Laufrichtung aber bei
  jedem Snapshot neu zur Mitte – nach dem Loslaufen
  nach Osten zeigte sie zurück nach Westen, die Figur
  pendelte um den Start. Richtung wird jetzt einmal
  aus der Startposition festgelegt (Mitte = Osten)
  und beibehalten, Schwelle unverändert. Nur Test,
  Spielverhalten unverändert.

## [0.19.3] – 2026-12-26

### Behoben

- Emulator-Tests kompilierten nicht (v0.19.2):
  `SemanticsActions.ScrollTo` existiert in Compose
  nicht. Journey-/Eltern-Reisen nutzen jetzt das
  offizielle `performScrollTo()` aus ui-test (scrollt
  den nächsten Scroll-Parent per ScrollBy-Aktion).
- Workflow: Ergebnis-Check des Instrument-Logs
  robuster (leeres Log, FAILURES/Absturz werden
  erkannt, OK-Zeile mit Testzahl), Log als Artefakt.

## [0.19.2] – 2026-12-26

### Behoben

- Emulator-Tests v0.19.1 (20 Tests, 4 rot, Namen im
  Browser unzuverlässig), alle vier Klassen geprüft,
  ohne Assertions zu schwächen: `performScrollTo()`
  und Touch-/Klick-Injektion warten auf Idle bzw.
  Scroll-Animationen, die bei eingefrorener Test-Uhr
  nie fertig werden – Scrollen jetzt als
  Semantics-Aktion mit begrenztem Pumpen, Tab-Klick
  im Screenshot-Test als Semantics-Aktion, Wisch-Test
  mit kurz laufender Uhr. Screenshot-Tests haben
  jetzt benannte 90-s-Timeouts und speichern halb
  skaliert (PNG-Kompression war der teuerste Teil),
  Speicherfehler benannt. Modus-Reise Zeitraffer
  12→30, benannter 10-s-Timeout pro Modus.
  Eltern-Tag-Warten benannt mit Semantics-Baum.

## [0.19.1] – 2026-12-26

### Behoben

- Emulator-Tests v0.19.0 (11 Min, rot), ohne
  Assertions zu schwächen: Animations-Aus fehlte
  in Screenshot-/Modus-Tests (reihenfolge-abhängig
  Endlos-Animationen, Compose nie idle) und das
  Shell-Kommando wurde per sofortigem close()
  ggf. abgebrochen – jetzt gemeinsame Vorbereitung
  aller vier Klassen, Kommando bis EOF gelesen und
  Wert verifiziert. Modus-Reise wartete per
  waitUntil/runOnIdle auf Idle gegen die Spiel-
  Frame-Schleife – jetzt eingefrorene Uhr mit
  Frame-Pumpen und Zeitraffer 12 (~16 Frames pro
  Modus statt Echtzeit). Journey-Settle 50→350 ms
  als ein Frame-Sprung (Tab-/Pager-Animationen
  fertig, gleiche Frame-Kosten). Konfetti und
  Rang-Puls respektieren System-Animationen aus.

## [0.19.0] – 2026-12-26

### Behoben

- Emulator-Tests v0.18.9 (20 Tests, 4 rot: Bot-Reise
  zurück auf Home, Modus-Reise Podium 45 s, beide
  Eltern-Reisen 180 s), ohne Assertions zu schwächen:
  Ursachen waren Endlos-Animationen/Frame-Schleifen
  (Compose wird nie idle, Touch-Klicks blockieren),
  dt-Kappe 50 ms pro Frame (9 s Spielzeit dauerten
  auf langsamem Emulator über 45 s) und Podium nach
  45 Frames statt Zeit. Journeys schalten System-
  Animationen vor Activity-Start ab und klicken per
  Semantics-Aktion; Modus-Reise nutzt Zeitraffer
  (GameScreen `timeScale`, Standard Echtzeit,
  Physik in Subschritten ≤ 50 ms); Podium erscheint
  nach 0,75 s Echtzeit. Settle-Pumpen kürzer.

## [0.18.9] – 2026-12-26

### Behoben

- Emulator-Tests nach v0.18.8 (Build/Release grün,
  Emulator rot, 11m58): Journeys robust gegen
  persistierte Zustände und Animationen, ohne
  Assertions zu schwächen. Bot-Reise nimmt Bots
  dazu, wenn die gespeicherte Bot-Anzahl 0 ist
  (Start sonst deaktiviert). Klicks warten per
  Pump-Schleife auf ihr Ziel und scrollen mit
  Retry; Kamera-Chips, Familienbereich und
  Daumenleisten-Knöpfe (Start/Verlassen/Fertig)
  haben stabile Test-Tags statt mehrdeutiger
  Texte („Fertig“, „Nah dran“ im Untertitel).
  Wisch-Test wischt jetzt auf dem Pager statt
  der gestenlosen Tab-Leiste. Modus-Reise wartet
  auf den Podium-Knopf statt `waitForIdle`
  (Endlos-Konfetti wird nie idle). Screenshot-
  Settles als Ein-Frame-Sprünge statt hunderter
  Panorama-Frames. Spielverhalten unverändert
  (nur Test-Tags).

## [0.18.8] – 2026-12-26

### Behoben

- CI v0.18.7: 1 von 98 Tests rot –
  `MultiplayerIntegrationTest` „Spielstart mit Countdown
  Party-Mix und Abbruch“, Timeout „Ben bewegt sich nach
  Reconnect“. Kein echtes Reconnect-Problem: Ben war
  wieder in der Runde und im Snapshot, nur die Bewegung
  fehlte. Ursache Testgeometrie: Rückkehrer spawnen am
  Arena-Rand, der Test steuerte aber stur nach Osten und
  hörte nach 1 s auf zu senden – an der Ostwand der
  Rechteck-Arena (v0.18.5) bleiben bis zur Klemmung nur
  ~2 Einheiten Weg, Schwelle war 3. Jetzt steuert der
  Test Richtung Arena-Mitte und sendet Input
  durchgehend, bis die Bewegung ankommt (Schwelle
  unverändert, Fehlerfall nennt Start-/Endposition und
  Rolle). Gleicher Fix im Versteinern-Reconnect- und
  im Client-Bewegungstest. Spielverhalten unverändert.

## [0.18.7] – 2026-12-26

### Behoben

- CI-Lauf v0.18.6 (51976295069) rot im Schritt „Tests
  und Debug-APK bauen“ der noch alten Pipeline (kein
  Lint-/Coverage-Job aktiv, Workflow-Übernahme steht
  aus), obwohl lokal 413 Tests grün waren: flaky
  Socket-Integrationstests in einer gemeinsamen JVM.
  Jetzt frische Test-JVM je Klasse (`forkEvery = 1`),
  volle Fehler-Logs in CI, Client-/Host-Executor werden
  bei Leave/Close wirklich gestoppt statt Threads
  liegen zu lassen, Teardown wartet auf geschlossene
  Sockets.
- Dependabot: Actions-Updates aus PR #1 (checkout v7,
  setup-java v6, setup-gradle v6, upload-artifact v7)
  in die lokal vorbereiteten Workflow-Dateien
  übernommen; PR #1 nicht mergen (Basis alte Pipeline,
  Check rot auf v0.18.5-Basis), nach Workflow-Übernahme
  schließen. PR #2 (AGP 9.5.3/Kotlin 2.5.0/Compose-BOM
  2026.12.00 gebündelt, Check nach 39 s rot) nicht
  mergen; Dependabot meldet Gradle-Major-Sprünge nicht
  mehr gebündelt, Major-Upgrades einzeln von Hand.

## [0.18.6] – 2026-12-26

### Behoben

- CI-Tests nach v0.18.5 (413 Tests, 5 rot): Der
  automatische Letzten-Cheat verfälschte Mechanik-Tests
  (Zeitlupe bremste die Kombinations-Tests, Flitze die
  Bot-Kalibrierung, Magnet saugte fallengelassene Items
  ein) – diese Tests laufen jetzt mit Cheats aus
  (Host-Schalter), Spielverhalten unverändert.
  Protokoll-Test kennt das neue Cheat-Schalter-Feld in
  der Lobby-Zeile. Socket-Tests (UDP-Presence,
  TCP-Zeilenlimit) hängen/rot nicht mehr, wenn die
  Testumgebung Loopback blockiert, sondern werden dann
  übersprungen.

## [0.18.5] – 2026-12-26

### Hinzugefügt

- Pipeline-Qualität (lokal vorbereitet, Workflow-Dateien
  muss Simon einmalig in GitHub übernehmen): Android Lint,
  Coverage-Bericht, Trivy-Schwachstellen-/Secret-Scan mit
  SBOM, CodeQL, Dependabot, parallele Jobs, Emulator in
  4 Shards, Least-Privilege-Rechte. Details in
  `docs/PIPELINE.md`, lokal `scripts/local-check.sh`.

- Cheats (Simon): Auf der Wusel-Seite gibt es einen
  neuen Punkt „Cheats“ mit Texteingabe für geheime
  Kommandos – ohne Einschränkungen, immer nutzbar.
  Hinweise nur als Rätsel im Album und in
  Sprechblasen, Kommandos stehen nicht offen in der
  App. Wirkungen u. a. doppelt so schnell, doppelt
  so groß, Spur/Schweif, Mini, Glitzer-Spur, Zeitlupe
  für alle, Hüpfen, Tarnung, Futter-Magnet und
  doppelte Punkte bei halber Geschwindigkeit.
  Aktive Cheats dezent als Badge, Host-autoritativ
  im LAN synchron.
- Letzter der Runde bekommt automatisch einen
  zufälligen vorteilhaften Cheat (nicht auswählbar,
  Badge mit 🆘), Wechsel sobald nicht mehr allein
  Letzter.
- Host kann beim Spiel erstellen Cheats an/aus
  stellen (Lobby-Sync); aus bedeutet keine
  Cheat-Effekte, auch kein Letzten-Bonus.

### Geändert

- Arena ist jetzt ein Rechteck statt Kreis (Simon):
  festes Hochformat 2:3 für alle Geräte, füllt den
  Bildschirm zwischen HUD-Leiste oben und Daumenzone
  unten, Ecken sind Spielfläche (ca. 22 % mehr Fläche).
  Kollisionen, Spawn, Bots, Schrumpfen, Freimal,
  Hindernisse, Power-ups, Naschen, Minimap und alle
  Kameras (Totale/Nah dran/3D) auf Rechteck umgestellt,
  klare Ränder.
- 2,5D-Kamera „Schräg 📐“ entfernt (Simon).
  Gespeicherte Auswahl fällt auf die Totale zurück;
  Kamera-Knopf schaltet Totale → Nah dran → 3D.

## [0.18.4] – 2026-12-26

### Hinzugefügt

- Eigener Wusel besser erkennbar (Simon): Andere
  Wusel sind in der Arena etwas durchscheinender
  (78 % Deckkraft), der eigene bleibt normal deckend
  – in allen Kameras (Totale, Nah dran, Schräg, 3D),
  nur auf dem eigenen Handy. Kein weißer Ring mehr
  um die eigene Figur und kein „Das bist du“-Moment
  (beides von Simon abgelehnt); Namen und
  Rollen-Zeichen bleiben voll deckend lesbar.
- Ping-Anzeige im Spiel-HUD (Simon): Ampel + ms in
  der Kopfzeile (🟢 bis 60 ms, 🟡 bis 150 ms, 🔴
  darüber oder bei Stille), gemessen 1x/s über die
  Spielverbindung. Client zeigt seine Laufzeit zum
  Host, Host den langsamsten Client – so sieht man
  bei Lag weit weg vom WLAN-Repeater, ob es am Netz
  liegt. Alte Versionen ohne Ping zeigen „⚪ – ms“.
- Statistik: Wie oft man jemanden versteinert hat,
  fehlte (Simon). Eigener Versteinern-Zähler 🗿
  statt nur unsichtbar als Fang mitzuzählen: auf dem
  Podium in Versteinern („🗿 X× versteinert ·
  Y× befreit“, auch per LAN vom Host), dauerhaft im
  Album unter „Deine Statistik“ (gesamt + diese
  Woche, auch in der Familien-Wochenübersicht).
  Alte gespeicherte Stände starten den Zähler bei 0.
- Versteinern emotionaler (Simon): Wer versteinert
  wird, zuckt erst zusammen (Squash + abklingendes
  Zittern), dann legt sich ein grauer Stein-Schleier
  darüber, Stein-Ring/Risse/Steinbrocken/Staub und
  🗿 über der Figur – statt nur sofort grau zu werden
  und den Fang-Effekt des Fängers zu zeigen. Dazu
  eigener weicher Stein-Sound (Knocken + absackender
  Ton, in allen Soundpaketen: Kinderstimmen „Oh!“,
  Tierisch Miau-oh, Klassisch Stein-Knock; echte
  Kinderstimmen als Synth-Stimme darunter) und
  Zuck-Haptik beim Versteinerten. Lokal und per LAN
  (Protokoll-Flag optional, alte Versionen ignorieren
  es und zeigen wie bisher den Fang-Effekt).

### Behoben

- Versteinern zu viert (Pixel 7): Screen wie
  eingefroren, kein Verbindungshinweis, Figur bewegt
  sich nicht. Ursache: halboffene TCP-Verbindung
  (WLAN weg ohne FIN) blockierte das Lesen endlos,
  Reconnect sprang nie an, alter Snapshot blieb
  stehen. Jetzt Read-Timeout 3 s in der Runde
  (Snapshots kommen 30x/s), Keepalive, und ab 2 s
  altem Snapshot Hinweis „Verbindung wackelt – ich
  komme zurück …“ statt Versteinert-Hinweis.
  Rückkehrer steigt als Läufer wieder ein.
- Podium-Klicksperre: „Nochmal“, „Zur Lobby“ und
  „Raus“ sind die ersten 1,2 s nach Rundenende
  deaktiviert, damit ein noch gehaltener
  Joystick-Daumen (untere Bildschirmhälfte, genau
  dort erscheinen die Knöpfe) nicht versehentlich
  das Spiel beendet oder neu startet. Danach zählt
  nur ein neuer, bewusster Touch.

## [0.18.3] – 2026-12-26

### Behoben

- Emulator-Tests weiter beschleunigt (CI v0.18.2:
  19 Tests, 3 rot): `pumpUntil` und alle Screenshot-
  Settles springen die Test-Uhr jetzt in einem Frame
  ans Ziel statt Frame für Frame schwere Panorama-
  Bilder zu rendern (Parallax-Zwischenstände und
  Online-Wusel-Wanderung bleiben framegenau).
- Eltern-Modus-Reise in zwei Tests gesplittet
  (Einrichtung/Beitrag/Danke und Kindwechsel nur mit
  PIN, gleiche Abdeckung, je eigenes Aufräumen),
  statt eines 300-s-Tests mit ~80 Schritten.

## [0.18.2] – 2026-12-26

### Behoben

- Fehlender `SettingsScreen`-Import im Screenshot-Test
  ergänzt (CI `compileDebugAndroidTestKotlin` rot);
  übrige androidTest-Referenzen geprüft, keine weiteren
  fehlenden Imports.

## [0.18.1] – 2026-12-26

### Geändert

- Design-Korrektur nach Simons Sichtprüfung: nur die
  Deckkraft bleibt 55 % (Album offen 55 %, gesammelt
  96 %); Textfarben-Abdunklung, dunklerer/dickerer
  Kartenrand (braune Ränder) und Knopfschrift-Schatten
  aus v0.18.0 zurückgenommen – Spiel-erstellen/-
  beitreten-Knöpfe und Karten wieder wie vorher.
  Große-Schrift-Verbesserungen (Info-Icons, kurzes
  Wording, kompakte Karten) bleiben; Optionen-Seite
  heißt jetzt auch „Optionen“, Untertitel bei großer
  Schrift kürzer, Screenshot-Test rendert die echte
  Optionen-Seite klein/groß statt einer Fake-Gruppe.

### Behoben

- Emulator-Journeys weiter entlastet (CI v0.18.0: 3 von
  19 Tests rot): Settle-Schritte springen die Test-Uhr
  jetzt in einem Frame statt ~21 schwere Frames pro
  Schritt zu rendern – Eltern-Reise bleibt komplett,
  läuft aber nicht mehr ins 300-s-Timeout. Kamera-Test
  scrollt zur Kamera-Gruppe und pumpt auf den
  Schräg-Hinweis statt einmalig zu prüfen; Bot-Reise
  bricht ohne Wisch-Geste ab und klickt Abbrechen bei
  Bedarf einmal nach. Joystick-Hinweis, Konfetti und
  Online-Wusel respektieren jetzt auch die
  System-Animationsskala (ruhig statt endlos).

## [0.18.0] – 2026-12-26

### Geändert

- Große Schrift/Anzeigegröße: lange Erklärtexte (Kamera,
  Soundpakete, Online-Wusel, Persönlichkeit, lange
  Gruppen-/Schalter-Beschreibungen) hinter ⓘ-Info-Icon
  (48 dp, Dialog) statt Scrollwand; Texte bleiben erhalten.
- Bei großer Schrift (fontScale > 1,15) oder schmaler
  Anzeige (< 370 dp): gekürztes Wording, z. B. „Update“
  statt „Auf neueste Version prüfen“, kompaktere Karten,
  einzeilige Titel/Tab-Labels, Touch-Ziele ≥ 48 dp.
- Deckkraft nach Simons Sichtprüfung: 85 % → 55 %
  appweit (Karten, Knöpfe, Tab-Leiste, Wusel-Seite),
  96 % bleibt (gesammelte Album-Karten, Pillen,
  Joystick-Knopf), voll bleibt voll; noch offene
  Album-Challenges (❓) wieder 55 % statt 96 %.
  Textfarben abgedunkelt, Kartenrand dunkler/breiter,
  Knopfschrift mit Schatten für Lesbarkeit bei 55 %.

## [0.17.5] – 2026-12-26

### Behoben

- Emulator-Journeys (Bot-Runde, Eltern-Modus) liefen in
  Timeouts: `waitUntil` bei eingefrorener Test-Uhr pumpt
  Frame-Zeit und Echtzeit (Host-Thread, Countdown,
  Persistenz) nicht zuverlässig zusammen, und 700 ms
  Settle pro Schritt renderten zu viele schwere Frames.
  Jetzt begrenztes Vorpumpen der Frame-Uhr mit Echtzeit-
  Pausen, 350 ms Settle und benannte Schritt-Timeouts.

## [0.17.4] – 2026-12-26

### Geändert

- Deckkraft nach Simons Sichtprüfung appweit vereinheitlicht:
  nur noch zwei Werte für UI-Flächen, 85 % Standard und
  96 % deckend, volle Deckkraft bleibt voll. Knöpfe
  96 % → 85 %, alle Karten/Gruppen (auch Wusel-Seite mit
  Zufall-Button, Dein Name, Persönlichkeit inkl. Chips),
  Tab-Leiste samt Auswahl-Pille, Home-Karten, HUD- und
  Online-Wusel-Pillen, Joystick-Basis und Hinweise auf
  85 %; Album-Karten (Tagesüberraschung und Sticker,
  gesammelt wie noch offen), Rang-Pille, Sprechblase und
  Joystick-Knopf auf 96 %. Keine 86/88/92-%-Flächen mehr;
  Deko und Animationen unverändert.

## [0.17.3] – 2026-12-26

### Behoben

- Emulator-Journeys hingen bis zum CI-Job-Timeout:
  `waitForIdle()` bei eingefrorener Test-Uhr
  (`autoAdvance=false`) wartet auf Frame-Callbacks, die
  nie laufen. Jetzt nur begrenztes `advanceTimeBy` als
  Settle, dazu Test-Timeouts, damit ein Hänger benannt
  fehlschlägt statt den Job zu blockieren.

## [0.17.2] – 2026-12-26

### Behoben

- Versionsanzeige und GitHub-Updatecheck nutzen jetzt
  `BuildConfig.VERSION_NAME` statt einer handgepflegten
  Konstanten, die auf 0.16.1 stehen geblieben war und
  dadurch dauerhaft ein Update meldete. Updates laufen
  weiterhin über GitHub.
- Endlos-Animationen (Wusel-Atmen/Hüpfen, Online-Wusel)
  respektieren die System-Animationsskala: bei „Animationen
  aus“ steht der Wusel ruhig. Emulator-Journeys frieren die
  Test-Uhr ein und lassen endliche Animationen gezielt
  ablaufen, statt in Compose-Idle-Timeouts zu laufen.

## [0.17.1] – 2026-12-26

### Behoben

- Emulator-Screenshot-Tests: Kinderzimmer-Parallax,
  Lobby-Extras, Podium und Tab-Leiste sind eigene Tests
  statt weiterer `setContent`-Aufrufe in einem Test
  (Compose erlaubt nur einen pro Test).

## [0.17.0] – 2026-12-26

### Geändert

- **Eltern-Modus V2: Familienabsprache statt Minuten-Währung**
  (Konzept: `docs/ELTERN-MODUS-KONZEPT-V2.md`). Feste Basiszeit
  pro Tag (Minimum 5, Default 10 Minuten), die dem Kind gehört,
  jeden Tag neu kommt und nie als Strafe weggenommen wird;
  Änderungen gelten ab morgen. Familienbeiträge („Unsere
  Beiträge“) werden gefeiert und mit „Danke! 💛“ beantwortet
  statt genehmigt; das Kind wählt Beiträge mit aus, kann eigene
  vorschlagen und sieht die Absprache-Karte („Abgemacht 🤝“)
  jederzeit. Zusatzzeit für Beiträge ist optional (Default aus,
  Tagesdeckel 30 Minuten), vorhandene Zusatzzeit bleibt immer
  erhalten. Freundliche Erinnerung höchstens einmal pro Beitrag
  und Tag, optionaler Wochen-Review. Zeit läuft nur noch beim
  Spielen; Session ab 2 Minuten Restzeit, laufende Runde immer
  zu Ende; Zeit-um ist ein ruhiger Tagesabschluss, Wusel und
  Album bleiben besuchbar. Zielalter 6–10, darunter Begleitung.
  Migration vom alten Eltern-Modus ohne Verlust: bisherige Zeit
  wird Zusatzzeit, Basiszeit gibt es am Umstellungstag
  zusätzlich, PINs und Beiträge bleiben.
- **Kinderzimmer-Hintergrund als Panorama:** Ein gemütliches
  Kinderzimmer (Bett/Fenster, Schrank/Spiegel, Bücherregal,
  Spielkonsole), die Tabs fahren als Parallax-Schwenk (75 % der
  Inhalts-Strecke) durch die Bereiche desselben Raums.
  Transparente Karten/Tab-Leiste mit Kontrast ≥ 4,5 auch über
  der dunkelsten Bildstelle. Herkunft/Lizenz des Bildes:
  `docs/ASSETS.md`.

### Sicherheit / Datenschutz

- Eltern-PIN, Kinderprofile und Familien-Erinnerungen werden
  aus Cloud-Backup und Geräteübertragung ausgeschlossen
  (Backup-Regeln). Klartext-HTTP ist per
  `networkSecurityConfig` verboten; der einzige Internet-Zugriff
  bleibt die HTTPS-Update-Prüfung, der LAN-Multiplayer nutzt
  weiter rohe TCP/UDP-Sockets im Heim-WLAN.

## [0.16.1] – 2026-12-25

- Podium-„Raus“-Icon, weichere Sounds und enthusiastischere
  Kinderstimmen, eigener Wusel als Tab-Icon, Online-Wusel-Trick
  beim Antippen, ein gemütliches Kinderzimmer als
  Räume-Hintergrund. Details in den GitHub Releases.
