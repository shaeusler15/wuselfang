# Maintenance-Audit Wuselfang

Stand: 2026-12-25, Basis v0.16.1 (versionCode 37), oberflächliche
Repo-Prüfung plus Android-Developers-/F-Droid-Quellen. Kein Code
geändert. Builder arbeitet parallel an v0.17.0; Punkte hier sind
Vorschläge für danach, in Runden, nicht alles auf einmal.

Kontext, der alles bestimmt: kleine Open-Source-Kinder-App
(Zielalter 6–10), ein Modul, Kotlin/Compose, kein Server/Konto,
LAN-Multiplayer, F-Droid zuerst, Play später, Updateverhalten
bewusst als Letztes vor F-Droid-ready (Simon, 2026-12-25).

## Ist-Stand in Zahlen

- 1 Modul (`:app`), 70 Main-Kotlin-Dateien, ca. 33.500 Zeilen,
  36 Unit-Test-Dateien, 4 androidTest-Dateien.
- AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01,
  compile/targetSdk 35, minSdk 26, Java 17.
- **Kein Gradle Wrapper im Repo** (`gradlew`/`gradle/wrapper/`
  fehlen), CI installiert Gradle 8.9 per Action. Lokal und für
  F-Droid ist das der größte Reproduzierbarkeits-Mangel.
- CI: Unit-Tests + Debug-APK bei jedem Push/PR, Emulator-Journeys
  + Screenshots nur bei Release/manuell, signiertes Release mit
  SHA256. **Kein Lint in CI.**
- Release: `isMinifyEnabled = false`, kein Resource-Shrinking.
- Manifest: 5 Permissions (Internet, Netzwerk-/WLAN-Status,
  Multicast, Vibration), `allowBackup=true` ohne
  `dataExtractionRules`/`fullBackupContent`, kein
  `networkSecurityConfig`, `supportsRtl=true` gesetzt.
- Texte fast alle hartcodiert in Kotlin (nur `app_name` in
  `strings.xml`); Übersetzungs-Prüfblatt DE/EN/Bayerisch liegt vor
  und ist freigegeben.
- Doku überdurchschnittlich: SPEC, TEST-COVERAGE, RELEASING,
  SOUNDS (Lizenzen), LAYOUT, TECH-DEBT (Stand v0.7.1, veraltet),
  QA-PERSONA-REVIEW, ELTERN-MODUS-KONZEPT-V2. Fehlen:
  CONTRIBUTING, CHANGELOG-Datei, SECURITY.md, ADR-Ordner,
  Fastlane-Metadaten.

## Bereits gut – prüfen, nicht anfassen

- [ ] Reine `core`-Logik ohne Android-Abhängigkeit, host-autoritativ,
  Protokoll mit Caps/Zeilenlimit/Reconnect (Audit v0.14.0).
- [ ] Testpyramide ohne Doppelung, Kombinationstests Modi × Extras,
  Screenshot-Artefakte in 4 Größen inkl. OPA-Layout.
- [ ] Keine Tracker/Werbung/Firebase/GMS, nur FOSS-Dependencies,
  MIT-Lizenz, Sound-Lizenzen dokumentiert (CC0).
- [ ] Signierte Releases, fester Download-Name + Versionsname,
  SHA256, Version-Check Tag gegen `versionName` in CI.
- [ ] Window-Insets/Edge-to-Edge, Daumen-Zone, 48-dp-Ziele,
  Kontrast-Tests über Hintergrund – gute Basis für targetSdk 36.
- [ ] Netzwerk nie auf Main Thread, Send-Executoren, Presence nur
  Vordergrund mit BYE/Timeout (Regeln stehen im Skill).

## Quick Wins, risikoarm (eine Runde, vor F-Droid)

Priorität P0 = vor F-Droid-Einreichung, P1 = davor sinnvoll,
P2 = danach.

1. **P0 Gradle Wrapper einchecken** (`gradle wrapper --gradle-version`
   auf die CI-Version), CI auf `./gradlew` umstellen. Ohne Wrapper
   baut F-Droid nicht reproduzierbar und neue Beitragende raten.
2. **P0 Lint in CI** (`lintDebug`, Report als Artefakt), erst nur
   Fehler blockieren, Warnungen als Baseline einfrieren
   (`lint-baseline.xml`), dann Baseline schrittweise abbauen.
   Compose-Lint-Checks (Slack compose-lints) optional danach.
3. **P0 CI-Rechte einschränken:** Top-Level `permissions: contents:
   write` auf `read` senken, `write` nur im Release-Job (dort schon
   gesetzt). Actions auf SHA pinnen oder Dependabot für Actions
   aktivieren. `concurrency`-Gruppe gegen doppelte Läufe,
   `timeout-minutes` auch für build/release.
4. **P0 Fastlane-Metadaten** `fastlane/metadata/android/{de-DE,en-US}/`:
   title, short_description (<80 Zeichen, kein Punkt am Ende),
   full_description, icon.png, phoneScreenshots, changelogs je
   versionCode (max. 500 Zeichen). F-Droid liest sie aus dem Repo;
   ohne sie keine Einreichung. Bayerisch als eigene Locale nur,
   wenn F-Droid sie trägt, sonst de-DE.
5. **P0 Getaggte Releases konsequent:** jeder Release-Commit braucht
   Tag `vX.Y.Z` (F-Droid `UpdateCheckMode: Tags`), Changelog-Datei
   im Repo (Keep-a-Changelog-Format) zusätzlich zu Release-Notes.
6. **P1 Version Catalog** `gradle/libs.versions.toml` für alle
   Versionen (AGP/Kotlin/BOM/AndroidX), Dependency-Locking
   (`gradle.lockfile`) für reproduzierbare Builds. Dependabot
   (Gradle + Actions, monatlich, gruppiert) oder Renovate.
7. **P1 Backup-Regeln:** `dataExtractionRules` (API 31+) und
   `fullBackupContent` (älter) definieren; Eltern-PIN und
   Kinderprofile bewusst aus Cloud-Backup ausschließen oder
   Entscheidung dokumentieren. Aktuell sichert `allowBackup=true`
   alles Unbestimmte mit.
8. **P1 `networkSecurityConfig`:** Cleartext explizit nur für LAN
   erlauben bzw. dokumentieren, warum Sockets unverschlüsselt sind
   (vertrautes Heim-WLAN, kein Internet). Verhindert Lint-Warnung
   und F-Droid-Rückfragen.
9. **P1 Doku-Hygiene:** TECH-DEBT auf aktuellen Stand (große Dateien
   sind gewachsen: GameScreen 3.231, ParentModeScreens 2.609,
   ProfileScreen 2.119, LobbyScreens 1.725 Zeilen), CONTRIBUTING.md
   (Build mit Wrapper, Testbefehle, Commit-Stil), SECURITY.md
   (Melden, LAN-Vertrauensmodell), `docs/adr/` für harte
   Entscheidungen (kein Server, Host-Modell, Punkte 15,
   Updateverhalten zuletzt).
10. **P1 `.gitignore` ergänzen:** `*.jks`, `*.keystore`, `*.p12`,
    `keystore.properties`, `.kotlin/`, `*.apk` – Schutz gegen
    versehentliches Committen von Secrets.
11. **P2 ktlint oder Spotless** nur als Format-Check in CI, einmalig
    formatieren, danach Ruhe. Kein detekt-Regelwerk, das das Team
    (Mensch + Agent) nur wegklickt; wenn detekt, dann wenige Regeln.

## Größere Vorschläge (eigene Runden, Reihenfolge)

1. **targetSdk 36 / Android 16** (P0 für Play, P1 für F-Droid):
   Play verlangt seit 31.08.2026 targetSdk 36 für neue Apps/Updates.
   Edge-to-Edge ist dann ohne Opt-out (Insets sind schon da),
   Predictive Back: kein `onBackPressed` mehr, `BackHandler`/
   `OnBackPressedCallback` prüfen, große Bildschirme ignorieren
   Orientierungs-Sperren (Foldable-Layouts sind da). Dazu AGP-/
   Kotlin-/BOM-Update in einem Zug, Emulator API 36 in CI.
2. **R8/Minify + Resource-Shrinking für Release** (P1): kleinere APK,
   aber nur mit Release-Smoke-Test auf Gerät + Emulator-Journey auf
   Release-Build; ProGuard-Regeln für Protokoll/Reflexion prüfen
   (aktuell keine Reflexion bekannt). Für F-Droid-Reproduzierbarkeit
   `vcsInfo.include=false` setzen und zweimal sauber bauen und
   Hashes vergleichen (Reproducible-Build-Nachweis).
3. **Strings extrahieren** (P1, Sprachen-Runde): alle Texte in
   `strings.xml` je Locale (de/en, Bayerisch), Plurals statt
   `%d Minuten` auch bei 1, Lint `HardcodedText` dann scharf.
   Grundlage ist das freigegebene Prüfblatt (779 Texte).
4. **Große Dateien schneiden** (P2, verhaltensneutral, eigene
   Version mit Geräte-Test): GameScreen → Arena/3D/Effekte/Podium,
   ParentModeScreens nach V2-Umbau → Auswahl/Beiträge/Verwaltung,
   ProfileScreen, LobbyScreens, MainActivity (1.127) → Navigation/
   State-Holder. State-Hoisting/Unidirectional Data Flow nach
   Android-Architektur-Guide, aber **kein** ViewModel/Hilt-Umbau
   um seiner selbst willen: State-Holder reichen für diese Größe.
5. **Accessibility-Runde vor Store** (entschieden): TalkBack-
   Ansagen in Arena (Fängerwechsel, Krone, Bombe), Semantics/
   contentDescription-Audit (aktuell nur 7 Stellen), weniger
   Bewegung/Blinken global, motorische Fairness, Compose-UI-Tests
   mit Accessibility-Checks, 200-%-Schrift und OPA-Layout weiter
   screenshot-testen.
6. **Performance messen statt raten** (P2): Macrobenchmark nur
   Startup + Rundenstart, Baseline Profile nur wenn Messung ein
   Problem zeigt; Compose-Stabilität über Compiler-Reports prüfen,
   Allokationen im Frame-/Broadcast-Pfad weiter klein halten.
   APK-Größe im Release-Notes/CI protokollieren (Panorama-Asset!).
7. **Security/Privacy-Härtung LAN** (P2, nach Host-Migration):
   private Lobby mit Code/Passwort, Host-Kick, Namensfilter
   (entschieden), Presence-Daten minimieren, Protokoll-Fuzz-Tests
   (kaputte/überlange Zeilen, fremde Pakete) als Unit-Tests.
   Verschlüsselung/Authentifizierung bewusst nicht, solange
   Heim-WLAN-Annahme dokumentiert ist.
8. **Test-Ausbau gezielt** (P2): Robolectric-Compose-Tests für
   Screens statt nur Emulator, Property-Tests für Protokoll-Codec
   und Eltern-Invarianten, Screenshot-Golden nur für wenige stabile
   Screens (Emoji-Font-Fragilität beachten), Geräte-Matrix-Doku
   (echtes WLAN, Gast-WLAN, Hotspot, 12 Geräte) als manuelle Liste.

## Bewusst nicht machen

- Kein Multi-Modul-/Clean-Architecture-Umbau, kein Hilt/Koin,
  kein Room/DataStore-Wechsel ohne konkreten Schmerz; ein Modul
  mit sauberem `core` ist für diese Größe professionell genug.
- Keine Analytics/Crash-Reporting-SDKs (Kinder-App, F-Droid,
  Privacy-Versprechen); Crash-Feedback über Tester und Logs.
- Kein Server/Konto/Sync (entschieden), kein iOS (entschieden,
  Simon bringt es selbst auf), keine Monetarisierung (entschieden).
- Updateverhalten/Store-Flavours nicht vorziehen: bleibt letzter
  Schritt vor F-Droid-ready (Simon, 2026-12-25).
- Keine 100-%-Coverage-Ziele, keine Test-Inflation für Trivialitäten;
  neue Tests nur für echte Lücken und Regressionen.
- Kein Baseline-Profile-/Benchmark-Theater ohne Messproblem,
  kein detekt/ktlint-Regelkrieg, keine Abhängigkeit nur für Stil.

## Vorgeschlagene Reihenfolge

1. v0.17.0 Eltern-Modus V2 + Kinderzimmer (läuft).
2. Maintenance-Quick-Wins P0/P1 oben (Wrapper, Lint, CI-Rechte,
   Fastlane, Changelog, Backup-/Netzwerk-Regeln, Doku).
3. QA-Runde: private Lobby, Rang ausblendbar, Barrierefreiheit,
   Cool-Profil, Quick Wins aus QA-PERSONA-REVIEW.
4. Sprachen DE/EN/Bayerisch (Strings extrahieren).
5. targetSdk 36 + Dependency-Update + R8/Reproducibility-Nachweis.
6. Host-Migration.
7. Zuletzt: Updateverhalten/Store-Flavour, dann F-Droid-Einreichung.

## Quellen

- Android Developers, State and Jetpack Compose / Architektur-Guide:
  https://developer.android.com/develop/ui/compose/state
- F-Droid, Submitting to F-Droid Quick Start Guide (Inclusion,
  Fastlane-Metadaten, Tags, Changelogs je versionCode):
  https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/
- Play targetSdk-36-Pflicht seit 31.08.2026, Edge-to-Edge ohne
  Opt-out, Predictive Back (Sekundärquellen, vor Play-Runde gegen
  Play Console Help verifizieren).
