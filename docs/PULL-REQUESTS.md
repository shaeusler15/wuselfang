# Umgang mit Pull Requests

Stand: 26.12.2026. Gilt für jeden einzelnen Pull Request
in `shaeusler15/wuselfang` – Dependabot wie externe
Beiträge. Grundsatz: Kein PR wird „mal eben“ gemergt.
Jeder PR bekommt eine bewusste Entscheidung: mergen,
ändern lassen oder schließen – mit Grund im PR.

## Ablauf für jeden PR

1. **Einordnen:** Dependabot (Actions/Gradle/Security)
   oder externer Beitrag? Was ändert er genau (Diff
   lesen, nicht nur Titel)? Betrifft er Workflows,
   Abhängigkeiten, Spiel-Logik oder nur Doku?
2. **Checks abwarten:** Android Build (Build, Quality
   mit Lint/Unit-Tests/Coverage, Security mit Trivy),
   CodeQL und – bei UI/Spiel-Änderungen – Emulator-Tests
   müssen grün sein. Roter Check = nicht mergen, Ursache
   im PR benennen. Keine Checks per Admin-Override
   überspringen.
3. **Review:** Code wie eigenen lesen. Bei Spiel-Logik:
   Tests vorhanden? Protokoll rückwärtskompatibel (alte
   Clients/Hosts)? Kinder-Ton und Zielalter 6–10
   gewahrt? Keine neuen Berechtigungen/Tracker/Server
   ohne Simons ausdrückliche Entscheidung.
4. **Sicherheit:** Keine Secrets im Diff, keine
   Workflow-Änderung ohne Simon (CODEOWNERS:
   `.github/workflows/` und `.github/dependabot.yml`
   gehören Simon), keine neuen Actions von unbekannten
   Herausgebern, Abhängigkeiten nur aus Maven Central/
   Google Maven. Trivy/CodeQL-Funde ernst nehmen:
   HIGH/CRITICAL mit Fix blockiert den Merge.
5. **Entscheiden:**
   - **Mergen**, wenn Checks grün, Review ok und der
     Nutzen klar ist. Danach CI auf `main` beobachten.
   - **Änderungen anfordern**, wenn Idee gut, Umsetzung
     aber unvollständig/unsicher ist – konkret und
     freundlich, mit Testwunsch.
   - **Schließen**, wenn veraltet, gebündelt zu groß,
     CI-rot ohne Fix oder gegen Produktentscheidungen
     (z. B. Monetarisierung, iOS, Server-Features ohne
     Simons Go). Grund immer im PR kommentieren, damit
     Dependabot/Beitragende nicht im Leeren stehen.
6. **Nach dem Merge:** Version/Changelog prüfen,
   Release nur über den üblichen Weg (Version in
   `app/build.gradle.kts` = Release-Version), Simon
   kurz melden, was drin ist.

## Dependabot-Regeln

- Konfiguration: `.github/dependabot.yml`, monatlich,
  gruppiert (Actions-Gruppe, Android-Gruppe nur
  Minor/Patch), maximal 3 offene PRs je Ökosystem.
- **Major-Sprünge bei Gradle-Abhängigkeiten sind
  ignoriert** und werden einzeln von Hand gemacht:
  erst Gradle-Wrapper/JDK/compileSdk prüfen, dann ein
  Upgrade nach dem anderen mit grüner CI.
- **Security-Updates** (Dependabot alerts/security
  updates sind aktiv) haben Vorrang: zeitnah prüfen,
  bei HIGH/CRITICAL nicht auf den Monatslauf warten.
- Actions-Updates: Versionen in den Workflow-Dateien
  übernehmen, wenn der PR auf veralteter Basis steht;
  PR danach schließen statt mergen (siehe PR #1).
- Dependabot-PRs nie ungeprüft auto-mergen.

## Externe PRs

- Freundlich und zeitnah antworten, auch bei Absage.
- Kein Merge ohne grüne Checks und Review; bei
  größeren Features erst Simons Produktentscheidung.
- Lizenz: Beiträge stehen unter MIT wie das Repo;
  fremde Assets (Sounds/Bilder) nur mit klarer Lizenz
  und Herkunft in `docs/ASSETS.md`/`docs/SOUNDS.md`.
- Keine Kinderdaten, keine echten Namen/Fotos von
  Kindern in Code, Tests oder Screenshots.

## Konkrete offene PRs (Stand 26.12.2026)

### PR #1 – „Bump the actions group with 4 updates“

Dependabot: checkout v4→v7, setup-java v4→v6,
setup-gradle v4→v6, upload-artifact v4→v7.

**Entscheidung: nicht mergen, schließen.** Die
Versionen sind bereits in die neue Pipeline
übernommen (`.github/workflows/android.yml` und
`codeql.yml`, von Simon am 26.12.2026 auf `main`
übernommen, erster Lauf komplett grün inkl. Quality,
Security, CodeQL und Emulator in 4 Shards). Der PR
steht auf der alten Workflow-Basis; ein Merge würde
die neue Pipeline zurückdrehen. Beim Schließen kurz
kommentieren: „Danke, Versionen sind in der neuen
Pipeline bereits enthalten.“

### PR #2 – „Bump the android group with 5 updates“

Dependabot: AGP 8.7.3→9.5.3, Kotlin/Compose-Plugin
2.0.21→2.5.0, Compose-BOM 2024.12.01→2026.12.00,
core-ktx 1.15.0→1.20.0. Check war nach 39 s rot.

**Entscheidung: nicht mergen, schließen.** Gebündelter
Major-Sprung ohne Gradle-Wrapper, JDK- und
compileSdk-Anpassung. Stattdessen einzeln von Hand in
dieser Reihenfolge, jeweils mit grüner CI:
1. Gradle Wrapper einchecken, CI auf `./gradlew`.
2. core-ktx (klein, risikoarm).
3. Compose-BOM.
4. Kotlin/Compose-Plugin.
5. AGP zuletzt, mit Ziel-API-Plan.
`dependabot.yml` ignoriert Gradle-Majors inzwischen,
damit so ein Bündel nicht wiederkommt; Security-
Updates bleiben möglich. Beim Schließen Grund
kommentieren und auf diese Datei verweisen.
