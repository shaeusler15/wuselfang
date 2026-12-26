# Wuselfang Eltern-/Kinder-Modus – Konzept (MVP v0.7.0, erweitert v0.7.1)

Stand: 2026-12-23 · Status: **Historie (V1)** – inhaltlich
ersetzt durch die Familienabsprache V2 in
`docs/ELTERN-MODUS-KONZEPT-V2.md`, implementiert in
v0.17.0 (Basiszeit als Recht, Beiträge statt Aufgaben-
Währung, Danke statt Genehmigung). Dieses Dokument
bleibt als Begründung des alten Stands liegen.
Keine Monetarisierung · Normalspiel ohne Eltern-Modus
bleibt unverändert (opt-in)

## Markt-Kurzüberblick

Etablierte Lösungen (Google Family Link, Apple Bildschirmzeit,
Aufgaben-/Belohnungs-Apps wie OurPact, Joon, Greenlight-artige
Familien-Apps) zeigen ein klares Muster:

- **Standard:** Kinderprofile (mehrere Kinder, oft ein Gerät),
  optionale Kind-PIN gegen Geschwister, getrennte Eltern-PIN,
  Aufgaben mit Minutenwert, Wiederholung (einmalig/täglich/
  wöchentlich) und Vorlagen, Eltern-Genehmigung als Default mit
  Auto-Genehmigung pro Aufgabe und „Alle genehmigen“,
  Guthaben direkt in **Minuten** (nicht Punkte – nur ein
  Einlöseziel), Timer mit Warnungen (5/1 Minute), Tagesmaximum,
  Basiszeit plus verdienbares Extra, Guthaben wird nie als Strafe
  gestrichen, minimaler Verlauf.
- **Bewusst weglassen:** fremde Apps sperren (Wuselfang steuert nur
  sich selbst und sagt das ehrlich – für alles andere gibt es
  Family Link), Konto/Cloud/Push, Taschengeld, Punkte/Shop,
  Foto-Nachweis, Streaks/Badges/Ranglisten, Abo-Grenzen.
- **Bekannte Probleme:** Eltern-Aufwand und „Novelty cliff“ nach
  ca. zwei Wochen (Genehmigung muss minimal sein, +15-Minuten-
  schenken-Knopf, Vorlagen, Auto-Reset); Frust bei leerem Guthaben
  (Warnungen, laufende Runde immer zu Ende, Basisminuten, nächste
  Aufgabe zeigen statt nur „gesperrt“); PIN-Abgucken ist der
  häufigste Bypass (Hash + Fehlversuch-Verzögerung, Warnung: keine
  Geburtstage); Zero-Data (kein Konto, keine Cloud) ist ein Feature.

Daraus folgt die Positionierung: Wuselfang ist kein
Kindersicherungs-System, sondern ein Spiel, bei dem Kinder sich
**Wuselfang-Minuten** durch Aufgaben verdienen. Ehrlich, lokal,
ohne Konto – und der Eltern-Modus ist komplett optional.

## Challenge-Runde 1: Grobes Konzept

**Problem:** Kinder sollen Spielzeit durch Haushaltsaufgaben
verdienen können, Eltern wollen Timer und Überblick – ohne dass
das normale Spiel (Freunde, Jugendgruppe) darunter leidet.

**Entscheidung:** Opt-in-Eltern-Modus auf dem Gerät: Eltern-PIN,
Kinderprofile mit Minuten-Guthaben, Aufgaben mit Genehmigung,
Spielsession-Timer. Alles lokal auf dem Gerät, kein Konto, keine
Cloud, keine Monetarisierung. Ohne aktivierten Eltern-Modus ist
die App exakt wie bisher.

**Begründung:** Das ist der Markt-Standard in klein – und er passt
zu Wuselfangs Zero-Data-Prinzip. Jede Cloud-/Konto-Komponente
würde Aufwand, Datenschutzfragen und Support erzeugen, ohne das
Kernversprechen („Aufgabe erledigt → Minuten verdient“) zu
verbessern.

## Challenge-Runde 2: Schwachstellen

### 2.1 Umgehung

**Problem:** Kind guckt Eltern-PIN ab (häufigster Bypass), löscht
App-Daten, stellt die Uhr um, spielt auf einem anderen Gerät
ohne Eltern-Modus.

**Entscheidung:** PINs nur gehasht (gesalzen, SHA-256) lokal,
Fehlversuch-Verzögerung (ab 3 Fehlversuchen 30 s, verdoppelnd
bis 5 min), Warntext „keine Geburtstage“. Timer zählt mit
monotoner Zeit (nicht Wanduhr) nur im Vordergrund. App-Daten
löschen / anderes Gerät wird **nicht** technisch verhindert,
sondern ehrlich benannt: Wuselfang steuert nur Wuselfang auf
diesem Gerät; für Geräte-/App-Grenzen Family Link nutzen.

**Begründung:** Ein lokales Spiel kann keine echte
Kindersicherung sein – so zu tun wäre unehrlich und würde
Eltern in falscher Sicherheit wiegen. Die Hürden reichen gegen
Gelegenheits-Bypass; der Rest ist Erziehung, nicht Technik.

### 2.2 Eltern-Aufwand

**Problem:** Wenn jede Aufgabe einzeln geprüft werden muss,
geben Eltern nach zwei Wochen auf („Novelty cliff“).

**Entscheidung:** Vorlagen mit einem Tipp, Auto-Genehmigung pro
Aufgabe (für Vertrauens-Aufgaben), „Alle genehmigen“-Knopf,
+15-Minuten-schenken ohne Formular, tägliche/wöchentliche
Aufgaben setzen sich automatisch zurück, Basisminuten kommen
automatisch pro Tag. Genehmigung ist der Default, aber nie
Pflicht.

**Begründung:** Der Engpass ist Eltern-Zeit, nicht
Kontrollgenauigkeit. Jede gesparte Interaktion verlängert die
Nutzungsdauer des Systems mehr als jede Zusatzfunktion.

### 2.3 Geschwister

**Problem:** Mehrere Kinder teilen ein Gerät; ein Kind spielt
auf dem Guthaben des anderen oder markiert fremde Aufgaben.

**Entscheidung:** Kinderprofile mit eigener Figur/Farbe, eigenem
Guthaben, eigenen Aufgaben und optionaler Kind-PIN. Beim Start
wählt das Kind sein Profil (mit PIN, falls gesetzt). Aufgaben
gehören immer genau einem Kind.

**Begründung:** Profilauswahl ist der Standard und für Kinder
verständlich („Das bin ich!“). Aufgaben pro Kind statt global
vermeidet Streit, wer was erledigt hat, und hält die Logik
einfach.

### 2.4 Was zählt als Spielzeit?

**Problem:** Zählt Lobby-Warten, Podium, Figur-Editor,
Aufgaben-Ansicht? Zählt Hintergrund-Zeit (Anruf)?

**Entscheidung:** Gezählt wird die Zeit in den Spiel-Screens
(Spiel erstellen, Beitreten, Bot-Training, Podium) im
Vordergrund – ab Betreten bis Verlassen, sekundenweise vom
Guthaben abgebucht und sofort gespeichert. Menüs, Aufgaben,
Profilauswahl und Eltern-Bereich zählen nicht. Hintergrund
zählt nicht (Anruf bestraft niemanden).

**Begründung:** Einfach und vorhersagbar („In der Spiel-Welt
tickt die Uhr, sonst nicht“), kein Lobby-Camping ohne Kosten,
kein Streit über Sekunden im Editor. Die Alternative „nur
laufende Runde“ wäre fairer im Detail, aber schwerer zu
erklären und ließe endloses Lobby-Sitzen zu.

### 2.5 Frust bei leerem Guthaben

**Problem:** Hartes Sperren mitten im Spiel erzeugt Tränen und
Wut auf die App; „gesperrt“ ohne Ausweg ist eine Sackgasse.

**Entscheidung:** Warnungen bei 5 und 1 Minute Restzeit
(Anzeige-Pille immer sichtbar, Banner + Ton beim Überschreiten),
laufende Runde wird **immer** zu Ende gespielt, erst die nächste
Runde ist blockiert. Ohne Guthaben zeigt die App freundlich die
nächste Aufgabe („Verdiene dir Minuten!“). Basisminuten pro Tag
verhindern den Total-Null-Tag. Guthaben wird nie als Strafe
gestrichen (Ablehnung einer Aufgabe kostet nichts).

**Begründung:** Vorhersehbarkeit statt Überraschungs-Abbruch.
Das Kind sieht jederzeit, wie viel Zeit bleibt und wie es neue
bekommt – das ist der pädagogische Kern des Ganzen.

### 2.6 Multiplayer: Kind ohne Guthaben

**Problem:** Ein Kind ohne Guthaben will bei Freunden mitspielen;
andere Geräte haben keinen Eltern-Modus. Darf der Host das Kind
„mitziehen“? Muss das Protokoll Guthaben kennen?

**Entscheidung:** Die Regel gilt nur auf dem eigenen Gerät:
Hosten/Beitreten/Training nur mit ausreichendem Guthaben, wenn
der Eltern-Modus auf **diesem** Gerät aktiv ist. Andere Geräte
sind unberührt, das Netzwerk-Protokoll ändert sich nicht. Ist
die Zeit während einer Session um, spielt das Kind die laufende
Runde zu Ende; startet der Host danach eine neue Runde, verlässt
das Kind freundlich das Spiel (Aufgaben-Bildschirm statt Runde).
Als Host ist der Start-Knopf dann deaktiviert.

**Begründung:** Einfach, fair und abwärtskompatibel – keine
Protokolländerung, keine Guthaben-Daten im Netz, keine
Kontrolle über fremde Geräte. Die Gruppe wird nie bestraft,
nur das eigene Gerät folgt der Familienregel.

## Challenge-Runde 3: Vereinfachung zum MVP

**Problem:** Die Wunschliste ist groß (Tagespläne, Zeitfenster,
mehrere Einlöseziele, Statistiken …). Was ist das kleinste
Produkt, das den Kreislauf „Aufgabe → Genehmigung → Minuten →
Spielen“ vollständig trägt?

**Entscheidung:** MVP = Eltern-PIN, Kinderprofile (Name, Figur,
Guthaben, optionale Kind-PIN, Basisminuten, Tagesmaximum),
Aufgaben (Vorlagen + eigene, Minutenwert, einmalig/täglich/
wöchentlich, erledigt markieren, genehmigen/ablehnen,
Auto-Genehmigung, „Alle genehmigen“, Zeit schenken/korrigieren),
Kind-Ansicht (Profilauswahl, Guthaben, Aufgaben, Timer mit
5/1-Minuten-Warnungen), minimaler Verlauf pro Kind (letzte
Einträge). Tageswechsel: Basisminuten einmal pro Tag (kein
Aufsummieren verpasster Tage), Tagesverbrauch zurückgesetzt,
wiederkehrende Aufgaben wieder verfügbar.

**Begründung:** Alles darüber hinaus (Zeitfenster wie „nur
16–18 Uhr“, Wochentagspläne, Statistiken) ist erst sinnvoll,
wenn der Kreislauf im Alltag läuft. Basis + Tagesmaximum
decken die zwei häufigsten Eltern-Wünsche („ein bisschen geht
immer“ / „aber nicht endlos“) mit je einer Zahl ab.

## Challenge-Runde 4: Finale Entscheidungen

| Frage | Entscheidung | Begründung |
|---|---|---|
| Währung | Spielminuten nur für Wuselfang, keine Punkte | Ein Einlöseziel, für Kinder direkt verständlich |
| Mindestguthaben zum Start | ≥ 5 Minuten effektives Guthaben (min aus Guthaben und Tagesrest) zum Betreten einer Session; neue Runde in der Session solange > 0 | Unter 5 Min. lohnt Lobby + Runde nicht und frustriert; in der Session darf die letzte Minute noch eine Runde starten, die dann zu Ende läuft |
| Abbuchung | Sekundenweise während der Session, sofort gespeichert, nie unter 0 | App-Kill/Absturz schenkt keine Zeit, nimmt aber auch keine doppelt |
| Tagesmaximum | Optional pro Kind (0 = unbegrenzt), begrenzt die effektive Spielzeit, Guthaben bleibt erhalten | Verdientes verfällt nicht, nur der Tageskonsum ist gedeckelt |
| Basisminuten | Pro Kind einstellbar (Default 10), einmal pro Tag gutgeschrieben, verpasste Tage summieren sich nicht | Kein Null-Tag-Frust, kein Urlaubs-Guthabenberg |
| Guthaben-Deckel | 600 Minuten (10 Std.) | Verhindert absurde Stände durch Korrekturen/Fehler |
| Aufgaben-Werte | 5-Minuten-Schritte, Vorlagen 10–20 Min. | Passt zum 5-Minuten-Mindeststart, leicht zu rechnen |
| Wiederholung | Täglich = nächster Tag, wöchentlich = +7 Tage ab Genehmigung | Vorhersagbar, kein Kalender-Rätsel |
| Ablehnung | Aufgabe wieder offen, kein Abzug | Nie Guthaben streichen |
| PINs | 4–6 Ziffern, gesalzen gehasht, Verzögerung nach Fehlversuchen | Abgucken bleibt möglich, Raten wird teuer |
| Multiplayer | Nur eigenes Gerät, Protokoll unverändert | Fair, einfach, abwärtskompatibel |
| Verlauf | Letzte 30 Einträge pro Kind, nur lokal | Überblick ohne Überwachung |
| Deaktivieren | Nur im Eltern-Bereich (PIN), Daten bleiben erhalten | Versehentliches Ausschalten ausgeschlossen, Wiedereinschalten ohne Neueinrichtung |

**Bewusst weggelassen:** fremde Apps sperren, Konto/Cloud/Push,
Taschengeld, Punkte/Shop, Foto-Nachweis, Streaks/Badges/
Ranglisten, Zeitfenster/Wochentagspläne, Monetarisierung
jeglicher Art. Für Geräte-Grenzen verweist die App ehrlich auf
Google Family Link.

**Offen für später (erst nach Alltags-Test):** Zeitfenster,
Aufgaben mehreren Kindern gleichzeitig zuweisen, Verlauf-Export,
Eltern-Benachrichtigung auf demselben Gerät, iOS (siehe
`docs/IOS.md`).

## Erweiterung v0.7.1 (Simons Rückmeldung, 2026-12-23)

### Kind wechseln nur mit PIN

**Problem:** Ohne Kind-PIN konnte jedes Kind einfach das
Geschwister-Profil mit mehr Guthaben antippen – bei der
Erstauswahl nach App-Start und beim Wechsel.

**Entscheidung:** Jeder Profilwechsel und jede Erstauswahl
verlangt eine PIN. Hat das Ziel-Kind eine Kind-PIN, gilt diese;
sonst gilt die Eltern-PIN. Die Eltern-PIN funktioniert immer
als Override (auch wenn die Kind-PIN gerade fehlversuch-
gesperrt ist). Die UI beschriftet klar, wessen PIN gefragt ist
(„PIN von <Name> – oder Eltern-PIN“ bzw. „Eltern-PIN eingeben,
um <Name> zu wählen“), Fehlversuch-Verzögerung wie bisher,
Abbrechen bleibt beim aktuellen Kind. Das aktuell aktive Kind
erneut anzutippen ist kein Wechsel und braucht keine PIN.

**Begründung:** Eine Regel ohne Ausnahmen ist für Kinder
verständlich („Wechseln geht nur mit PIN“) und schließt das
Guthaben-Shopping, ohne Eltern auszusperren.

### Eltern-Einstellung: Wann läuft die Zeit?

**Problem:** Manche Eltern wollen, dass die Zeit nur beim
eigentlichen Spielen läuft, andere, dass die ganze App-Zeit
des Kindes zählt (Menüs, Figur gestalten, Aufgaben ansehen).

**Entscheidung:** Globale Einstellung im Eltern-Bereich
(„Zeit läuft“, gilt für alle Kinder, wirkt sofort, persistiert):
**Nur beim Spielen 🎮** (Default, bisheriges Verhalten: Timer
nur in den Spiel-Screens Erstellen/Beitreten/Arena/Podium) oder
**Solange die App offen ist 📱** (Timer ab Profilwahl, auch in
Menüs, Figur-Editor und Aufgaben-Ansicht). Nie zählen:
Profilauswahl (kein Kind aktiv), Eltern-Bereich und App im
Hintergrund. Warnungen (5/1 Minute), Timer-Pille überall, wo
Zeit läuft, und sanftes Ende wie bisher; wird die Zeit in den
Menüs leer, geht es freundlich zum Aufgaben-Bildschirm, eine
laufende Runde wird immer zu Ende gespielt.

**Begründung:** Zwei klar benannte Modi statt Feinregler pro
Screen – Eltern entscheiden die Familienregel, Kinder können
sie vorhersagen. Global statt pro Kind hält die Einstellung
einfach; pro Kind kann später kommen, wenn der Alltag es
verlangt.


## Kinder-Paket (v0.8.0)

- **Figur bleibt erhalten** (pro Kind wie bisher über das
  Kinderprofil; ohne Eltern-Modus lokal gespeichert).
  Begrüßung mit Name, wechselnde Sprüche, Hüpfen,
  Antippen = Kichern/Herzchen, Jubel bei genehmigten
  Aufgaben und auf dem Podium, Trost bei leerem Guthaben.
- **Stickeralbum + Tagesüberraschung** pro Kinderprofil
  (lokal ohne Eltern-Modus): Sticker für Fänge, Krone,
  Bombe, Rettungen, Modi, Aufgaben und Mitspieler;
  einmal pro Tag ein kleines Geschenk, kein Streak-Zwang,
  kein Shop/Geld.
- **Jeder gewinnt etwas**: Podium-Titel für alle Spieler
  aus der Rundenstatistik, Konfetti für alle.
- **Musik + Jingles**: leise synthetisierte Menü-Musik
  (Default dezent an, Einstellungen → Musik abschaltbar,
  im Spiel aus, Sounds-aus schaltet sie mit ab),
  Jubel-/Start-Jingles und Sprechblasen statt TTS
  (Stimmenqualität geräteabhängig, Blasen sind kindgerecht).
- **Familien-Wochenübersicht** im Album (Runden, Fänge,
  Aufgaben pro Kind der Woche, positiv formuliert) und
  Feier-Moment „<Name> ist da! 🎉“, wenn ein echter
  Mitspieler per WLAN beitritt.
- Eltern-Regeln (PIN, Timer, Guthaben) unverändert.
