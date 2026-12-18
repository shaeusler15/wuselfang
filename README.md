# Wuselfang 🐾

Fangen spielen mit niedlichen Wuseln – als Android-App, ganz ohne
Internet, Konto oder Server. Später spielen alle im gleichen WLAN
miteinander (wie auf dem Schulhof, nur digital), das Spielfeld ist
eine runde Wiese, die mit der Spielerzahl wächst.

## Was die App aktuell kann (Sprint 1)

- **Figur-Editor:** Name eingeben und die eigene Figur gestalten –
  Körperfarbe, Körperform (Kugelrund, Ei, Würfelchen, Birne),
  Ohren/Hörnchen/Fühler, Augen, Mund und Accessoire wie Schleife,
  Käppi oder Partyhut. Mit Live-Vorschau, alles wird lokal auf dem
  Handy gespeichert.
- **Klassisch gegen Bots:** Du spielst gegen Mimi, Poldi, Lotti,
  Fips und Nono auf der runden Wiese. Einer ist der Fänger – zu
  erkennen am roten Schal und am hüpfenden „!“ über dem Kopf.
- **Steuerung:** Analoger Joystick (Seite einstellbar) plus
  „Flitz!“-Dash mit 4 Sekunden Abklingzeit.
- **Regeln:** 90-Sekunden-Runden, Fänger ist ein bisschen schneller,
  nach einem Fang gibt es eine Schrecksekunde und kurze Schutzzeit,
  Punkte fürs Überleben und für jeden Fang. Am Ende gibt es ein
  Podium mit Rangliste.
- **Noch nicht dabei:** Mit Freunden im gleichen WLAN spielen
  (Sprint 2) und die weiteren Modi Infektion, Versteinern,
  Kronenklau und Bombenfangen. Die komplette Planung steht in
  [`docs/SPEC.md`](docs/SPEC.md).

## Build

Gleiches Setup wie Soundboard und Surprisly: Gradle 8.9, Android
Gradle Plugin 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01,
compileSdk 35, minSdk 26, Java 17.

Lokal (mit Android Studio / SDK):

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions (APK aus der Cloud)

Die Muse-GitHub-App darf keine Workflow-Dateien schreiben, deshalb
muss diese Datei einmalig von Hand im Repo angelegt werden:
`.github/workflows/android.yml` mit exakt diesem Inhalt:

```yaml
name: Android Build

on:
  push:
    branches: [main]
  workflow_dispatch:

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Code auschecken
        uses: actions/checkout@v4

      - name: Java 17 einrichten
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "17"

      - name: Gradle einrichten
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: "8.9"

      - name: Tests und Debug-APK bauen
        run: gradle :app:testDebugUnitTest :app:assembleDebug --stacktrace

      - name: APK als Artefakt hochladen
        uses: actions/upload-artifact@v4
        with:
          name: wuselfang-debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error
          retention-days: 14
```

Danach baut jeder Push auf `main` automatisch Tests + Debug-APK als
Artefakt `wuselfang-debug-apk` (im Actions-Tab beim jeweiligen Lauf
herunterladbar).
