# F-Droid-Vorbereitung

Stand: 26.12.2026, App-Version 0.20.0. Vorbereitung,
**keine Einreichung** – die entscheidet Simon gesondert.
Update-Verhalten (GitHub-Updatecheck in der Store-
Version) ist bewusst der letzte Schritt vor „F-Droid-
ready“ und hier noch nicht angefasst; Updates über
GitHub funktionieren aktuell und dürfen nicht kaputtgehen.

## Vorhanden (v0.20.0)

- Fastlane-Metadaten unter `fastlane/metadata/android/`:
  `de-DE` und `en-US` mit `title.txt`,
  `short_description.txt` (≤ 80 Zeichen),
  `full_description.txt`, `images/icon.png` (512×512,
  aus dem Launcher-Vektor abgeleitet) und
  `changelogs/<versionCode>.txt` (aktuell `66.txt`).
- Lizenz MIT (`LICENSE`), öffentlicher Quellcode, keine
  proprietären Abhängigkeiten (kein Firebase/GMS),
  keine Werbung/Käufe/Tracking.
- Hilfe- und Datenschutz-Seite in der App (Optionen),
  Datenschutz-Text unten als Grundlage für die
  Store-Angabe.
- Signierte GitHub-Releases mit SHA256; CI mit Lint,
  Tests, Coverage, Trivy-Scan, SBOM und CodeQL
  (siehe `docs/PIPELINE.md`).

## Noch offen vor Einreichung

1. **Screenshots:** echte Geräte-Screenshots (Home,
   Wusel, Lobby mit Modus-Bildkarte, Spiel, Podium,
   Album, Optionen) nach
   `fastlane/metadata/android/<sprache>/images/phoneScreenshots/`
   legen – aus CI-Screenshot-Artefakten auswählen und
   sichten, keine Platzhalter einreichen.
2. **Gradle Wrapper:** einmalig erzeugen und einchecken
   (binäre JAR, nicht per Text-Snapshot pushbar), CI auf
   `./gradlew` umstellen – F-Droid baut aus dem Quellcode.
3. **Update-Verhalten:** Store-Build ohne GitHub-
   Updatecheck, GitHub-Build behält ihn (letzter Schritt).
4. **Kategorien/Kontakt** im F-Droid-Rezept final
   festlegen (z. B. Games, Kids), Anti-Features prüfen
   (keine erwartet).
5. Reproduzierbarer Build und Ziel-API-Plan prüfen.

## Datenschutz-Kurztext (Store)

Wuselfang speichert alle Daten lokal auf dem Gerät
(Name, Aussehen, Punkte, Sticker, Einstellungen,
Kinderprofile). Kein Konto, kein Server, keine Werbung,
kein Tracking. Zum Mitspielen sendet die App im
gleichen WLAN Name, Aussehen und Status an die anderen
Geräte; Online-Wusel sind abschaltbar. Höchstens
einmal täglich eine anonyme Update-Prüfung bei GitHub.
