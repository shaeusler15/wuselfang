# Wuselfang – Spezifikation

Stand: 2026-12-23 (Eltern-/Kinder-Modus MVP, v0.7.0) · Arbeitstitel „Wuselfang“ (von Simon bestätigt) ·
Ton: niedlich-kindlich (Simon, 2026-12-18) · SDLC Phase 1–3

## Phase 1: Discovery (Zusammenfassung)

- Native Android-App: Fangen spielen als Multiplayer, nur im gleichen
  lokalen Netzwerk („offline“, kein Server, kein Konto, kein Internet nötig).
- Spieler geben einen Namen ein, gestalten eine niedliche Figur und betreten
  ein rundes Spielfeld, das mit der Spielerzahl wächst.
- Entschieden (Simon, 2026-12-18): Alle fünf Modi kommen rein –
  Klassisch, Infektion, Versteinern, Kronenklau, Bombenfangen.
- Leitprinzip: Niemand scheidet aus und schaut zu.

## Phase 2: Requirements

### Zielgruppe / Nutzungssituation

- Gruppe im selben Raum (Freunde, Jugendgruppe, Familie), 3–12 Spieler.
- Spontanstart: App öffnen, Name/Figur steht schon, Lobby beitreten, los.
  Ziel: unter 30 Sekunden vom App-Start bis zur ersten Runde.

### User Stories

1. Als Spieler möchte ich Name und Aussehen meiner Figur einmal einstellen,
   damit ich bei jedem Spiel sofort erkennbar bin (lokal gespeichert).
2. Als Host möchte ich ein Spiel erstellen und Modus/Rundendauer wählen,
   damit die Gruppe ohne Diskussion starten kann.
3. Als Spieler möchte ich offene Spiele im WLAN automatisch sehen und mit
   einem Tipp beitreten (Fallback: 4-stelliger Raumcode / manuelle IP).
4. Als Spieler möchte ich mich mit Joystick + Dash präzise bewegen,
   damit sich Fangen fair und direkt anfühlt.
5. Als Gruppe möchten wir Modi wechseln (oder Party-Mix), damit es über
   viele Runden abwechslungsreich bleibt, inkl. Gesamtrangliste.
6. Als Spieler möchte ich jederzeit ein-/aussteigen können, ohne dass die
   Runde für alle abbricht.

### Screens

1. **Start/Profil:** Name, Figur-Editor (Körperfarbe/-form, Ohren/Hörner,
   Augen, Mund, Accessoire), Buttons „Spiel erstellen“ / „Spiel beitreten“,
   „Mit Bots üben“.
2. **Lobby:** Spielerliste mit Figuren, Host-Einstellungen (Modus inkl.
   Party-Mix, Rundendauer 60/90/120 s oder Endlos, Spielerlimit),
   Raumcode-Anzeige, Start-Button (Host).
3. **Spiel:** Rundes Feld (immer komplett sichtbar), Figuren mit Namen,
   Joystick, Dash-Button mit Cooldown-Anzeige, Timer, Punktestand,
   Modus-Hinweis („Du bist der Fänger!“).
4. **Rundenende:** Podium/Rangliste, „Nochmal“ (gleiche Lobby),
   „Modus wechseln“, „Lobby verlassen“.

### Gemeinsame Spielregeln (alle Modi)

- 3–12 Spieler (2 = Duell/Training mit kleinerem Feld, Bots auffüllbar).
- Feldradius wächst mit sqrt(Spielerzahl), weiche Animation bei Änderung;
  beim Schrumpfen werden Spieler sanft nach innen geschoben.
- Analog-Joystick (Seite einstellbar), Dash für alle: kurzer Sprint,
  4 s Cooldown. Fänger ca. 6 % schneller (verhindert Endlos-Kiten im Kreis).
- Fang bei Berührung (großzügiger Radius), Entscheidung nur durch Host.
- Nach Fang: Schrecksekunde 1,2 s (neuer Fänger langsamer),
  Immunität 3 s (alter Fänger), Haptik + Sound.
- Späteinsteiger: Spawn am Rand, 3 s Immunität, Startpunkte = Median.
- Verlässt der Fänger (oder Kronen-/Bombenträger) das Spiel, wird die
  Rolle zufällig neu vergeben; Runde läuft weiter.
- Punkte werden modusübergreifend vergleichbar vergeben (Basis ~90 s
  Runde), damit Party-Mix eine faire Gesamtrangliste ergibt.

### Modi im Detail

1. **Klassisch:** 1 Fänger (ab 7 Spielern 2, ab 13 Spielern 3),
   Rollenwechsel bei Fang. Punkte: 1/s als Nicht-Fänger, 15 pro Fang.
   ✅ Sprint 1/2.
2. **Infektion:** Gefangene werden Fänger, bis einer übrig bleibt
   (gewinnt + Bonus). Punkte für Überlebenszeit und Infektionen.
   ✅ Sprint 3 (v0.3.0): 15/Infektion, letzter Läufer +30,
   Schrecksekunde für frisch Infizierte, Späteinsteiger als Läufer.
3. **Versteinern:** Gefangene erstarren; Mitspieler befreien durch
   Berührung. Fänger gewinnt, wenn alle versteinert sind; sonst gewinnen
   die Läufer bei Zeitablauf. Punkte fürs Befreien und Versteinern.
   ✅ Sprint 3 (v0.3.0): 15/Versteinern, 10/Befreiung, Befreite
   2 s immun, alle versteinert Fänger +30, freie Läufer bei
   Zeitablauf +10, Läufer-Bots befreien wenn sicher.
4. **Kronenklau:** Kronenträger sammelt Punkte pro Sekunde, Berührung
   klaut die Krone (kurze Klauschutz-Immunität 1 s). Träger minimal
   schneller oder Extra-Dash als Ausgleich.
   ✅ Sprint 4 (v0.4.0): Träger 2/s, andere 0/s, Klau +5 mit
   Fang-Effekt des Klauenden, Ausgleich = Träger 4 % schneller
   (entschieden), Podium mit Kronenzeit/Klau-Aktionen.
5. **Bombenfangen:** Bombenträger gibt die Bombe per Berührung weiter;
   Countdown (zufällig 20–35 s, nur grob sichtbar als Blinkfrequenz).
   Bei Explosion: Punktabzug für Träger, neue Bombe, niemand scheidet aus.
   ✅ Sprint 4 (v0.4.0): Weitergabe +5 mit Fang-Effekt, 0,8 s
   Rückgabe-Schutz, ohne Bombe 1/s, Träger 0/s und 6 % schneller,
   Explosion −20 (nie unter 0, entschieden), 💣-Animation,
   Schrecksekunde, neue Bombe an zufälligen anderen Spieler.
6. **Party-Mix:** Modus wechselt jede Runde automatisch, Gesamtrangliste.
   ✅ Sprint 4 (v0.4.0): Zufallsrotation der fünf Modi ohne
   direkte Wiederholung (entschieden), Runden- + Gesamtrangliste
   auf dem Podium, nächster Modus angekündigt, Späteinsteiger
   mit Median-Gesamtpunkten, „Zur Lobby“ setzt die Party zurück.

### Modifier (einzeln zuschaltbar, mit jedem Modus inkl. Party-Mix)

Implementiert in v0.6.0 (Simon: „Alle vier“, 2026-12-23), inkl.
UI-Schalter in Spiel-Einstellungen/Host-Lobby, Arena-Anzeige,
Sounds/Haptik: Auswahl als `ModifierSettings` (Maske für Persistenz in
ProfileStore und Protokoll-Zusatzfelder in Lobby/Start/Snapshot,
abwärtskompatibel – alter Host/Client = keine Modifier, alte Clients
sehen Insel/Hindernisse/Sternchen nicht, das schrumpfende Feld aber
schon, weil der Snapshot den aktuellen Feldradius trägt).

1. **Schrumpfendes Feld 🌀:** Ab Halbzeit schrumpft der Feldradius
   weich auf 55 % am Ende (`ShrinkingField.factorAt`, reine Funktion).
   Figuren werden sanft nach innen geschoben, niemand scheidet aus,
   Späteinsteiger spawnen im aktuellen Feld, Bots respektieren den
   aktuellen Rand.
2. **Freimal 🏝️:** Helle Insel, pro Runde zufällige Position (nicht
   am Rand/Mitte-Spawn). Draufstehen: max. 3 s Schutz (nicht fangbar/
   infizierbar/versteinbar, Krone nicht klaubar, keine Punkte, keine
   Bomben-Weitergabe, Bombe tickt weiter), danach Schutz weg +
   sanfter Schubs raus + 2 s Abklingzeit. Versteinerte auf der Insel
   können befreit werden. Bots nutzen die Insel bei naher Gefahr und
   verlassen sie rechtzeitig.
3. **Hindernisse 🌳:** 2–4 Bäume/Steine nach Spielerzahl, zufällige
   Positionen mit Mindestabständen (Rand/Mitte/Freimal/untereinander).
   Kreis-Kollision mit Gleiten an der Kante, auch im Dash; Bot-
   Steering tangential um Hindernisse. Bei aktivem Schrumpfen werden
   Insel/Hindernisse im Endradius platziert, damit sie im Feld bleiben.
4. **Power-ups ⭐:** Alle ~15 s ein Sternchen an freier Position
   (nicht in Hindernis/Freimal), max. 1, verschwindet nach ~10 s.
   Zufällig Turbo-Schuh 👟 (5 s +25 %), Schutzschild 🛡️ (nächster
   Fang/Infektion/Versteinern/Kronenklau prallt einmalig ab, kein
   Rollenwechsel, 1,5 s Schutz danach; Bombe blockt er nicht) oder
   Doppelpunkte ✨ (10 s; zählt für alle positiven Punkte im Fenster
   inkl. Rundenende-Boni, nicht für Explosionsabzug/Median-Start).
   Bots sammeln ein, wenn nah und nicht in akuter Flucht/Jagd.

5. **Naschen 🍓 (v0.9.0, Simons Idee nach slither.io):** Laufend
   spawnen Leckereien ungleichmäßig (einzeln + kleine Häufchen,
   Ziel-Anzahl `10 + 2×Spieler`, 12–36; Lebensdauer 16–30 s;
   nicht auf Freimal/Hindernissen, nicht direkt auf Figuren).
   Beere 🍓 1 Punkt (55 %), Apfel 🍎 2 (30 %), Keks 🍪 3 (15 %),
   Punkte sofort beim Darüberlaufen, Plopp + Punkte-Popup.
   Selten (alle ~24 s, max. eins in der Arena) ein besonderes
   Item: Goldbeere ✨/Torte 🎂, 10 Punkte sofort beim Aufheben,
   danach sichtbar getragen (goldener Doppel-Ring + Badge,
   Minimap/Rand-Pfeil im Zoom). **Fallenlassen** bei: Fang/
   Infektion/Versteinern (Opfer), Kronenklau (Opfer), Bomben-
   Übergabe (Empfänger), Bomben-Explosion (Träger), Spieler geht.
   Nicht bei Befreien oder Schild-Abpraller. Gefallenes Item
   bleibt 14 s klaubar liegen, Klau gibt 5 Punkte, der Verlierer
   ist 2,5 s gesperrt und verliert keine Punkte. Versteinerte und
   Freimal-Geschützte naschen nicht, Doppelpunkte verdoppeln.
   Bots naschen bei nahen Leckereien ohne akute Flucht/Jagd und
   jagen Item-Träger bevorzugt. Fang bleibt 15 Punkte, Naschen
   ist Zusatz (Balance-Simulation in `SnackCameraTest`).
   Podium-Statistik + Titel (🍓 Nasch-Profi, ✨ Gold-Nascher),
   Sticker (Erste Leckerei, Nasch-Profi 50, Gold-Nascher,
   Item-Klauer). Protokoll: Snacks + getragenes Item als
   Zusatzfelder im Snapshot, Events SNACK/TREAT/DROP – alte
   Clients sehen kein Futter, das Spiel läuft weiter.

### Kamera pro Spieler (v0.9.0)

Einstellung „Kamera: Totale 🗺️ / Nah dran 🔍“ (Einstellungen,
persistiert, Standard Totale), auch im Spiel über kleinen Knopf
unten in der Mitte umschaltbar. Nur lokale Ansicht, Simulation/
Protokoll unverändert. Nah dran: Sicht-Radius 45 % des
Basisradius (28–48 Welt-Einheiten), Kamera folgt der eigenen
Figur exponentiell geglättet (Sprünge > 35 Einheiten schnappen),
Arena-Rand/Hindernisse/Insel/Futter korrekt im Ausschnitt,
außerhalb der Arena dunkler. Orientierung: Minimap oben links
in der Arena (Spieler-Punkte in Figurenfarbe, Fänger/Bombe rot,
Item-Träger golden, eigene Figur weiß/größer, besonderes Item
als ✨), Rand-Pfeile zu Fängern/Bombe (rot) und Item-Trägern
(golden) außerhalb des Bildes. Reine Logik in `core/Camera.kt`
(Transformation Welt↔Bildschirm, Glättung, Minimap-Anteile,
Rand-Pfeil), Tests in `SnackCameraTest`. Funktioniert Handy
hoch/quer, Foldable auf/zu, alle Modi/Extras.

Ab v0.18.5: Arena als Hochformat-Rechteck 2:3 statt Kreis,
füllt den Bildschirm zwischen HUD und Daumenzone; 2,5D-Ansicht
„Schräg“ entfernt (gespeicherte Auswahl → Totale), Kamera-Knopf
Totale → Nah dran → 3D.
Dazu **Tab-Navigation** unten wie Magic Sort (🏠 Home,
🎨 Figur, 🏆 Album, ⚙️ Optionen ganz rechts, Wischen
wechselt Tab, `core/Tabs.kt` + HorizontalPager;
Spiel-Einstellungen/Eltern/Lobby/Spiel bleiben eigene
Seiten mit Zurück unten) und **Test-Pipeline**:
parametrisierte Kombinations-Unit-Tests (alle Modi × alle
32 Extra-Kombis), Emulator-Journeys + Screenshot-Tests in
4 Größen (Außendisplay/Handy/quer/aufgeklappt) nur bei
Release/Bedarf, Abdeckungsliste `docs/TEST-COVERAGE.md`.

### Eltern-/Kinder-Modus (v0.7.0, opt-in; V2 ab v0.17.0)

**Aktueller Stand ist V2 (Familienabsprache)**, siehe
Abschnitt „Eltern-Modus V2 + Kinderzimmer-Panorama
(v0.17.0)“ am Ende und `docs/ELTERN-MODUS-KONZEPT-V2.md`.
Der folgende Text beschreibt den V1-MVP als Historie.
Implementiert als MVP, Konzept + Challenge-Runden in
`docs/ELTERN-MODUS.md`, iOS-Beratung in `docs/IOS.md`. Keine
Monetarisierung, Normalspiel ohne Eltern-Modus unverändert,
Netzwerk-Protokoll unverändert (Regel gilt nur auf dem eigenen
Gerät).

- Eltern-PIN (setzen/ändern, gesalzen gehasht, Fehlversuch-
  Verzögerung), Kinderprofile (Name, Figur, Guthaben in Minuten,
  optionale Kind-PIN, Basisminuten, Tagesmaximum, Verlauf).
- Aufgaben: Vorlagen + eigene, Minutenwert, einmalig/täglich/
  wöchentlich, Kind markiert erledigt, Eltern genehmigen/ablehnen,
  Auto-Genehmigung pro Aufgabe, „Alle genehmigen“, +15-Minuten-
  schenken und Korrektur.
- Kind-Ansicht: Profilauswahl beim Start, Name/Figur aus Profil,
  Guthaben + Aufgaben, freundlicher Aufgaben-Bildschirm bei
  leerem Guthaben.
- Session nur mit ≥ 5 Minuten effektivem Guthaben, neue Runde
  solange > 0, laufende Runde immer zu Ende, Timer sekundenweise
  (monotone Vordergrund-Zeit in Spiel-Screens), Warnungen 5/1 Min.
- Tageswechsel: Basis einmal pro Tag, Verbrauch zurückgesetzt,
  wiederkehrende Aufgaben wieder verfügbar. Persistenz lokal
  (`data/ParentModeStore`, Kernlogik `core/ParentMode.kt`).

### Nicht-funktionale Anforderungen

- Kein Internet, kein Konto, keine Cloud; alle Daten lokal.
- Funktioniert im Heim-WLAN und im Handy-Hotspot (Park/Zug-Szenario).
- Flüssig auf Mittelklasse-Geräten: 60 fps Rendering, Simulation 30 Ticks/s.
- Robust bei Verbindungsabbrüchen: Reconnect in laufende Runde möglich.
- Deutsch als UI-Sprache (Englisch später möglich), große Touch-Ziele,
  Rollen nicht nur über Farbe erkennbar (Symbol + Form).

### Out of Scope (V1)

Online-Multiplayer über Internet, Accounts, Chat, iOS (Beratung in
docs/IOS.md, Entscheidung offen), Skins-Shop, globale Ranglisten,
Monetarisierung.

## Phase 3: Architecture & Design

### Stack

- Kotlin + Jetpack Compose (wie Soundboard/Surprisly), Canvas-Rendering
  für die Arena, kein Game-Engine-Framework nötig.
- Build/Release über GitHub Actions (Debug-APK je Push, später signiertes
  Release + MIT wie beim Soundboard).

### Module

- `profile`: Name + Figur-Konfiguration, lokale Persistenz (JSON).
- `game-core`: Reine Spiellogik ohne Android-Abhängigkeiten –
  Simulation (Positionen, Kollision, Feld), Spielerzustände
  (normal/Fänger/versteinert/Krone/Bombe/immun), Modus-Regelwerke als
  austauschbare Klassen mit Hooks `onTouch(a, b)`, `onTick(dt)`,
  `isRoundOver()`, Punktevergabe. Dadurch unit-testbar und von Bots
  und Netzwerk gleichermaßen nutzbar.
- `bots`: Einfache KI (fliehen/jagen mit Reaktionsverzögerung und Fehlern,
  Schwierigkeit einstellbar) für Training und Tests.
- `net`: Discovery + Transport (siehe unten), Protokoll als JSON-Nachrichten
  mit Versionsfeld.
- `ui`: Screens, Arena-Rendering mit Interpolation, Joystick/Dash,
  Sounds (synthetisiert, keine Audiodateien), Haptik.

### Netzwerkmodell: Host-autoritativ

- Der Host simuliert das Spiel (30 Ticks/s) und entscheidet Fänge/Punkte.
  Clients senden nur Eingaben (Joystick-Vektor, Dash) und rendern den
  Zustand mit Interpolation zwischen Snapshots (20/s).
- Vorteile: kein Desync-Streit, Cheating praktisch ausgeschlossen,
  Logik nur einmal vorhanden. Host-Vorteil durch kleine LAN-Latenz
  vernachlässigbar; Fang-Radius großzügig.
- Discovery: mDNS/NSD im LAN (`_wuselfang._tcp`), Anzeige offener Lobbys
  mit Host-Name, Spielerzahl, Modus. Fallbacks: Raumcode (leitet auf
  Host-IP/Port) und manuelle IP-Eingabe – wichtig bei WLANs mit
  Client-Isolation (Gäste-WLAN!) oder blockiertem Multicast.
- Transport: WebSocket (TCP) für Lobby, Ereignisse und Snapshots –
  im LAN schnell genug und deutlich einfacher als UDP mit eigener
  Zuverlässigkeit. Protokollnachrichten u. a.: `hello` (Name, Figur,
  Version), `lobbyState`, `startRound`, `input`, `snapshot`,
  `event` (Fang, Befreiung, Explosion …), `roundEnd`, `ping/pong`.
- Verbindungsabbruch: Client reconnectet automatisch (gleiche Spieler-ID),
  Figur bleibt kurz als „Geist“ stehen; Host-Wechsel (Migration) ist
  V1-nice-to-have, sonst endet die Runde mit klarer Meldung.

### Datenmodell (Kern)

- `PlayerProfile(name, figure: FigureConfig)`
- `FigureConfig(bodyColor, bodyShape, ears, eyes, mouth, accessory)`
- `PlayerState(id, pos, vel, role, immuneUntil, score, connected)`
- `GameState(mode, phase, timeLeft, fieldRadius, players)`
- `LobbySettings(mode, roundSeconds, maxPlayers, partyMix)`

### Teststrategie

- Unit-Tests für `game-core`: Fang/Immunität, jeder Modus (Rollenwechsel,
  Infektion bis zum Letzten, Befreiung, Kronenklau-Schutz, Bomben-Timer),
  Feldskalierung, Punkte.
- Bot-gegen-Bot-Simulationen als Balance-Check (z. B. Fangrate in Klassisch).
- Manueller LAN-Test mit 2–3 Geräten ab Sprint 2.

### Sprintplan

1. **Sprint 1:** Projektgerüst, Profil/Figur-Editor, Arena + Steuerung,
   Klassisch lokal gegen Bots. Ziel: Spielgefühl beweisen.
2. **Sprint 2:** Lobby, Discovery, Host/Client, Klassisch im LAN.
3. **Sprint 3:** Infektion + Versteinern, Punkte/Podium.
   ✅ Erledigt in v0.3.0 (2026-12-21), inkl. Modusauswahl
   (Training + Host-Lobby), Endgrund auf dem Podium und
   persönlichem Fang-Effekt (Simons Wunsch; v0.3.1: jedes der
   12 Emojis mit eigener Signatur-Animation statt generischer
   Stile – 💣 Explosion, 😍/💖 Herz-Umarmung, 🎉 Konfetti usw.):
   Infektion 15/Infektion, letzter Läufer +30; Versteinern
   15/Versteinern, 10/Befreiung, alle versteinert Fänger +30,
   freie Läufer bei Zeitablauf +10. Befreiung zeigt den Effekt
   des Befreiers dezenter (weniger Partikel).
4. **Sprint 4:** Kronenklau + Bombenfangen, Party-Mix + Gesamtrangliste.
   ✅ Erledigt in v0.4.0 (2026-12-22), inkl. Modusauswahl für alle
   sechs Einträge, Fang-Effekten bei Klau/Weitergabe und
   abwärtskompatiblen Protokoll-Zusatzfeldern (Party-Felder,
   Bomben-Dringlichkeit, neue Events).
5. **Sprint 5:** Sounds/Haptik, Feinschliff, Release-Setup (signierte APK,
   README für Nicht-ITler, MIT).
   ✅ Sounds/Haptik/Polish erledigt in v0.5.0 (2026-12-23):
   synthetisierte Sounds ohne Audiodateien/Dependencies
   (AudioTrack, Definitionen als reine Daten in core/Sounds.kt),
   jeder der 12 Fang-Effekte mit eigener Signatur-Melodie,
   Ereignis-Sounds (Befreien, Krone, Bombe weiter/explodiert/
   tickt dringend nur für Träger, Dash, Countdown, Podium,
   letzte 10 s, Klick), fremde Ereignisse leiser, Rate-Limit
   pro Sound, kein Sound im Hintergrund. Vibrationsmuster
   (selbst gefangen stärker, Explosion lang), Schalter
   „Sounds 🔊“/„Vibration 📳“ auf dem Startbildschirm,
   persistiert, Default an, wirken sofort. Polish:
   Start-Countdown „3…2…1…Los!“ in Training/Host/Client
   (Simulation startet erst danach, Protokoll-Zusatzfeld,
   alte Clients sehen stehende Arena), Podium mit
   Konfetti-Regen + Jingle, Arena-Wiese weicher mit
   Blümchen/Grasbüscheln am Rand, App-Icon mit Krone
   ergänzt (war schon eigenes Wusel-Icon), Versionsanzeige
   v0.5.0 auf dem Startbildschirm. Dazu (Simons Ergänzungen
   zur selben Version): UI-Konzept komplett entrümpelt –
   Startbildschirm nur Figur/Name, drei Einstiege („Figur
   gestalten 🎨“, „Spiel-Einstellungen ⚙️“, „Einstellungen“)
   und große Spiel-Buttons unten; Host-Lobby-Einstellungen
   als aufklappbare Karte mit Zusammenfassung, Start fest
   unten. Joystick-Standard rechts (Dash links) mit
   einmaliger Migration gespeicherter Alt-Auswahl auf
   rechts, danach bleibt die eigene Auswahl. Live-
   Platzierung oben im Spiel (Platz/Punkte, Platz 1 👑,
   Pulsieren bei Wechsel, Gleichstand = gleicher Platz,
   Party-Mix zusätzlich Gesamt-Platz aus bisherigen
   Gesamt- + Rundenpunkten, Späteinsteiger Median).
   ✅ Release-Setup erledigt (Simon, 2026-12-23):
   signierte Release-APK über GitHub Releases mit festem
   Download-Link (`wuselfang.apk` + `wuselfang-<version>.apk`),
   laienfreundliche README mit Download-Button/QR-Code,
   MIT-Lizenz. Erstes Release v0.5.0; Wechsel von Debug auf
   Release erfordert einmaliges Deinstallieren.

### Risiken / offene Punkte

- Gäste-WLAN mit Client-Isolation verhindert LAN-Spiele → Raumcode hilft
  nicht, Hotspot-Szenario in der App erklären.
- Android-Berechtigungen/Energiesparen können Hintergrund-Host killen →
  WakeLock während der Runde, Vordergrund-Hinweis.
- Balance (Fänger-Speed, Dash-Cooldown, Feldgröße) braucht Spieltests;
  Werte als Konstanten zentral pflegen.
- Entschieden (Simon, 2026-12-18): Ton niedlich-kindlich, Arbeitstitel
  „Wuselfang“ passt. Offen: finaler App-Name, Repo-Name (Vorschlag:
  `shaeusler15/wuselfang`).


### Design-Überarbeitung warm (v0.10.0)

Simons Wunsch: Magic Sort fühlt sich wärmer an, Wuselfang
wirkte noch kalt. Umgesetzt als warmes Design-System
(`core/Design.kt` WarmPalette + `ui/WarmDesign.kt`):
Creme/Pfirsich/Honig/Wiesen-Grün statt Grau, runde Formen,
weiche Schatten, Knöpfe mit 3D-Kante die beim Drücken
federt (sofortiges Feedback), Tab-Icons hüpfen, Home als
Herzstück (Figur auf warmer Bühne mit Farbverlauf,
Sprechblase in Pfirsich, ein klarer Haupt-Knopf grün,
Beitreten Honig, Üben ruhig), Karten cremefarben mit
farbigen Icon-Kreisen je Bereich (Wiedererkennung durch
Farbe/Icon statt Text), große Touch-Ziele ≥ 56 dp in der
Daumenzone, keine Sackgassen (Tabs/Zurück immer sichtbar),
Kontrast Tinte-auf-Creme ≥ 7:1 per Test geprüft.
Screenshot-Tests zeigen Home/Arena in 4 Größen als Beleg.


### Echtes 3D als vierte Ansicht (v0.11.0)

Simons Entscheidung: Schrägansicht zuerst, danach in Ruhe
echtes 3D als vierte Kamera-Option pro Spieler, im selben
Spiel/Simulation/Protokoll (kein Engine-Wechsel, kein
zweites Spiel). Eigener Software-3D-Renderer auf Canvas
(`core/ThreeD.kt` Kamera-/Projektions-Mathe rein und
getestet, `ui/ThreeDArena.kt` Zeichnen mit Maler-
Sortierung): Arena als 3D-Wiese mit Ringen, Figuren als
schattierte 3D-Körper in Spielerfarben mit Ohren/Hörnern/
Fühlern, Accessoire-Emoji, Gesicht, Fänger-Schal, Namen als
Schilder, Bäume mit Stamm/Krone, Steine, Insel mit Palme,
Leckereien/Items als schwebende Billboards mit Schatten,
goldener Ring am Item-Träger. Kamera hinter/über eigener
Figur, Heading geglättet (kein Ruckeln/Schwindel), HUD/
Steuerung unverändert (inkl. Feld-Touch), Minimap +
Rand-Pfeile wie im Zoom. Kein OpenGL nötig = läuft auf
jedem Gerät, Fallback eingebaut; Performance: nur wenige
Dutzend Polygone/Kreise pro Bild, auch Mittelklasse ok.
Ehrlich Prototyp-Anteil: Figuren sind schattierte Kugeln
mit Billboards statt modellierter Meshes, keine Texturen/
Schattenwurf-Lichtberechnung – niedlich und lesbar statt
realistisch.


### Lifetime-Punkte (v0.11.0, Simons Wunsch 2026-12-24)

Nach jeder Runde zählen die eigenen Rundenpunkte dauerhaft
aufs Lebenszeit-Konto (pro Kind/Profil bzw. lokal, KidStore,
rückwärtskompatibel). Podium: Sterne/Münzen fliegen zum
Konto-Zähler, Hochzähl-Animation (ease-out, 1,9 s), Jubel-
Sound + Haptik, „+X Punkte aus dieser Runde“. Konto-Stand
auf Home (Album-Zeile) und im Album sichtbar. Meilensteine
100/1.000/10.000 als Sticker. Bots sammeln nicht aufs
eigene Konto; nur eigene Punkte. Keine Monetarisierung/
Shop-Währung. (Von Simon für v0.10.0 gewünscht, kam nach
dessen Release an, daher in v0.11.0 umgesetzt.)


### Sitzungs-Erkennung (v0.11.0, Simons Wunsch 2026-12-24)

Erste Runde mit mindestens zwei echten Menschen (Host/
Client) startet automatisch eine Sitzung; Bot-Training
allein nicht (Sitzung = gemeinsam). Lücke < 10 Min hält
sie am Leben, längere Pause/App-Schließen beendet sie
(neue Runde startet frisch). Kumuliert nur Wesentliches
pro Spieler: Gesamtpunkte, Siege, Fänge, Naschereien,
Runden + Sitzungsdauer; Dazukommen/Gehen sauber (Summen
bleiben stehen). Podium zeigt kompakte Sitzungs-Karte mit
Mini-Rangliste, nicht überladen. Lokal persistiert
(SessionStore) für Familien-Anbindung. Abschluss-Karte am
Sitzungsende: seit v0.12.0 auf Home (Sieger, Dauer,
Runden, Gesamtpunkte), wegwischbar/✕, nur einmal.
(Von Simon für v0.10.0 gewünscht, kam nach dessen Release
an, daher in v0.11.0.)

### Easter Eggs (v0.11.1, Simons Wunsch 2026-12-24)

Dezent, kinderfreundlich, stören die Bedienung nicht, in
der App nicht verraten (Sticker-Hinweise bewusst vage):
1. Figur auf Home 5× antippen → Purzelbaum mit Sternchen
   + Sticker 🤸.
2. Figur-Bühne lange drücken → Konfetti-Regen + Sticker 🎊.
3. Mini-Wusel huscht alle 25–50 s über die Bühne,
   Antippen → Kichern/Herzchen + Sticker 🐭.
4. Seltene Sprechblasen-Sprüche mit Augenzwinkern.
5. Tab-Icons hüpfen beim Wechsel (schon v0.10.0).
(Von Simon für v0.10.0 gewünscht, kam nach dessen Release
an, daher v0.11.1 zusammen mit Emulator-Test-Fixes.)


### Update-Hinweis + Test-Lücken (v0.12.0, Simon 2026-12-24)

Die App fragt höchstens einmal am Tag und nur mit
Internet anonym die GitHub-Releases-API nach der neuesten
Version (kein Konto, keine persönlichen Daten). Ist sie
neuer als die installierte, zeigt Home eine freundliche
Karte; ein Tipp öffnet den APK-Download
(`releases/latest/download/wuselfang.apk`), ✕ blendet
diese Version aus. Ohne Internet: still, kein Fehler,
kein Warten – Spielen bleibt komplett offline. Im
Eltern-Modus sehen Kinder den Hinweis nie (nur Eltern,
also bei ausgeschaltetem Eltern-Modus auf Home).
Test-Lücken aus docs/TEST-COVERAGE.md geschlossen:
komplette Eltern-Modus-Emulator-Journey und alle fünf
Modi bis zum Podium als Journey.

### Bugfix Lobby + OPA-Auflösung (v0.12.1, Simon 2026-12-24)

- Host ändert Spielmodus/Extras/Dauer in der Lobby:
  Clients bleiben verbunden und sehen die Änderung
  (Regressionstest über echtes TCP, alle Modi).
- Verbindungsabbruch in der Lobby (WLAN-Wackler,
  Energiesparen): Client verbindet sich automatisch
  wieder (bis 8 Versuche), statt rauszufliegen. Nur
  HostBye/Fehler/eigenes Gehen beendet endgültig.
- Schrift-/Display-Größenwechsel erstellt die Activity
  nicht mehr neu (configChanges), Sitzungen überleben ihn.
- Kleine Displays + große System-Schrift („OPA-Auflösung“,
  Papas Samsung): Home-Bühne/Sprechblase kompakter statt
  Figur abzuschneiden, Tab-Label „Optionen“ einzeilig,
  Knopf-Texte einzeilig, Rest scrollt. Screenshot-Test
  320×560 dp mit fontScale 1,35.

### Flachere Spiel-Buttons (v0.12.2, Simon 2026-12-24)

- Die drei Home-Buttons (Spiel erstellen / beitreten /
  Mit Bots üben) sind flacher: 54/54/50 statt 64/64/58 dp,
  Abstand 8 statt 10 dp – prozentual weniger
  Bildschirmhöhe, Touch-Ziel bleibt ≥ 48 dp, federnder
  Look und Daumenzone unverändert.
- Zufall-Schutz: 🎲 auf Home und im Figur-Editor fragt
  erst („Figur wirklich zufällig ändern? …“,
  Abbrechen/Ändern), danach „Rückgängig“ für die alte
  Figur. Hintergrundmusik standardmäßig aus (einmalige
  Migration schaltet sie aus, danach zählt die eigene
  Einstellung; Schalter bleibt in den Einstellungen).
- Multiplayer-Client-Input: Senden läuft über eigenen
  Thread (Android verbietet Netzwerk auf dem UI-Thread;
  vorher konnten Clients sich nicht bewegen, sahen aber
  den Host laufen).

### Bugfix Fänger + Performance (v0.12.3, Simon 2026-12-24)

- Rollen-Invariante: Jeder Modus hat jederzeit seine
  Sonderrolle besetzt (Klassisch/Infektion/Versteinern
  Fänger, ab 7 Spielern zwei; Krone/Bombe genau ein
  Träger). Flog der Fänger durch einen Abbruch raus und
  kam als Läufer zurück, lief Klassisch vorher ohne
  Fänger – jetzt wird die Rolle neu vergeben.
- Performance: Snapshots und Client-Input 30 statt 20 Hz,
  Broadcast kodiert einmal statt pro Client, keine
  Listen-Allokationen pro Frame im Net-Game-View,
  Text-Messungen (Namen/Badges/Marker) gecacht.
- Versteinern: Sind alle Läufer versteinert (zu zweit
  schon nach dem einzigen Läufer), kurze Feier-Pause
  (2,5 s) statt abruptem Podium; Podium erklärt
  „Alle versteinert!“, Versteinerte sehen den
  Befrei-Hinweis.

### Home aufgeräumt + Soundpakete (v0.13.0, Simon 2026-12-25)

- Home ohne doppelte Knöpfe: Figur/Album/Optionen nur
  unten im Menü (Reihenfolge Home, Figur, Album,
  Optionen). Nur noch „Spiel erstellen“ und „Spiel
  beitreten“; Spiel-Einstellungen als ⚙️-Icon-Knopf
  rechts neben der unteren Zeile (Beitreten). Kein
  „Mit Bots üben“ mehr: Bots nimmt man in der Lobby
  beim Erstellen dazu (Anzahl/Stärke, Startwert aus den
  Spiel-Einstellungen, Änderungen bleiben gespeichert),
  allein gegen Bots ist direkt startbar. Auf Home
  bleiben Bühne, Hinweis-Karten (Update/Sitzung) und
  die zwei Spiel-Buttons.
- Name auf Home nicht änderbar: steht links oben auf der
  Figuren-Bühne (einzeilig, große Schrift schneidet
  nichts ab); Ändern geht im Figur-Bereich.
- Soundpakete (Einstellungen → Ton & Vibration, Antippen
  = Vorschau): 🎈 Echte Kinderstimmen (Standard, kurze
  CC0-Aufnahmen hui/wow/hihihi/Jubel, Quellen in
  `docs/SOUNDS.md`, ca. 52 KB), 🗣️ Hui & Wow
  (Formant-Synthese), 🔊 Klassisch (bisherig), 🐾
  Tierisch. Raum-Tauglichkeit: eigene Ereignisse klar,
  fremde leiser, Rate-Limits, keine Dauer-Sounds.
- Podium: Name, Figur und Statistik bleiben in der
  Auswertung sichtbar, auch wenn ein Spieler nach
  Rundenende die App verlässt (Identität in der
  Rangliste eingefroren, Protokoll rückwärtskompatibel).

### Wusel-Lauf, Foldable-Doppelseiten, Fenster-Tipp (v0.25.2, Simon 2027-01-02)

- Home↔Wusel (Tipp und Wischen, beide Richtungen):
  Doppel-Wusel flitzt mit schnellen alternierenden
  Füßchen, Geisterkopien, Staub und Lande-Squash
  rüber und nimmt drüben Platz (`WuselRunLogic`,
  `ui/WuselRun.kt`, Füße in `drawFigure(runPhase)`).
- Breit (Foldable offen, ≥600 dp breit und ≥480 dp
  hoch): zwei Seiten statt vier – Home+Wusel
  nebeneinander, Wisch zu Album+Optionen
  (`WideTabPages`, `useTwoTabPages`); schmal/quer
  unverändert, leicht rückgängig zu machen.
  Panorama-Position 0,5 bzw. 2,5 (zwischen Bereichen).
- Wintermorgen-Fenster bewegt sich sichtbar und
  foto-nah: Schornsteinrauch, funkelnde Dorffenster,
  Nebelband, Schneeglitzern, stärkeres Wolkenlicht
  und Vogelsilhouetten, kein Cartoon über dem Bild.
- Kinderzimmer draußen im gleichen niedlichen Stil:
  Häuschen mit leuchtenden Fenstern/Rauch, Zaun,
  Blumen/Gras (Frühling/Sommer), Schnee auf Dächern.
- Fenster antippen schaltet Tagesabschnitt
  (Morgen→Tag→Abend→Nacht) und jahreszeitliches
  Wetter weiter (`WindowTapLogic`), nur Sitzung,
  kleines Label; Tipp wird nur beobachtet
  (Initial-Pass, nie konsumiert), Buttons/Scrollen
  bleiben bedienbar. Im Spiel kein Tipp.

### Event-Räume Ostern/Weihnachten (v0.25.1, Simon 2027-01-02)

- Zwei gemalte Event-Räume als Panorama wie
  Kinderzimmer, Tab-Bereiche fest im Bild
  integriert (Home, Wusel Spiegel/Schrank, Album
  Regal, Optionen Werkstatt/Werkzeug), großes
  Fenster Mitte; kein Canvas-Overlay. Fenster-
  Leben dezent und foto-nah statt digital
  (Simon 2027-01-02): Glasscheibe/Wetter, ferne
  weiche Vögel, Wolkenlicht, Lichtatmen über dem
  gemalten Draußen, 75-%-Parallax, Karten 55/96.
- Manuell jederzeit wählbar; Auto-Saison default an
  mit Opt-out „Event-Räume automatisch“ (Ostern
  -14 Tage bis Ostermontag, Weihnachten 1.–26.12.),
  gespeicherte Wahl kehrt danach zurück.
- Binär-Assets vor Snapshot-Push per Web-UI hochladen.

### Wintermorgen-Hintergrund (v0.25.0, Simon 2027-01-02)

- Zehnte Raum-Variante „Wintermorgen“ ❄️ nach Simons
  Neujahrsbild: gemütliches Zimmer, großes Fenster,
  verschneites Dorf im Sonnenaufgang, drei Wusel und
  eine Meise auf der Fensterbank. Schriftzug unten im
  Original für das Asset weggeschnitten (1792×1050
  WebP, Herkunft in `docs/ASSETS.md`).
- Tabs fahren wie beim Kinderzimmer-Panorama als
  75-%-Parallax-Schwenk über das Bild
  (`RoomAssetCamera`/`RoomParallax`); Karten bleiben
  55/96 deckend. Jahreszeiten-Atmosphäre als Wetter-
  Partikel + Glasscheibe über dem gemalten Fenster
  (`paintedWindow`), ohne das gemalte Draußen zu
  übermalen; Weihnachts-/Oster-Girlande wie sonst.
- Binäres Asset: Upload per GitHub-Weboberfläche vor
  dem Snapshot-Push (Text-Snapshot kann kein WebP).

### Raum-Varianten, Glasfenster, Release-Log (v0.24.0, Simon 2026-12-30)

- Release-Log in der App: Optionen → „Was ist neu?“,
  jede Version mit Datum, Titel und lesbaren Highlights,
  neueste zuerst und offen, ältere aufklappbar
  (`core/ReleaseLog.kt`, Test: neuester Eintrag ist die
  laufende Version). Jede neue Version trägt einen
  Eintrag oben ein.
- Landschafts-Hintergründe (Sonnenuntergang/Berge/Wüste/
  Wiese) entfernt. Hintergrund ist immer eine
  Raum-Variante je Zielgruppe: Kinderzimmer (Panorama),
  Jugendzimmer Jungs, Jugendzimmer Mädchen, Wohnzimmer
  (Erwachsene), Großeltern, Gamer-Zimmer, Naturzimmer,
  Babyzimmer, Cool & neutral. Canvas-Räume mit Fenster,
  Vorhängen, Möbeln, weichen Schatten und Tab-Akzent
  (`ui/RoomVariants.kt`), Auswahl als 3er-Gitter mit
  Vorschau in den Optionen. Migration gespeicherter
  Werte: ROOMS→Kinderzimmer, SUNSET→Wohnzimmer,
  MOUNTAINS→Cool & neutral, DESERT→Großeltern,
  MEADOW→Naturzimmer, unbekannt→Kinderzimmer.
- Fenster ist eine echte Glasscheibe (Simons Kritik:
  zu digital/stumpf, keine Scheibe sichtbar):
  diagonale Reflexionsbänder, Glanzstreifen, innerer
  Kantenschatten, Rahmen mit Tiefe und Messinggriff,
  Fensterbank mit Schatten und Schnee im Winter,
  warmes Licht, das in den Raum fällt, Kondenswasser
  mit Tropfen und Wischbogen bei Kälte, Frostfarn im
  Winter, Regentropfen mit Rinnsalen auf der Scheibe,
  nachts spiegelt sich der warme Raum. Draußen
  geschichtet und niedlicher: ferne Hügel, schattierte
  Wolken, Sonnenstrahlen, Mondkrater, Baum mit
  geschichtetem Laub (Blüten/Äpfel/goldene Blätter/
  Schneekappen), Vögel mit Federhaube, Flügelbögen,
  Augenglanz, Füßen und Schatten. Glas-Logik rein und
  getestet (`core/WindowGlass.kt`).

### Räume + Transparenz + Multiplayer-Audit (v0.14.0, Simon 2026-12-25)

- Alle Flächen im Menü leicht transparent (Karten,
  Buttons, Tab-Leiste, Einstellungs-Gruppen), damit der
  Hintergrund besser durchkommt; Lesbarkeit per
  Kontrast-Test auch über dem dunkelsten Raum-Ton
  (`WarmPalette.CARD_ALPHA/TAB_BAR_ALPHA/BUTTON_ALPHA`).
- Neue Hintergrundoption „Räume 🏠" zusätzlich zu
  Sonnenuntergang/Berge/Wüste/Wiese, Auswahl persistiert:
  Jede Menüseite ist ein eigener Raum, beim Durchschalten
  der Tabs betritt man ihn (sanfte Überblendung).
  Home = Bühne mit Vorhang/Lichterkette/Spotlicht,
  Figur = Ankleide mit Spiegel/Kleiderstange,
  Album = Sammelzimmer mit Regal/Albumkarten/Lampe,
  Optionen = Werkstatt mit Lochwand/Zahnrädern/Pult.
  Spiel-Einstellungen und Elternbereich = Werkstatt,
  Aufgaben = Sammelzimmer, Lobby/Spiel ruhig auf der
  Bühne (stark aufgehellt). Eigene Canvas-Zeichnung,
  von Magic-Sort-Screenshots nur inspiriert, keine
  fremden Assets.
- Multiplayer-Audit aller Modi (Klassisch, Infektion,
  Versteinern, Kronenklau, Bombenfangen, Party-Mix,
  Modifier-Kombinationen; Host/Client, Späteinstieg,
  Verlassen/Reconnect in Lobby/Countdown/Runde/Podium,
  Rollen-Invariante, Punkte, Rundenende, Rematch/Lobby,
  Protokoll, Races, Speicher/Performance). Gefunden und
  mit Regressionstests (`AuditV014Test`) gefixt:
  Klassisch behielt zu viele Fänger nach Läufer-Abgang;
  Infektion endete vorzeitig mit Bonus, wenn der Fänger
  oder ein Läufer ging, ohne dass infiziert wurde;
  Versteinern endete ohne Fänger, wenn der Fänger ging
  und alle versteinert waren (jetzt taut einer als
  neuer Fänger auf); Späteinsteiger konnten die Runde
  über 12 Teilnehmer aufblähen (Bots zählen jetzt mit);
  veraltete Client-Eingabe lief ewig weiter (verfällt
  nach 1,5 s); Verbindungen ohne Hello unbegrenzt
  (Cap 24); Party-Gesamtliste verlor Identität
  gegangener Spieler; Client-Reconnect-Zähler wurde
  nach Erfolg nicht zurückgesetzt (8 Abbrüche über die
  Session = Schluss); Sende-Warteschlange unbegrenzt
  (jetzt max. 6, veraltete Eingaben fallen weg);
  Protokoll-Zeilen unbegrenzt lang (Limit 64k Zeichen).

### 3D-Steuerung + Persönlichkeiten (v0.15.0, Korrektur 2026-12-25)

- 3D-Kamera schwenkte zu schnell/unberechenbar und der
  Joystick wirkte weltfest. Vier konfigurierbare Arten
  (Einstellungen + Schnellwechsel im Spiel, persistiert,
  Standard Ruhig): Ruhig 🧭 stark gedämpft mit Totzone
  und Dreh-Begrenzung, Fest 🗺️ feste Ausrichtung,
  Frei 🎥 Wisch dreht Kamera, Zwei Daumen 🎮 wie PUBG
  (links laufen, rechts gucken, Multi-Touch getrennt,
  Dash erreichbar). Eingabe immer bildschirmrelativ
  (Joystick hoch = von Kamera weg), Dash konsistent,
  alle Modi/Extras, Minimap/Rand-Pfeile unverändert.
  Übersicht/Recherche: `docs/3D-STEUERUNG.md`.
- Acht Persönlichkeiten (Fröhlich, Schüchtern, Neugierig,
  Frech, Ruhig, Albern, Verträumt, Mutig) mit eigenen
  Sprüchen und Lieblingstrick; Auswahl im Wusel-Bereich
  („Persönlichkeit“), bewusst (kein Zufall), persistiert,
  im Multiplayer als Verhalten/Text sichtbar (Protokoll
  rückwärtskompatibel). **Korrektur Simon 2026-12-25:
  Die Persönlichkeit bestimmt nur Sprechblasen/
  Animationen/Verhalten, niemals das Aussehen** – Farbe/
  Form/Ohren/Augen/Mund/Accessoires allein aus der
  nutzerkonfigurierten Gestalt. Die Tier-Charaktere aus
  v0.15.0 (Wusel/Hase/Katze/Fuchs/Panda/Frosch/Eule/Dino
  mit eigenen Ohren/Schnauze/Patches) sind entfernt;
  alte Auswahlen/Felder migrieren per Ordinal
  (WUSEL→Fröhlich, HASE→Schüchtern, KATZE→Neugierig,
  FUCHS→Frech, PANDA→Ruhig, FROSCH→Albern,
  EULE→Verträumt, DINO→Mutig). Details:
  `docs/PERSOENLICHKEITEN.md`.
- Niedlicher in 3D/Home/Vorschau: rund, große Augen,
  Wangen, Füßchen, weiche Schattierung, Ohren allein aus
  der Gestalt-Auswahl. Drehbar per Finger (federt zurück, schaut
  einen an), Atmen, Blinzeln, Blick folgt Finger,
  Streicheln macht schläfrig-glücklich (Soundpaket),
  langes Streicheln = Trick, 3× schnell antippen =
  versteckte Reaktion, Begrüßung nach Tageszeit und
  Rückkehr-Freude.
- „Figur“ heißt nutzerseitig überall „Wusel“ (Tab
  Home, Wusel, Album, Optionen; „Dein Wusel“). Zufalls-
  Button auf Home entfernt, im Wusel-Bereich bleibt er
  mit Bestätigung + Rückgängig.
- Home: keine eigene Bühnen-Karte mehr, Wusel steht
  direkt im Raum (Bodenschatten), Name links oben.
- Agenda: Multi-Language inkl. Bayerisch als späteres
  Paket in `docs/AGENDA.md` (jetzt nur Agenda).

### Online-Wusel auf Home (v0.16.0)

- „Online“ = App geöffnet im gleichen WLAN, kein Server/
  Konto/Internet. Presence per UDP-Broadcast im LAN
  (Port 47822, eigenes Protokoll rein in `core/Presence.kt`,
  Android-Teil `net/PresenceService.kt` auf eigenem Thread,
  nie Main-Thread, MulticastLock wie Discovery): Name,
  Wusel-Aussehen wie konfiguriert + Persönlichkeit
  nur als Verhalten (`Protocol.encodeFigure`),
  Version, zufällige Session-ID pro App-Start (eigenes
  Gerät filtern), Status home/lobby/spielt. Nur im
  Vordergrund (Lifecycle), Ruf alle ~4 s mit Jitter,
  Timeout ~12 s mit sanftem Ausblenden, BYE beim
  Hintergrund/Ausschalten. Fremde/kaputte Pakete und
  Fake-Flut werden verworfen/gedeckelt.
- Abschaltbar in Einstellungen → Online-Wusel (Standard
  an, persistiert in ProfileStore, Datenschutz-Hinweis
  „nur dein WLAN, keine Daten nach außen“). Aus = weder
  senden noch sehen. In der Kinder-Auswahl des Eltern-
  Modus wird nichts angekündigt.
- Home: Andere Wusel klein/dezent als NPCs unten auf dem
  Bühnenboden (`core/OnlineWusel.kt`, deterministisch
  testbar: laufen, hüpfen, sich jagen, lachen/winken,
  Paare interagieren), eigener Wusel bleibt Hauptfigur,
  Buttons/Lesbarkeit frei, OPA/klein weniger (max. 4/6/8
  je Breite, Rest als „+n“). Antippen: winkt zurück,
  Karte mit Name/Status + „Spiel erstellen/beitreten“
  (in Lobby/Runde steht Beitreten oben). Leerer Zustand
  dezent als Pille oben rechts („Noch niemand sonst im
  WLAN“), nur wenn eingeschaltet.
- Ehrliche Grenze: nur gleiches WLAN/Hotspot; Broadcast
  kann in manchen Netzen/Gäste-WLANs mit Client-Isolation
  blockiert sein – dann bleibt die Bühne leer, Spielen
  per Raumcode/IP geht wie bisher.

### Kinderzimmer-Hintergrund (v0.16.1, Simon 2026-12-25)

Simon war mit dem Räume-Hintergrund total unzufrieden.
Neu: EIN gemütliches Kinderzimmer statt getrennter
Räume/Bühne. Gleiche Wandfarbe, Holzboden, Fensterlicht
und Girlande durchgehend; Swipe wischt durch denselben
Raum: Home = Kuschel-Ecke (Fenster, Bett/Kissen, Teppich,
Lampe, Bilder, Spielsachen), Wusel = Ankleide-/Spiegel-
Ecke, Album = Sammel-/Bücherregal-Ecke, Optionen =
Schaltzentrale als Spielecke im selben Zimmer.

### Eltern-Modus V2 + Kinderzimmer-Panorama (v0.17.0)

Familienabsprache statt Minuten-Währung (Konzept:
`docs/ELTERN-MODUS-KONZEPT-V2.md`, O1–O6 mit Empfehlung
übernommen):

- **Basiszeit** pro Kind: Minimum 5, Default 10, Maximum
  120 Minuten, jeden Tag neu auf den vollen Wert gesetzt
  (nie addiert), nie als Strafe wegnehmbar, Änderungen
  gelten ab morgen (`pendingBaseMinutes`). Verbrauch
  zuerst Basiszeit, dann Zusatzzeit.
- **Familienbeiträge** („Unsere Beiträge“, Kategorien
  Für mich / Für uns zuhause / Für andere): erledigt →
  Feier + „wartet auf Danke“, Eltern „Danke! 💛“ /
  „Noch nicht ganz“ (ohne Kosten/Verlaufseintrag),
  Vertrauens-Beiträge mit Auto-Danke, Kind-Vorschläge
  („Ich möchte …“) erst nach Eltern-Bestätigung.
  Hausaufgaben nie mit Zusatzzeit.
- **Zusatzzeit optional**: Familien-Schalter, Default aus
  bei Neueinrichtung, Tagesdeckel Default 30 Min./Kind,
  Gutschrift erst beim Danke, vorhandene Zusatzzeit
  bleibt beim Abschalten spielbar. „Zeit schenken“ (+15)
  und Korrektur nur auf Zusatzzeit, mit Verlauf.
- **Absprache**: gemeinsamer Einrichtungs-Flow (PIN →
  Kind → Basiszeit → 2–4 Beiträge wählen → Zusatzzeit-
  Frage → Absprache-Karte „Abgemacht 🤝“), Karte jederzeit
  unter „Unsere Absprache“, freundliche Erinnerung
  höchstens 1× pro Beitrag/Tag nur in der App
  („Ja, gleich“ / „Später“ / „Heute nicht“), optionaler
  wöchentlicher Review im Familienbereich.
- **Regeln**: Session ab 2 Minuten Restzeit, neue Runde
  ab > 0, laufende Runde immer zu Ende; Zeit läuft nur
  noch beim Spielen (Wusel/Album/Absprache zählen nie);
  Tagesmaximum ≥ Basiszeit erzwungen, Erhöhung sofort,
  Senkung ab morgen; Zeit-um = ruhiger Tagesabschluss,
  Wusel/Album/Absprache bleiben besuchbar, Beiträge sind
  nie Bedingung/Ausweg. Zielalter 6–10, darunter
  Begleitung; PIN ehrlich ohne Wiederherstellung.
- **Migration V1→V2** (Codec `V2`, liest `V1`): Guthaben
  wird Zusatzzeit, Basiszeit heute einmalig voll,
  Basis 0 → 5, Aufgaben werden Beiträge (Minuten bleiben
  als Zusatzzeit versprochen, Auto-Genehmigung wird
  Auto-Danke), Zusatzzeit bei migrierten Familien zunächst
  an, Hinweis + Absprache-Angebot im Familienbereich,
  niemand verliert Zeit, PINs unverändert.
- **Kinderzimmer-Panorama**: freigegebenes Bild
  `res/drawable-nodpi/kinderzimmer.webp` (2048×973,
  ~146 KB, Herkunft/Lizenz `docs/ASSETS.md`), EIN Raum
  mit vier Bereichen (Bett/Fenster, Schrank/Spiegel,
  Bücherregal, Spielkonsole), Tabs fahren als Parallax-
  Schwenk mit Faktor 0,75 durchs Panorama
  (`core/Background.kt`: `RoomParallax`,
  `RoomAssetCamera`-Crop je Tab/Zwischenstand).
  Karten-/Tab-Alpha 0,86/0,85: MUTED-Schrift hält
  ≥ 4,5 Kontrast über dunkelstem und hellstem Pixel
  des Bildes (Test in `BackgroundTest`). Canvas-Raum
  bleibt nur Fallback, falls das Asset nicht lädt.
- **Maintenance (risikoarm)**: Backup-Regeln schließen
  Eltern-PIN/Kinderprofile/Erinnerungen aus Cloud-Backup
  und Geräteübertragung aus (`res/xml/backup_rules.xml`,
  `data_extraction_rules.xml`), `networkSecurityConfig`
  verbietet Klartext-HTTP (einziger Internet-Zugriff ist
  die HTTPS-Update-Prüfung; LAN nutzt rohe TCP/UDP-
  Sockets im Heim-WLAN), `.gitignore` schützt gegen
  Keystore-/APK-Commits. Details/Audit:
  `docs/MAINTENANCE-AUDIT.md`.
