# Wuselfang QA- und Persona-Review

Stand: 25.12.2026, App-Version 0.16.1  
Art: Dokumenten-, Code-Struktur- und Test-Review. Kein Code geändert.  
Gelesene Grundlagen: `README.md`, `docs/SPEC.md`, `docs/ELTERN-MODUS.md`,
`docs/PERSOENLICHKEITEN.md`, `docs/LAYOUT.md`, `docs/SOUNDS.md`,
`docs/TEST-COVERAGE.md`, `docs/TECH-DEBT.md`, `docs/AGENDA.md`,
Android-Manifest, zentrale UI-/Netzwerk-/Persistenzdateien und Testbaum.
Lokale Screenshot-Dateien lagen im Repo nicht vor; Screenshot-Tests und
deren Abdeckung wurden anhand der Dokumentation bewertet.

## Kurzfazit

Wuselfang ist technisch und spielerisch schon ungewöhnlich reif:
host-autoritatives LAN-Spiel ohne Konto/Server, fünf Modi plus Party-Mix,
Extras, Bots, vier Kameras, Eltern-Modus, Sticker, Persönlichkeiten,
Online-Wusel, sehr breite automatisierte Tests. Der Ton ist warm,
niemand scheidet aus, es gibt keine Werbung, keine Käufe und keinen
Streak-Druck. Das ist eine starke Basis für F-Droid und später Play.

Die größten Risiken sind nicht mehr „fehlt noch ein Feature“, sondern:

1. **Zielalter und Komplexität:** Die App spricht gleichzeitig
   Vorschulkinder, Grundschulkinder, Teenager, Eltern und Gruppenleiter
   an. Für 4–7-Jährige sind Textmenge, Modi, Extras, Kameras und
   Einstellungen zu viel; für 11–13-Jährige kann die niedliche
   Verpackung dagegen zu kindlich wirken.
2. **Sichtbarkeit im WLAN:** Online-Wusel ist standardmäßig an und
   sendet Name, Aussehen, Persönlichkeit und Status als Broadcast im
   lokalen Netz. In der Familie ist das charmant, in Schule, Verein,
   Ferienwohnung oder öffentlichem Hotspot ist es eine
   Datenschutz- und Sicherheitsentscheidung.
3. **Offene Lobby:** Kein Passwort, kein Host-Kick, frei wählbare Namen
   ohne Filter, Raumcode aus der IP ableitbar. Für Familie okay, für
   Schule/Gruppe ein echtes Griefing- und Moderationsproblem.
4. **Wettbewerb trotz Kuschelfaktor:** Live-Rang, Podium, Lifetime-
   Punkte, Bomben-Minus und „letzter Läufer“ motivieren viele Kinder,
   frustrieren aber schüchterne, jüngere und leistungsängstliche.
5. **Barrierefreiheit ist begonnen, nicht fertig:** große Ziele,
   Symbole zusätzlich zu Farbe und OPA-Layout helfen. TalkBack in der
   Arena, reduzierte Bewegung/Blinken, motorische Hilfen und
   Vorlese-/Bildführung fehlen weitgehend.
6. **Store-Tauglichkeit:** F-Droid passt konzeptionell sehr gut, aber
   Metadaten/Screenshots, reproduzierbarer Build, Update-Checker-
   Behandlung, Datenschutztext und Ziel-API-Plan fehlen noch. README
   ist an mehreren Stellen nicht mehr aktuell.

Schweregrade: **Kritisch** = vor öffentlichem Store lösen,
**Hoch** = deutliche Frustration/Sicherheits-/Vertrauensfrage,
**Mittel** = spürbare Reibung, **Niedrig** = Politur.

---

## 1. QA-Persona: Quality-Assurance-Leiterin

**Profil:** Testet nicht nur Happy Path, sondern Abbrüche, alte
Versionen, schlechte Netze, volle Lobby, Datenkorruption und Store-
Regeln.

### Begeistert

- 382 `@Test`-Methoden im Testbaum; Modi × Extras kombinatorisch,
  Protokoll, Reconnect, Rolleninvarianten, Eltern-Modus, Presence,
  NPCs, Persistenz und Emulator-Journeys sind abgedeckt.
- Host entscheidet Fänge; Clients können Punkte nicht einfach fälschen.
- Caps gegen Verbindungsflut, Sendewarteschlange, Zeilenlänge und
  veraltete Inputs zeigen echtes Härtungsdenken.
- Abwärtskompatibilität wird bei Protokolländerungen ernst genommen.
- Screenshot-Tests in mehreren Größen inklusive großer Schrift.

### Funde

- **Kritisch – echtes WLAN bleibt die größte Unbekannte.**
  NSD-Discovery, UDP-Broadcast, Gäste-WLAN, Hotspot, IPv4/IPv6,
  Router mit Client-Isolation, Paketverlust und 12 echte Geräte sind
  nicht automatisiert beweisbar. Genau dort entscheidet sich der
  erste Eindruck im Store.
- **Hoch – kein Host-Wechsel.** Geht der Host, endet die Session für
  alle. Bei Kindern ist „Handy leer / App weggewischt / Anruf“ normal.
  Mindestens braucht es eine sehr klare, freundliche Erklärung und
  einen Ein-Tipp-Neustart als neuer Host.
- **Hoch – Versionsmischung.** Familien aktualisieren selten synchron.
  Protokoll ist rückwärtskompatibel, aber UI muss bei zu alter Version
  verständlich sagen: „Mama braucht ein Update“, statt still Features
  wegzulassen oder kryptisch zu scheitern.
- **Hoch – keine Golden-Screenshot-Vergleiche.** Screenshots sind
  Anschauungsartefakte. Layout-Regressionen auf OPA-Geräten können
  unbemerkt durchrutschen.
- **Mittel – Performance ohne Geräte-Messwerte.** Canvas, 3D, Partikel,
  Sounds und Presence laufen auf Mittelklasse plausibel, aber es gibt
  keine Frame-Time-/Akku-/Hitze-Messung auf altem Samsung, kleinem
  Display und 12 Spielern.
- **Mittel – Datenrettung.** `allowBackup=true`, lokale Profile,
  PIN-Hashes, Sticker und Lifetime-Punkte. Was passiert bei kaputter
  Datei, Gerätewechsel, Cloud-Backup, Deinstallation? Export/Import
  und „Daten löschen“ in der App fehlen als sichtbare Wege.
- **Mittel – Langzeit-Soak.** Party-Mix über 30–60 Minuten,
  Speicherwachstum durch Effekte/Sounds, Presence über Stunden und
  wiederholte Reconnects sind nicht als Soak-Test beschrieben.
- **Niedrig – Doku-Drift.** README nennt noch „Mit Bots üben“,
  Online-Wusel-Karte mit Buttons, alte Räume und Musik-Standard.
  Für Store-Review und Support ist das gefährlich, weil Erwartungen
  falsch gesetzt werden.

## 2. QA-Persona: Accessibility-Tester

**Profil:** TalkBack, große Schrift, Farbsehschwäche, motorische
Unsicherheit, Reizempfindlichkeit.

### Begeistert

- Rollen sind nicht nur Farbe: Krone, Bombe, Versteinert, Ringe und
  Symbole helfen.
- Daumenzone, große Buttons, OPA-Layout mit großer Schrift und
  kompakte Spielsteuerung sind echte Fortschritte.
- Sounds, Vibration, Musik und Hintergrund-Animation sind abschaltbar.
- System-Animationsskala wird beim Hintergrund respektiert.

### Funde

- **Hoch – Arena ist für TalkBack praktisch stumm.** Canvas-Spiel
  braucht mindestens Ansagen für Rolle, Fang, Bombe, Zeitwarnung und
  Rundenende sowie eine nicht-visuelle Minimalsteuerung oder ehrliche
  Grenze. Aktuell sind nur einzelne UI-Elemente semantisch beschriftet.
- **Hoch – kein globaler „Weniger Bewegung/Blinken“-Modus.**
  Bombenblinken, Partikel, Konfetti, Hüpf-Animationen und Kamera-
  fahrten können reizempfindliche Kinder überfordern. Hintergrund aus
  reicht nicht.
- **Mittel – motorische Hilfen fehlen.** Floating Joystick ist gut,
  aber Wisch-Dash ist für unsichere Hände schwer. Optionen wie
  Auto-Laufen, größere Fanghilfe, langsamere Bots, Dash nur per
  großem Knopf oder „ruhige Steuerung“ würden helfen.
- **Mittel – Schriftgrößen über 1,35 und 200 % sind nicht belegt.**
  OPA-Test ist gut, aber echte Senioren nutzen oft maximale Schrift.
- **Mittel – Farbkontraste über allen Hintergründen.** Transparente
  Karten über Kinderzimmer/Sonnenuntergang müssen systematisch gegen
  WCAG-artige Schwellen geprüft werden, nicht nur dunkelster Raumton.
- **Niedrig – Emoji-Abhängigkeit.** Emojis sehen je Hersteller anders
  aus und sind für manche Kinder/Erwachsene nicht eindeutig.

## 3. QA-Persona: Datenschutz- und Store-Reviewer

### Begeistert

- Kein Konto, kein Server, keine Werbung, keine Analytics, keine
  Käufe. Das ist für F-Droid und Eltern ein starkes Versprechen.
- Eltern-Modus ist ehrlich lokal und verspricht keine
  Kindersicherung für andere Apps.
- Soundquellen und CC0-Lizenzen sind dokumentiert.

### Funde

- **Kritisch – Online-Wusel standardmäßig an.** Name und Status werden
  im LAN broadcastet, bevor ein Elternteil die Einstellung gesehen
  hat. Für eine Kinder-App sollte Sichtbarkeit eher Opt-in sein oder
  beim ersten Start klar erklärt werden.
- **Kritisch – GitHub-Update-Check standardmäßig aktiv.** Höchstens
  einmal täglich, anonym, aber es ist ein Internetzugriff an GitHub
  und ein APK-Download-Link. Für F-Droid ist das mindestens ein
  Anti-Feature-/Flavor-Thema; für Play gehört es in Data Safety und
  Kinder-Policy-Prüfung. Store-Versionen sollten Updates dem Store
  überlassen.
- **Hoch – keine Datenschutzseite in der App.** Einstellungen erklären
  Online-Wusel gut, aber es fehlt eine kompakte Seite „Was bleibt auf
  dem Handy, was geht ins WLAN, was geht ins Internet?“
- **Hoch – Backup.** Android-Backup kann Profile/PIN-Hashes in
  Google-Backup übernehmen. Das muss bewusst entschieden und erklärt
  werden.
- **Mittel – Berechtigungen.** INTERNET, WLAN-State, Multicast und
  Vibration sind begründbar, brauchen aber Store-Texte in einfacher
  Sprache.
- **Mittel – Ziel-API.** compile/targetSdk 35. Für Play ist der
  API-36-Zeitplan einzuplanen; F-Droid ist entspannter, aber auch dort
  wirkt Aktualität vertrauensbildend.

---

# Kinder-Personas

## 4. Mia, 4 Jahre, Vorschule, kann noch nicht lesen

**Begeistert:** Großer Wusel, Streicheln, Herzchen, Kinderstimmen,
Kinderzimmer, Antippen macht sofort etwas Lustiges. Niemand scheidet
aus.

**Frustriert/verwirrt:**

- **Hoch:** „Spiel erstellen / beitreten“, Lobby, Modus, Extras,
  Raumcode und Einstellungen sind Textwelt. Ohne Erwachsenen findet
  Mia den Start nicht sicher.
- **Hoch:** Joystick plus Dash plus Kamera ist motorisch viel. Sie
  wird eher tippen, wischen und den Wusel suchen.
- **Mittel:** Sprechblasen sind für sie Dekoration, keine Information.
  Wichtige Hinweise brauchen Bild, Ton oder vorgesprochene kurze Sätze.
- **Mittel:** Live-Rang und Punkte versteht sie nicht; Podium mit
  letztem Platz kann trotzdem traurig machen.

**Bedarf:** Ein „Spielen“-Knopf mit Bild, Erwachsenen-Setup dahinter,
ruhige Bots, keine Rangliste, große Fanghilfe.

## 5. Leo, 6 Jahre, erste Klasse, wild und schnell

**Begeistert:** Fangen, Bombe, Explosion, Dash, Naschen, Party-Mix,
Online-Wusel auf Home. Alles bewegt sich und reagiert.

**Frustriert/verwirrt:**

- **Mittel:** Countdown und Lobby-Warten fühlen sich ewig an.
- **Mittel:** Wenn der Host Einstellungen ändert, will Leo sofort
  wissen, warum es noch nicht losgeht.
- **Mittel:** Zu viele Extras gleichzeitig machen Regeln unklar:
  Warum bin ich geschützt? Warum Punkte doppelt? Warum ist das Feld
  kleiner?
- **Niedrig:** Er drückt alles, auch Zufall, Kamera und Raus. Schutz
  vor versehentlichem Überschreiben ist wichtig und teilweise da.

**Bedarf:** „Nochmal“ muss der größte Knopf sein; Regeln als kurze
Bildkarten vor der Runde.

## 6. Sara, 7 Jahre, schüchtern, wenig Lesefähigkeit

**Begeistert:** Eigener Wusel, Persönlichkeit schüchtern/verträumt,
Sticker, Tagesüberraschung, freundliche Titel für alle, kein
Ausscheiden.

**Frustriert/verwirrt:**

- **Hoch:** Live-Rang zeigt ihr ständig, dass sie hinten liegt.
- **Hoch:** Infektion und Bombe können sich wie „alle gegen mich“
  anfühlen, besonders mit älteren Geschwistern.
- **Mittel:** Fremde Online-Wusel mit Namen auf Home können
  verunsichern: Wer sieht mich?
- **Mittel:** Viele Sprüche sind süß, aber Lesen unter Zeitdruck im
  Spiel ist schwer.

**Bedarf:** Kooperative oder entspannte Modi, Rang optional aus,
Alters-/Stärke-Ausgleich, sichtbare Privatsphäre.

## 7. Ben, 9 Jahre, motorisch unsicher, kleines altes Handy

**Begeistert:** Totale zeigt alles, Bots auf Gemütlich, Freimal als
sicherer Ort, Naschen gibt Punkte ohne Fangdruck.

**Frustriert/verwirrt:**

- **Hoch:** Schnelle Gegner plus Dash-Wisch sind unfair. Er braucht
  mehr Zeit, größere Trefferzonen oder Handicap.
- **Mittel:** 3D und Nah-dran verlieren Orientierung; Minimap ist
  klein.
- **Mittel:** Kleine Icons oben rechts sind im Spiel schwer zu treffen.
- **Mittel:** Sounds mehrerer Handys im Raum können Stress machen.

**Bedarf:** Fairness-Hilfen pro Spieler, ruhige Kamera als Empfehlung,
größere Spiel-Icons, Lautstärke pro Ereignistyp oder „leise Runde“.

## 8. Emma, 10 Jahre, ehrgeizig, sammelt alles

**Begeistert:** Stickeralbum, Lifetime-Punkte, Party-Gesamtrangliste,
Power-ups, Goldbeere, Kronenzeit, Titel. Sie hat immer ein Ziel.

**Frustriert/verwirrt:**

- **Mittel:** Wenn Sticker-Bedingungen unklar sind, wirkt Sammeln
  zufällig.
- **Mittel:** Tagesüberraschung ohne Streak ist gesund, für Emma aber
  weniger bindend. Das ist eher Eltern-Plus als Fehler.
- **Niedrig:** Sie will Statistiken, Rekorde und Vergleich mit
  Freunden. Das kollidiert mit Datenschutz und Schutz jüngerer Kinder.

**Bedarf:** Klare Sticker-Hinweise, persönliche Rekorde nur lokal,
keine globale Rangliste.

## 9. Noah, 12 Jahre, spielt mit Freunden, findet Niedlich peinlich

**Begeistert:** Zwei-Daumen-3D, Bombenfangen, Party-Mix, Bots Turbo,
schnelle Runden, kein Konto.

**Frustriert/verwirrt:**

- **Hoch:** Kinderzimmer, Herzchen, Kinderstimmen und „Wusel“ können
  vor Freunden peinlich sein. Er braucht einen cooleren Skin/Ton,
  ohne dass die App ihre Identität verliert.
- **Mittel:** Kein Chat ist sicher, aber für Absprachen im Spiel
  fehlt ein schneller Emoji-/Ping-Knopf.
- **Mittel:** Offene Lobby in Schul-WLAN: Fremde können beitreten,
  Namen fälschen, stören.
- **Niedrig:** Er will Turnier, Teams und Zuschauer-Modus.

**Bedarf:** Alters-/Tonprofil oder dezenteres Theme, private Lobby,
Host-Moderation, Teammodus als spätere Entscheidung.

## 10. Lina, 8 Jahre, zweisprachig, Deutsch ist Zweitsprache

**Begeistert:** Bilder, Emojis, Farben, Wusel-Gestaltung und Musik
versteht sie ohne viele Worte.

**Frustriert/verwirrt:**

- **Hoch:** Modi, Extras, Eltern-Modus und Fehlermeldungen sind
  textlastig und idiomatisch.
- **Mittel:** Bayerisch als Agenda ist charmant, aber Englisch und
  einfache Sprache wären für Store und Schule wichtiger.
- **Mittel:** „Lobby“, „Host“, „Online“, „Update“ sind Fremdwörter.

**Bedarf:** Bild-Anleitung, einfache Sprache, Englisch vor Bayerisch
oder Bayerisch klar als Spaß-Option.

---

# Erwachsenen-Personas

## 11. Strenge, regelbetonte Mutter

**Begeistert:** Eltern-PIN, Aufgaben, Tagesmaximum, Basisminuten,
Timerwarnungen, laufende Runde wird beendet, keine Käufe/Werbung.

**Frustriert:**

- **Hoch:** Kind kann auf anderem Gerät ohne Eltern-Modus spielen;
  App-Daten löschen umgeht Regeln. Ehrlich dokumentiert, aber im
  Alltag trotzdem Konflikt.
- **Mittel:** Keine Zeitfenster wie „nur 16–18 Uhr“, keine
  Wochentagsregeln.
- **Mittel:** Auto-Genehmigung und fehlender Foto-Nachweis wirken
  zu locker.
- **Mittel:** Online-Wusel standardmäßig sichtbar widerspricht ihrem
  Kontrollbedürfnis.

**Bedarf:** Klare Grenzen-Kommunikation, Zeitfenster als Entscheidung,
Presence Opt-in.

## 12. Laissez-faire Vater

**Begeistert:** Sofort spielen, keine Anmeldung, Bots füllen auf,
Party-Mix, Hotspot im Park, Kinder beschäftigen sich selbst.

**Frustriert:**

- **Mittel:** Zu viele Einstellungen vor der ersten Runde. Er will
  einen „Familien-Start“: zwei Handys, ein Tipp, los.
- **Mittel:** Wenn Discovery scheitert, ist Hotspot/IP zu technisch.
- **Niedrig:** Eltern-Modus interessiert ihn nicht; er darf nicht im
  Weg stehen.

**Bedarf:** Geführter erster Multiplayer-Start mit Diagnose in
einfacher Sprache.

## 13. Bindungsorientierte Mutter

**Begeistert:** Niemand scheidet aus, jeder bekommt Titel, Wusel als
Kuschel-Bindung, Streicheln, Trost, kein Streak, keine Strafe durch
Guthaben-Streichung.

**Frustriert:**

- **Hoch:** Aufgaben gegen Minuten können sich wie Belohnungslogik
  anfühlen: Haushalt nur gegen Spielzeit.
- **Hoch:** Rangliste, Lifetime-Punkte und Sammelmechaniken erzeugen
  Vergleich, auch wenn freundlich verpackt.
- **Mittel:** Bombe/Infektion nutzen Angst- und Jagdbilder. Für
  sensible Kinder braucht es sanfte Alternativen oder klare
  Modus-Beschreibung vorab.
- **Mittel:** Tagesüberraschung ist ein Retention-Mechanismus, wenn
  auch ohne Streak.

**Bedarf:** Kooperativer Modus, Rang ausblendbar, Elterntext, der
Aufgaben als Familienabsprache statt Bezahlung rahmt.

## 14. Leistungsorientierter Vater

**Begeistert:** Punkteformel, Party-Gesamtwertung, Bot-Stärken,
Statistiken, Kronenzeit, Nasch-Statistik, faire Host-Entscheidung.

**Frustriert:**

- **Mittel:** Keine Turnierbrackets, keine Teamwertung, keine
  Export-Statistik.
- **Mittel:** Zufall bei Power-ups/Goldbeere kann Siege entwerten.
- **Niedrig:** Er will sehen, warum jemand gewonnen hat: Fänge,
  Überlebenszeit, Naschen, Boni transparent aufgeschlüsselt.

**Bedarf:** Podium-Details aufklappbar, aber nicht als Standarddruck
für alle Kinder.

## 15. Medienkritische Eltern

**Begeistert:** Offline/LAN, kein Konto, keine Werbung, keine Käufe,
Open Source, Musik standardmäßig aus, keine globale Rangliste.

**Frustriert:**

- **Hoch:** Update-Check zu GitHub und Online-Broadcast widersprechen
  dem „nichts geht raus“-Gefühl, auch wenn technisch begrenzt.
- **Hoch:** Sticker, Tagesgeschenk, Lifetime-Punkte und Session-Karte
  sind Bindungsmechaniken. Sie sind sanft, aber nicht neutral.
- **Mittel:** Echte Kinderstimmen als Soundpaket brauchen Vertrauen:
  Quelle/Lizenz ist dokumentiert, sollte aber in der App kurz
  erklärbar sein.
- **Mittel:** Eltern-Modus kann Bildschirmzeit legitimieren statt
  reduzieren.

**Bedarf:** Datenschutzseite, Store-Version ohne Update-Check,
Presence Opt-in, ruhiger Modus ohne Sammel-/Rangdruck.

## 16. Oma/Opa, technisch unsicher, große Schrift

**Begeistert:** Große Buttons, Daumenzone, Wusel antippen, klare
Farben, kein Passwort fürs normale Spiel, Bots zum Üben.

**Frustriert:**

- **Hoch:** APK-Installation außerhalb des Stores mit Warnungen ist
  abschreckend. F-Droid/Play lösen das erst wirklich.
- **Hoch:** WLAN, Hotspot, Raumcode, IP und „Host“ sind Fachsprache.
- **Mittel:** Viele kleine Symbole und Einstellungen überfordern.
- **Mittel:** Wenn Enkelkind schneller ist, braucht Oma einen
  „Hilfe“-Knopf mit drei Bildern statt Textwand.

**Bedarf:** Store-Installation, Hilfe-Seite, geführter Beitritt,
maximale Schrift testen.

## 17. Alleinerziehende Mutter, wenig Zeit

**Begeistert:** Vorlagen, Alle genehmigen, +15 Minuten schenken,
Basisminuten, kein Konto, Geschwisterprofile, freundliches Ende.

**Frustriert:**

- **Hoch:** Jede zusätzliche PIN-Eingabe und Genehmigung kostet
  Alltag. Profilwechsel nur mit PIN ist sicher, aber bei drei Kindern
  Reibung.
- **Mittel:** Aufgaben pro Kind einzeln pflegen ist Arbeit.
  „Aufgabe an alle Kinder“ fehlt.
- **Mittel:** Wenn Guthaben leer ist und Freunde warten, entsteht
  sozialer Druck trotz freundlichem Bildschirm.
- **Niedrig:** Sie braucht eine Ein-Tipp-Pause für krank/Ferien/
  Besuch, ohne Regeln zu löschen.

**Bedarf:** Aufgaben an mehrere Kinder, Schnellaktionen, Ferien-/
Besuchsmodus als Entscheidung.

## 18. Lehrer/Erzieherin mit Gruppe

**Begeistert:** Kein Konto, kein Chat, kein Internet, 12 Spieler,
Bots, kurze Runden, alle bleiben im Spiel, Eltern-Modus optional.

**Frustriert:**

- **Kritisch:** Schul-WLAN ist ein offener Raum: fremde Lobbys,
  fremde Online-Wusel, beleidigende Namen, kein Kick, kein Passwort.
- **Hoch:** Mehr als 12 Kinder brauchen mehrere Gruppen; Discovery
  zeigt dann viele Spiele und Verwechslung ist vorprogrammiert.
- **Hoch:** Kein Gruppen-/Klassenmodus, kein ruhiger Modus für
  Klassenzimmer, Sounds aus vielen Geräten.
- **Mittel:** Namen und Status im Broadcast sind im Schulkontext
  personenbezogene Daten.
- **Mittel:** Keine Anleitung für Pädagogen, keine Altersempfehlung,
  keine Barrierefreiheits-Erklärung.

**Bedarf:** Private Lobby mit Code/Passwort, Host-Kick, Namensfilter
oder vorgegebene Namen, Klassenmodus-Entscheidung.

## 19. Jugendgruppenleiter, 19 Jahre, viele Handys im Raum

**Begeistert:** Party-Mix, schnelle Runden, Späteinsteiger, Bots,
Hotspot, keine Accounts, alle Modi in einer App.

**Frustriert:**

- **Mittel:** Host-Handy ist Single Point of Failure.
- **Mittel:** Akku, Hitze und WLAN-Qualität bei 12 Geräten sind
  ungetestet.
- **Mittel:** Er braucht Pausen-/Turniersteuerung und klare
  Moderation bei Streit.
- **Niedrig:** Niedlicher Ton ist für Jugendliche okay als Ironie,
  aber ein neutrales Theme würde Akzeptanz erhöhen.

---

# Konsolidierung

## Muster über alle Personas

1. **Der Kern ist stark:** Fangen im gleichen Raum, eigener Wusel,
   niemand scheidet aus, keine Monetarisierung. Das verstehen fast
   alle Personas sofort und positiv.
2. **Die Hülle ist komplex:** Modi, Extras, Kameras, Soundpakete,
   Hintergründe, Persönlichkeiten, Album, Eltern-Modus und Online-
   Wusel erzeugen eine große Oberfläche. Erwachsene sehen Reichtum,
   Kinder und Oma sehen Arbeit.
3. **Sicherheit ist familien-optimiert, nicht gruppen-optimiert.**
   Zuhause ist offene Discovery bequem; Schule/Verein braucht
   Privatsphäre und Moderation.
4. **Sanfte Gamification ist ein zweischneidiges Schwert.** Sticker,
   Lifetime-Punkte, Tagesgeschenk und Rang motivieren Emma/Leo,
   belasten Sara/bindungsorientierte und medienkritische Eltern.
5. **Eltern-Modus polarisiert konstruktiv.** Strenge und
   alleinerziehende Eltern lieben Struktur; bindungsorientierte
   Eltern stören sich an Belohnungslogik. Die App muss diese
   Philosophie klar rahmen, nicht verstecken.
6. **Barrierefreiheit entscheidet über Store-Glaubwürdigkeit.**
   OPA-Layout ist ein Anfang; TalkBack, Reizreduktion und motorische
   Fairness sind die nächsten echten Schritte.
7. **Doku und Store sind hinter dem Produkt zurück.** README-Drift,
   fehlende Datenschutz-/Hilfe-Seite und fehlende F-Droid-Metadaten
   sind schneller zu beheben als neue Features.

## Konflikte zwischen Personas

- **Sofort los vs. Kontrolle:** Laissez-faire und Leo wollen null
  Setup; strenge Eltern, Lehrer und Datenschutz wollen Opt-in,
  Passwort und Moderation.
- **Wettbewerb vs. Schutz:** Emma, Noah und leistungsorientierte
  Eltern wollen Rang/Statistik; Sara, Mia und bindungsorientierte
  Eltern brauchen kooperative, rangfreie Räume.
- **Niedlich vs. cool:** Mia/Sara lieben Kinderzimmer und Herzchen;
  Noah findet es peinlich. Ein Theme-/Tonprofil löst mehr als ein
  Redesign.
- **Belohnung vs. Beziehung:** Aufgaben-gegen-Minuten hilft
  alleinerziehenden/strengen Eltern, widerspricht aber
  bindungsorientierter Erziehung.
- **Sichtbarkeit vs. Privatsphäre:** Online-Wusel erzeugt Leben auf
  Home, ist aber Broadcast von Kindername und Status.
- **Reichhaltigkeit vs. Verständlichkeit:** Jede neue Option hilft
  einer Persona und belastet eine andere. Neue Features sollten ab
  jetzt eine Persona benennen, der sie helfen, und eine, die sie
  nicht belasten dürfen.

---

# Priorisierte Änderungsliste

## Quick Wins, ohne große Produktentscheidung umsetzbar

1. **README und Store-Texte synchronisieren:** Bots über Spiel
   erstellen, Online-Trick statt Buttons, Kinderzimmer, Musik aus,
   Persönlichkeiten, aktuelle Screenshots.
2. **Hilfe-Seite in der App:** Drei Bildschritte „Gleiches WLAN –
   Erstellen – Beitreten“, Hotspot-Erklärung, Gäste-WLAN, was tun
   bei „kein Spiel gefunden“.
3. **Datenschutz-Seite in der App:** Lokal, WLAN-Broadcast,
   Update-Check, Backup, Berechtigungen, Daten löschen.
4. **Erster-Start-Erklärung für Online-Wusel:** Mindestens klarer
   Hinweis mit Ausschalten-Knopf; Opt-in ist Entscheidung unten.
5. **Doppelte Namen sichtbar machen:** „Leo“, „Leo 2“ oder Farb-
   /Symbolzusatz in Lobby/Podium, damit Kinder sich erkennen.
6. **Namens-Hygiene:** Länge ist begrenzt; zusätzlich Steuerzeichen,
   Zeilenumbrüche und offensichtliche Beleidigungen lokal filtern
   oder ersetzen. Keine Cloud-Moderation nötig.
7. **Modus-Karten vor Rundenstart:** Ein Satz plus Bild pro Modus/
   Extra, besonders Bombe/Infektion für sensible Kinder.
8. **Rang optional ausblendbar** als Einstellung, ohne Punkteformel
   zu ändern.
9. **Weniger-Bewegung-Schalter:** Partikel/Konfetti/Blinken reduzieren,
   Kamera ruhiger, Hintergrund still. Systemeinstellung respektieren.
10. **Größere Spiel-Icons und TalkBack-Ansagen** für Rolle, Fang,
    Bombe, Zeit und Rundenende.
11. **Podium-Details aufklappbar:** Punkteherkunft für Ehrgeizige,
    Standard bleibt freundlich kurz.
12. **Sticker-Hinweise konkretisieren:** Fortschritt anzeigen, wo
    sinnvoll, ohne Druck.
13. **F-Droid-Metadaten vorbereiten:** Fastlane-Struktur, Titel,
    Kurz-/Langbeschreibung, Icon, Screenshots, Changelogs,
    Kategorien, Lizenz, Kontakt.
14. **Screenshot-Golden-Tests oder zumindest Pflicht-Review** der
    Release-Artefakte in Checkliste aufnehmen.
15. **Geräte-Testmatrix dokumentieren:** altes Samsung/OPA, Foldable,
    Tablet, kleines Display, 2/6/12 Spieler, Hotspot, Gäste-WLAN.

## Größere Entscheidungen für Simon

1. **Zielalter festlegen:** Ist Wuselfang primär 6–10, mit
   Vorschul-Begleitung und Jugend-Theme, oder wirklich 4–13?
   Davon hängen Text, Wettbewerb, Store-Altersangabe und Onboarding ab.
2. **Online-Wusel Standard:** An wie bisher, Opt-in beim ersten
   Start oder aus bis Eltern es einschalten?
3. **Private Lobby:** Passwort/Raumcode zufällig statt IP, Host-Kick,
   Namensfilter, Gruppenmodus für Schule/Verein – bauen oder bewusst
   Familien-App bleiben?
4. **Wettbewerb dosieren:** Live-Rang standardmäßig an/aus,
   kooperativer Modus, Handicap für jüngere/motorisch unsichere
   Kinder, Bomben-Minus behalten?
5. **Eltern-Philosophie:** Aufgaben gegen Minuten als Kern verkaufen
   oder stärker als Familienabsprache mit Basiszeit und optionalen
   Aufgaben rahmen? Zeitfenster und Mehrkind-Aufgaben ja/nein?
6. **Store-Flavors:** F-Droid ohne GitHub-Update-Check, Play später
   mit Data Safety/Families; ein Build für alles oder saubere
   Flavor-Trennung?
7. **Tonprofile:** Nur niedlich oder zusätzlich neutral/cool für
   11–13 und Jugendgruppen?
8. **Barrierefreiheit als Release-Ziel:** TalkBack-Minimum,
   Reizreduktion und motorische Hilfen vor Store oder danach?
9. **Host-Ausfall:** Host-Migration bauen oder ehrlich begrenzen und
   Neustart sehr gut machen?
10. **Sprache:** Englisch/einfache Sprache vor Bayerisch, oder
    Bayerisch als Identitätsfeature zuerst?

## Empfohlene Reihenfolge vor F-Droid

1. Zielalter und Presence-Standard entscheiden.
2. README, Hilfe, Datenschutz und F-Droid-Metadaten.
3. Store-Build ohne Update-Check oder mit klarer Anti-Feature-
   Deklaration; reproduzierbaren Build prüfen.
4. Private-Lobby-Minimum: zufälliger Code, Host-Kick, Namensfilter.
5. Weniger-Bewegung, Rang optional, TalkBack-Ansagen.
6. Echte Geräte-/WLAN-Testrunde mit Familie und einer Gruppe.
7. Erst dann F-Droid-Einreichung; Play als zweiter Schritt mit
   12-Testern-/14-Tage-Plan, Data Safety und Families-Prüfung.

---

# Ehrlich unprüfbar ohne echte Kinder und Geräte

- Ob 4–7-Jährige Joystick, Dash, Lobby und Modusregeln wirklich
  verstehen oder nur zufällig Erfolg haben.
- Ob Kinderstimmen im Raum mit mehreren Handys fröhlich oder nervig
  wirken und ob Sounds nach 20 Minuten ermüden.
- Ob schüchterne Kinder Rang/Podium als Spaß oder Scham erleben.
- Ob Eltern den Eltern-Modus nach zwei Wochen noch pflegen oder ob
  Genehmigung/PIN im Alltag kollabiert.
- Ob NSD/UDP in echten Heim-, Schul- und Gäste-WLANs, Hotspots und
  mit VPN/IPv6 zuverlässig funktioniert.
- Frame-Raten, Hitze, Akku und Touch-Latenz auf alten Geräten bei
  12 Spielern, 3D und Partikeln.
- TalkBack-Bedienbarkeit ohne blinde/sehbehinderte Tester.
- Ob 11–13-Jährige die niedliche Verpackung ironisch lieben oder
  vor Freunden ablehnen.
- Ob Lehrer die App im Klassenzimmer organisatorisch einsetzen
  können: Geräteverteilung, Lautstärke, Gruppenbildung, Zeit.

## Schlussurteil

Wuselfang sollte vor dem Store nicht noch größer werden, sondern
**klarer, privater und ruhiger**: Zielalter benennen, Sichtbarkeit
bewusst machen, Lobby moderierbar machen, Wettbewerb dosierbar
machen, Hilfe/Datenschutz sichtbar machen und F-Droid-Metadaten
sauber vorbereiten. Dann ist die App nicht nur ein starkes
Familienprojekt, sondern ein glaubwürdiges öffentliches Produkt.
