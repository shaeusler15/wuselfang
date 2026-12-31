# Pipeline und lokale Checks

Stand 2026-12-31 (v0.24.2, Toolchain-Kette Schritt 1). Ziel: übliche Android-Qualität, aber schlank
für eine kleine Open-Source-Kinder-App ohne Server.

## Was jetzt läuft (lokal vorbereitet)

| Job | Inhalt | Wann |
|---|---|---|
| `quality` | Android Lint (Fehler blockieren, SARIF/HTML-Artefakt), Unit-Tests, JaCoCo-Coverage-Bericht | Push/PR, parallel |
| `build` | Debug-APK als Artefakt | Push/PR, parallel |
| `security` | Trivy: bekannte Schwachstellen (HIGH/CRITICAL, nur mit Fix), Secrets, Fehlkonfiguration; SARIF in GitHub Security; SBOM (CycloneDX) als Artefakt | Push/PR, parallel |
| `release` | signierte APK + SHA256, erst nach quality+build+security | Tag/Version |
| `emulator` | Journeys + Screenshots, 4 Shards parallel | Release/manuell |
| CodeQL | Kotlin- und Workflow-Analyse | Push/PR + wöchentlich |

Dazu: Dependabot monatlich gruppiert (Gradle + Actions),
CODEOWNERS für Workflow-Dateien, SECURITY.md, Top-Level-Rechte
nur `contents: read` (Schreibrechte nur Release/SARIF-Upload),
Checkout ohne persistierte Credentials, Timeouts, Concurrency
gegen doppelte PR-Läufe, Gradle-Cache (PRs lesen nur),
Release-Version per Env statt Shell-Interpolation.

Lokal derselbe Check ohne Emulator: `scripts/local-check.sh`
(Lint, Tests, Core-Coverage-Gate, Debug-APK, Trivy falls installiert).

## Bewusst nicht / später

- **detekt/ktlint:** erst einmal nicht. Lint + Tests decken die
  echten Fehler ab; ein Regelwerk, das nur weggeklickt wird,
  hilft nicht. Wenn Stil-Drift nervt: ktlint als reiner
  Format-Check, einmal formatieren, fertig.
- **Coverage-Schwelle:** erledigt v0.24.1:
  `verifyCoreCoverage` verlangt >= 60 % Line-Coverage
  nur für `core/` (Unit-Tests, JaCoCo-XML), Ist-Wert
  steht im CI-Log; Schwelle danach ggf. anheben.
- **OWASP Dependency-Check:** nicht zusätzlich zu Trivy +
  Dependabot (doppelt, langsame NVD-DB). Ein Scanner reicht.
- **Action-SHA-Pinning:** erledigt v0.24.1: alle Actions
  auf volle Commit-SHAs mit Versions-Kommentar gepinnt,
  Dependabot (github-actions, monatlich) pflegt sie.
- **Gradle Wrapper:** v0.24.1 per Bootstrap-Job: manuell
  `bootstrap_wrapper` dispatchen, CI erzeugt Wrapper
  8.14.9 (JAR ist binär, geht nicht über Text-Snapshot),
  validiert und committet nur die vier Wrapper-Pfade.
  Danach Stage-B-Workflow: alle Jobs `./gradlew` +
  `wrapper-validation`, Bootstrap-Job wieder raus.
  Gradle 9.5.1 ab v0.24.2 (Schritt 1 der
  Toolchain-Kette, `docs/TOOLCHAIN.md`): AGP 8.13.2
  bricht auf Gradle 9.6+, Kotlin 2.5.0 kann
  8.14-9.8.1; AGP 9.5.3 + Gradle 9.6.0 ist Schritt 2.
  Danach optional Dependency-Verification und
  Version Catalog.

- **Emulator schneller:** Sharding ist drin (4 parallel,
  Simon 2026-12-26: maximal sinnvoll parallelisieren).
  Nach dem ersten Lauf mit 4 Shards Zeiten vergleichen:
  Gesamtlauf und langsamster Shard gegen den v0.18.4-Lauf
  ohne Sharding (Emulator-Job: 12m 47s, 20 Tests).
  Jeder Shard zahlt Emulator-Startzeit, deshalb 4 erst
  messen statt blind weiter erhöhen; wenn 4 nicht deutlich
  schneller ist, Shard-Anzahl wieder senken. Weiter: nur geänderte Journeys
  per Test-Filter, Screenshot-Tests in Robolectric ziehen,
  API-Level-Matrix nur wöchentlich.

## GitHub-Einstellungen (nur Simon, einmalig)

1. Repo → **Settings → Code security and analysis**:
   Dependabot alerts + security updates an, Secret scanning +
   Push protection an, Private vulnerability reporting an.
2. **Settings → Actions → General → Workflow permissions**:
   „Read repository contents and packages permissions“,
   „Allow GitHub Actions to create and approve pull requests“ aus.
3. Workflow-Dateien kann die Muse-GitHub-App nicht pushen:
   `.github/workflows/android.yml` und `codeql.yml` im
   GitHub-Webeditor ersetzen/anlegen (Inhalt liegt lokal im
   Repo), Commit auf `main`. Dependabot/CODEOWNERS/SECURITY.md
   gehen normal mit dem nächsten Push mit.

## Dependabot-PRs 2026-12-26

- **PR #1 actions (4 Updates):** checkout v4->v7,
  setup-java v4->v6, gradle/actions v4->v6,
  upload-artifact v4->v7. Inhaltlich sinnvoll (CI warnt
  Node 20/setup-java v4 deprecated), aber Basis ist die
  alte Workflow-Datei und der PR-Check war rot, weil die
  v0.18.5-Basis rot war. Nicht mergen: Versionen sind in
  die lokal vorbereiteten `android.yml`/`codeql.yml`
  übernommen; nach Simons Workflow-Übernahme PR #1
  schließen.
- **PR #2 android (5 Updates):** AGP 8.7.3->9.5.3,
  Kotlin/Compose-Plugin 2.0.21->2.5.0, Compose-BOM
  2024.12.01->2026.12.00, core-ktx 1.15.0->1.20.0.
  Check nach 39 s rot, gebündelter Major-Sprung ohne
  Gradle-Wrapper-/JDK-/compileSdk-Anpassung. Nicht
  mergen, schließen. `dependabot.yml` meldet
  Gradle-Major-Updates nicht mehr; Major-Upgrades
  einzeln und bewusst (erst Wrapper, dann AGP/Kotlin/
  Compose getrennt, je mit CI + Emulator).
- **CI v0.18.6 Lauf 51976295069:** alte Pipeline,
  Schritt „Tests und Debug-APK bauen“ rot, Emulator/
  Release übersprungen. Kein Lint/Coverage (neue Jobs
  noch nicht auf GitHub aktiv). Lokal 413 grün,
  Multiplayer-Integration flaky/langsam in gemeinsamer
  JVM; v0.18.7 isoliert Testklassen per `forkEvery = 1`
  und stoppt Session-Executor bei Leave/Close.
