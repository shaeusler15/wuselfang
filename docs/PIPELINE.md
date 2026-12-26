# Pipeline und lokale Checks

Stand 2026-12-26. Ziel: übliche Android-Qualität, aber schlank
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
(Lint, Tests, Coverage, Debug-APK, Trivy falls installiert).

## Bewusst nicht / später

- **detekt/ktlint:** erst einmal nicht. Lint + Tests decken die
  echten Fehler ab; ein Regelwerk, das nur weggeklickt wird,
  hilft nicht. Wenn Stil-Drift nervt: ktlint als reiner
  Format-Check, einmal formatieren, fertig.
- **Coverage-Schwelle:** Bericht ja, Gate nein. Erst Ist-Wert
  sehen, dann ggf. Mindestwert nur für `core`.
- **OWASP Dependency-Check:** nicht zusätzlich zu Trivy +
  Dependabot (doppelt, langsame NVD-DB). Ein Scanner reicht.
- **Action-SHA-Pinning:** sinnvoll, aber alle Pins auf einmal
  per Tool (z. B. `pinact`) erzeugen und Dependabot pflegt sie;
  nicht halb von Hand. Bis dahin Major-Tags + Dependabot.
- **Gradle Wrapper:** größter offener Punkt. `gradlew` +
  `gradle/wrapper/gradle-wrapper.jar` fehlen; die JAR ist binär
  und geht nicht über den Text-Snapshot-Push. Einmalig lokal
  `gradle wrapper --gradle-version 8.9` und die Dateien
  hochladen, danach CI auf `./gradlew` umstellen. Wichtig für
  F-Droid-Reproduzierbarkeit. Danach optional
  Dependency-Verification (`gradle/verification-metadata.xml`,
  Checksums/Signaturen) und Version Catalog.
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
