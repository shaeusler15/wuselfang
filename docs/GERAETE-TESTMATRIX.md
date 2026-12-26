# Geräte-Testmatrix

Stand: 26.12.2026, App-Version 0.20.0 (QA-Quick-Wins).
Zweck: Vor Store-Release und bei WLAN-/Layout-Änderungen
gezielt auf echten Geräten prüfen, was Emulator und
Unit-Tests nicht zeigen (NSD, UDP-Broadcast, Gäste-WLAN,
große Schrift, echte Daumen).

## Geräte

| Gerät | Warum | Pflicht-Checks |
|---|---|---|
| Honor Magic V3 (Foldable, Simon) | Hauptgerät, geschlossen + offen | Lobby, Spiel, Tabs/Panorama, Daumenzone |
| Altes Samsung, kleine Auflösung, große Systemschrift („OPA“) | Layout-Grenzfall | Home/Wusel/Album/Optionen ohne Abschneiden, Tab-Labels einzeilig, Touch-Ziele ≥ 48 dp |
| Google Pixel 7 | Reconnect-Fall v0.18.4 | Halb offene Verbindung, „Verbindung wackelt“, Wiedereinstieg als Läufer |
| Tablet / großes Display (≥ 600 dp) | Zwei-Daumen-Layout | Arena, Lobby, Podium, Querformat |
| Kleines Display, große Anzeigengröße | Wenige dp Breite | Info-Icons statt Scrollwand, „Update“ statt Langtext |
| Ältestes verfügbares Android (minSdk 26) | Kompatibilität | Start, Spiel, Sounds, keine Abstürze |

## Spielerzahlen und Netz

| Szenario | Prüfen |
|---|---|
| 2 Spieler (Duell, auch 1 Bot) | Fänger-Vergabe, Reconnect, Podium |
| 6 Spieler | Standard-Familie, Ping-Anzeige, Arena-Größe |
| 12 Spieler (Maximum) | 3 Fänger, Performance, Hitze, Akku, Namensliste |
| Gleiches Heim-WLAN | Erstellen/Beitreten über Liste, Online-Wusel |
| Hotspot eines Handys | Beitritt ohne Router, Raumcode |
| Gäste-WLAN mit Client-Isolation | Ehrliche Hilfe-Texte, Raumcode/IP als Fallback |
| Weit weg vom Repeater | Ping-Ampel gelb/rot, Lag-Gefühl, Reconnect |
| Host verlässt / App weggewischt | Klare Meldung, kein Hängen (Host-Migration ist eigener Schritt) |
| Versionsmischung alt/neu | Alte Clients spielen mit, neue Felder werden ignoriert |

## Barrierefreiheit (v0.20.0)

- TalkBack: Rolle, Fang, Befreiung, Bombe, 30/10 s
  Restzeit und Rundenende werden angesagt.
- Weniger Bewegung an: kein Konfetti/Partikel-Blinken,
  Hintergrund still; System-Animationen aus gewinnt immer.
- Live-Rang aus: keine Rang-Pille im Spiel, Podium normal.
- Große Schrift + große Anzeige: Optionen, Lobby und
  Modus-Bildkarte ohne abgeschnittene Texte.

## Ablauf je Release-Kandidat

1. CI grün: Build, Quality (Lint/Tests/Coverage),
   Security (Trivy), CodeQL, Emulator 4 Shards.
2. Screenshot-Artefakte der CI sichten (Pflicht-Review,
   keine Golden-Vergleiche).
3. Mindestens Foldable + OPA-Gerät + 2-Spieler-WLAN-Test.
4. Ergebnis hier mit Datum/Version notieren, Fehler als
   Issue/PR statt nur im Chat.
