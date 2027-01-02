# 🐾 Wuselfang

**Fangen spielen mit niedlichen Wuseln – alle im gleichen WLAN, ganz
ohne Internet, Konto oder Server.** Jeder hat seine eigene Wusel auf
einer runden Wiese, die mit der Spielerzahl wächst. Wie auf dem
Schulhof, nur digital.

[![Neueste Version](https://img.shields.io/github/v/release/shaeusler15/wuselfang?style=for-the-badge&label=Version)](https://github.com/shaeusler15/wuselfang/releases/latest)
![Android 8 oder neuer](https://img.shields.io/badge/Android-8%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
[![MIT-Lizenz](https://img.shields.io/badge/Lizenz-MIT-blue?style=for-the-badge)](LICENSE)

## 📲 App installieren

<p align="center">
  <a href="https://github.com/shaeusler15/wuselfang/releases/latest/download/wuselfang.apk">
    <img src="https://img.shields.io/badge/APK_herunterladen-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="APK herunterladen">
  </a>
</p>

**Auf dem Handy:** Einfach auf den grünen Button tippen.

**Am Computer:** QR-Code mit der Handy-Kamera scannen, dann startet der
Download direkt auf dem Handy.

<p align="center">
  <img src="docs/download-qr.svg" alt="QR-Code zum direkten APK-Download" width="180">
</p>

Danach sind es nur drei Schritte:

1. **Herunterladen** – Die Datei heißt `wuselfang.apk`.
2. **Öffnen** – Auf die heruntergeladene Datei tippen.
3. **Installieren** – Android fragt eventuell, ob dein Browser Apps
   installieren darf. Das einmal erlauben und dann auf **Installieren** tippen.

> **Warum fragt Android nach einer Erlaubnis?**
> Die App kommt nicht aus dem Play Store, sondern direkt von dieser Seite.
> Android möchte deshalb einmal deine Bestätigung. Das ist normal und
> bedeutet nicht, dass mit der App etwas nicht stimmt. Der komplette
> Quellcode ist hier öffentlich einsehbar.

Fertig – die App **Wuselfang** erscheint danach wie jede andere App auf
deinem Handy.

### Voraussetzungen

- Android **8.0 oder neuer**
- Etwa **15 MB** freier Speicher
- Kein Konto und keine Anmeldung

### Aktualisieren

Einfach die neueste APK über den Button oben herunterladen und
installieren. Die alte Version wird automatisch ersetzt, deine
Einstellungen bleiben erhalten. Die App selbst weist ab
v0.12.0 auf dem Startbildschirm freundlich auf neue Versionen
hin (höchstens eine anonyme Prüfung pro Tag, nur mit
Internet; im Eltern-Modus sehen Kinder den Hinweis nicht).

Wer Updates lieber automatisch bekommen möchte, kann die App zusätzlich
über [Obtainium](https://github.com/ImranR98/Obtainium) einrichten – für
die normale Installation ist das nicht nötig.

> **Hinweis für frühe Tester:** Wer noch eine Debug-Version (0.5.0 oder
> älter) installiert hat, muss diese einmal deinstallieren, bevor sich
> die Release-Version installieren lässt. Einstellungen gehen dabei
> verloren, die Wusel wird beim Start sowieso neu gewürfelt.

## 🎮 So spielt ihr zusammen

1. **Gleiches WLAN:** Alle Handys müssen im selben WLAN sein. Kein WLAN
   da? Ein Handy macht einen **Hotspot** auf, alle anderen verbinden
   sich damit – geht auch im Park oder Zug.
   Achtung: Viele **Gäste-WLANs** trennen Geräte voneinander, dann
   finden sich die Handys nicht – Hotspot nehmen.
2. **Host:** Auf einem Handy „Spiel erstellen 🎉“ drücken, Modus und
   Rundendauer wählen und bei Bedarf Bots dazustellen, damit es auch zu
   zweit wuselig wird.
3. **Mitspieler:** Auf den anderen Handys „Spiel beitreten 🐾“ drücken.
   Das offene Spiel erscheint automatisch in der Liste – antippen,
   fertig. Falls nicht: den **Raumcode** (3 Ziffern) oder die **IP**
   vom Host-Handy eintippen.
4. **Start:** Der Host drückt „Los geht's!“, wenn alle in der Lobby
   sind. Nach einem Countdown „3…2…1…Los!“ geht es los.
   Späteinsteiger können auch während der Runde noch dazukommen.
5. Nach der Runde gibt es ein Podium mit Rangliste. Der Host kann
   direkt „Nochmal!“ drücken oder alle gehen zurück in die Lobby. Geht
   jemand mitten in der Runde, läuft das Spiel für den Rest weiter.

Alleine geht auch: „Mit Bots üben 🤖“ – 1 bis 8 Bots, Stärke
**Gemütlich 🐢**, **Flott 🐾** oder **Turbo 🚀**.

Gesteuert wird mit dem **Floating Joystick**: Zu Rundenbeginn zeigt
eine dezente Joystick-Fläche in der Daumenzone, wo der Daumen hin
darf („Daumen hierher & ziehen“) – danach gilt: Daumen irgendwo auf
die untere Bildschirmhälfte legen, der Joystick entsteht dort, Ziehen
bewegt die Wusel (leicht = schleichen, voll = rennen), Loslassen =
stehen. Ein **schneller Wisch** mit dem Steuer-Daumen löst den
„Flitz!“-Dash in Wischrichtung aus (4 s Abklingzeit, kleiner Stups,
wenn er wieder bereit ist); der Flitz!-Knopf geht zusätzlich.
Wer lieber den **festen Joystick** mag (Seite einstellbar, Standard
rechts, Finger aufs Feld geht dann auch), stellt das unter
Einstellungen → Steuerung um; dort gibt es auch die Empfindlichkeit.
Oben im Spiel siehst du immer Restzeit und deinen aktuellen Platz.

## 🐾 Online-Wusel auf dem Startbildschirm

„Online“ heißt hier nur: **App geöffnet im gleichen WLAN** – kein
Server, kein Konto, nichts geht ins Internet. Wer Wuselfang im selben
WLAN offen hat, dessen Wusel läuft klein auf deiner Home-Bühne herum
(laufen, hüpfen, sich jagen, winken) – und deiner bei den anderen.
Antippen zeigt, wer es ist und ob er gerade in einer Lobby wartet oder
spielt, mit Knöpfen zu „Spiel erstellen“ und „Spiel beitreten“.

Gesendet werden nur Name, Aussehen und Status, und nur solange die App
offen ist. Abschaltbar unter **Einstellungen → Online-Wusel** (dann
siehst du niemanden und niemand sieht dich). In Gäste-WLANs, die Geräte
voneinander trennen, bleibt die Bühne leer – Hotspot hilft.

## ✨ Die Spielmodi

- **Klassisch 🏃** – Einer ist Fänger, wer gefangen wird, wird selbst
  Fänger. Punkte fürs Überleben und für jeden Fang.
- **Infektion 🦠** – Gefangene werden selbst Infizierte und jagen mit.
  Der letzte Läufer bekommt einen Bonus.
- **Versteinern 🗿** – Gefangene erstarren grau, Freunde befreien sie
  durch Berührung. Sind alle versteinert, gewinnt der Fänger.
- **Kronenklau 👑** – Wer die Krone trägt, sammelt Punkte. Berührung
  klaut sie – also wegrennen oder hinterher!
- **Bombenfangen 💣** – Die Bombe per Berührung weitergeben, bevor sie
  explodiert. Wie viel Zeit bleibt, verrät nur das immer schnellere
  Blinken.
- **Party-Mix 🎉** – Jede Runde ein anderer Modus, die Punkte zählen
  zur Gesamtrangliste zusammen.

Dazu: Jeder stellt seinen eigenen **Fang-Effekt** ein (⭐ 🎉 💖 🫧 🍀
🔥 ❄️ 🎈 🌟 💥 😍 💣) – die Bombe explodiert wirklich, die Herzen
umarmen – Antippen im Editor spielt Animation und Sound sofort ab.
Wusel und Name bleiben erhalten und lassen sich im Editor
anpassen oder dort per **🎲 Zufall**-Knopf neu würfeln.
Dazu wählt jeder eine **Persönlichkeit** (fröhlich,
schüchtern, neugierig, frech, ruhig, albern, verträumt
oder mutig): Sie ändert nur Sprüche, Lieblingstrick und
Verhalten – das Aussehen bleibt genau die Gestalt, die
du dir selbst zusammengestellt hast.
Sounds und Vibration sind abschaltbar. Dazu gibt es leise
**Menü-Musik** (synthetisiert, im Spiel aus, unter
Einstellungen → Musik abschaltbar) und kurze Jubel-Jingles –
die Wusel spricht über Sprechblasen statt Sprachausgabe.

## ⭐ Stickeralbum & Tagesüberraschung

Die eigene Wusel bleibt erhalten und begrüßt dich mit Namen –
antippen kitzelt sie (Kichern + Herzchen). Für Fänge, Krone,
Bombe, Rettungen, gespielte Modi, Familienbeiträge und Mitspieler gibt
es **Sticker** im Album (Startseite → Stickeralbum): gesammelte
bunt, offene als Silhouette mit Hinweis. Jeden Tag wartet eine
**Tagesüberraschung** 🎁 (einmal öffnen, kein Streak-Druck).
Auf dem Podium bekommt **jeder** einen freundlichen Titel –
vom Fang-Profi bis zum Gute-Laune-Wusel. Im Album steht auch
**Unsere Woche**: Runden, Fänge und Beiträge der Familie,
freundlich statt harter Rangliste. Und der Hintergrund ist
wählbar als Raum-Variante für die Zielgruppe: 🧸 Kinderzimmer
(Panorama, die Tabs fahren als ruhiger Parallax-Schwenk durch
Bett/Fenster, Schrank/Spiegel, Bücherregal und Spielkonsole),
🎸 Jugendzimmer Jungs, 🌸 Jugendzimmer Mädchen, 🛋️ Wohnzimmer,
🧶 Großeltern, 🎮 Gamer-Zimmer, 🌿 Naturzimmer, 🍼 Babyzimmer,
😎 Cool & neutral, ❄️ Wintermorgen, 🐣 Ostern oder
🎄 Weihnachten (Panorama mit Bereichen je Tab bis zur
Werkstatt bei den Optionen und großem Fenster, durch das
man wie echt nach draußen sieht – Wetter, ferne Vögel und
Licht nur dezent über dem Bild;
Event-Räume schalten sich in der Saison automatisch ein,
abschaltbar in den Optionen). Jedes Zimmer hat ein echtes Fenster
mit Wetter nach Jahreszeit und Tageszeit, Vögeln im Frühling
und Sommer, Weihnachts- und Osterdeko – inklusive Glasscheibe
mit Spiegelung, beschlagenen Ecken, Frost und Regentropfen.
Tipp aufs Fenster und Tageszeit und Wetter wechseln weiter.
Zwischen Home und Wusel flitzt dein Wusel kurz doppelt
mit schnellen Füßchen rüber, und aufgeklappt zeigt ein
Foldable Home+Wusel und Album+Optionen nebeneinander.
Die Karten sind leicht transparent, damit der Raum
durchscheint, bleiben aber immer gut lesbar. Leicht animiert (Einstellungen → Hintergrund,
Animation dort auch abschaltbar; im Spiel bleibt er ruhig, damit
die Arena im Fokus steht).

## 🎁 Extras (Spiel-Modifier)

Fünf Extras lassen sich in den Spiel-Einstellungen einzeln dazuschalten
und mit jedem Modus kombinieren – auch im Party-Mix. Der Host wählt,
alle sehen die Auswahl in der Lobby und oben im Spiel.

- **Schrumpfendes Feld 🌀** – Ab der Hälfte der Rundenzeit wird die
  Wiese langsam kleiner, bis sie am Ende nur noch etwa halb so groß
  ist. Es wird eng!
- **Freimal 🏝️** – Eine kleine Insel mit Palme: Wer draufsteht, ist
  bis zu 3 Sekunden sicher – bekommt dort aber keine Punkte. Danach
  heißt es runter von der Insel!
- **Hindernisse 🌳** – Bäume und Steine stehen auf der Wiese. Man muss
  drum herum – perfekt, um den Fänger auszutricksen.
- **Power-ups ⭐** – Alle 15 Sekunden erscheint ein Sternchen. Wer es
  einsammelt, bekommt zufällig einen Turbo-Schuh 👟 (5 Sekunden
  schneller), ein Schutzschild 🛡️ (der nächste Fang prallt ab) oder
  Doppelpunkte ✨ für 10 Sekunden.
- **Naschen 🍓** – Wie bei slither.io liegen überall Leckereien:
  Beeren 🍓 (1 Punkt), Äpfel 🍎 (2) und Kekse 🍪 (3) spawnen laufend
  einzeln und in kleinen Häufchen – einfach darüberlaufen! Selten
  gibt es eine Goldbeere ✨ oder Torte 🎂 für 10 Punkte. Die trägt
  man dann sichtbar mit goldenem Ring – wird man gefangen oder
  berührt, fällt sie zu Boden und andere können sie klauen
  (5 Punkte). Punkte gibt es sofort beim Aufheben, Verlieren kostet
  keine. Bots naschen mit, auf dem Podium steht, wer wie viel
  genascht hat, und im Stickeralbum warten Nasch-Sticker.

## 📷 Kamera: Totale oder Nah dran

Jeder Spieler stellt seine Kamera selbst ein
(**Einstellungen → Kamera**, oder mitten im Spiel über den kleinen
Kamera-Knopf unten in der Mitte): **Totale 🗺️** zeigt die ganze
Arena wie bisher. **Nah dran 🔍** zoomt wie bei slither.io auf die
eigene Wusel, die Kamera fährt sanft mit und die Wusel sind groß –
gerade auf kleinen Displays. Damit man sich nicht verirrt, gibt es
eine **Minimap** oben links in der Arena (alle Spieler als Punkte,
Fänger rot, Item-Träger golden, du weiß umringt) und **Rand-Pfeile**
zu Fängern und Item-Trägern außerhalb des Bildes. Die Einstellung
gilt nur für dein Handy, alle anderen sehen ihre eigene Ansicht.
Die Arena ist ein Rechteck und füllt den Bildschirm zwischen
HUD oben und Daumenzone unten.
**3D 🧊** ist echtes 3D: Die Kamera schwebt hinter deiner Wusel
über der Wiese, alle Wusel, Bäume, die Insel und Leckereien sind
dreidimensional – mit Minimap und Rand-Pfeilen wie im Zoom.

Die App ist warm gestaltet wie ein Kinderzimmer: Creme, Pfirsich und Wiesen-Grün, runde Knöpfe, die beim Drücken federn, und deine Wusel im Mittelpunkt. Unten gibt es eine **Tab-Leiste** wie bei Magic Sort: 🏠 Home,
🎨 Wusel, 🏆 Album und ⚙️ Optionen ganz rechts – antippen
oder wischen wechselt den Tab.

## 🪙 Punkte-Konto & gemeinsame Sitzung

Nach jeder Runde zählen deine Punkte dauerhaft auf dein
**Punkte-Konto** – egal wie viele, nichts geht verloren. Am
Rundenende fliegen Sterne und Münzen zum Zähler, der feierlich
hochzählt. Meilensteine (100 / 1.000 / 10.000) geben Sticker.
Nur Sammel-Gefühl, keine Währung, nichts zu kaufen.

Spielt ihr per WLAN zusammen, erkennt Wuselfang automatisch
eure **Spiel-Sitzung** (offene Dauer, ergibt sich aus dem
Spielen): Alle Runden mit kurzen Pausen werden zusammengezählt,
auf dem Podium siehst du kompakt Dauer, Runden und die
Mini-Rangliste. Nach 10 Minuten Pause beginnt eine neue Sitzung.

## 👨‍👩‍👧 Eltern-Modus: Familienabsprache (optional)

Für Familien gibt es einen eingebauten Eltern-Modus – komplett
optional, ohne Konto, ohne Cloud, ohne Werbung. Ohne ihn spielt
sich Wuselfang wie immer. Gedacht für Kinder von **6 bis 10**;
Jüngere spielen am besten zusammen mit einem Erwachsenen.

Seit v0.17.0 ist das eine **Familienabsprache statt
Minuten-Währung**:

- **Basiszeit gehört dem Kind:** z. B. 10 Minuten jeden Tag
  (mindestens 5), jeden Morgen neu – und sie wird **nie als
  Strafe weggenommen**. Änderungen gelten erst ab morgen,
  damit alles vorhersehbar bleibt.
- **Familienbeiträge statt Aufgaben:** „Unsere Beiträge“
  (für mich / für uns zuhause / für andere) werden gemeinsam
  abgesprochen – das Kind wählt mit aus und kann eigene
  vorschlagen. Erledigt heißt: Wusel feiert, Eltern sagen
  **„Danke! 💛“**. Beiträge sind keine Bedingung zum Spielen.
- **Zusatzzeit nur, wenn ihr wollt:** Optional können manche
  Beiträge Extra-Minuten geben (mit Tagesdeckel, Standard
  30 Minuten) – nötig ist das nicht, damit Beiträge zählen.
  Vorhandene Zusatzzeit bleibt immer erhalten.
- **Unsere Absprache:** Die App formuliert die Absprache in
  Kindersprache („… spielt jeden Tag 10 Minuten. … hilft bei:
  Tisch decken. Wenn die Zeit um ist, spielen wir die Runde
  zu Ende. Abgemacht 🤝“) – jederzeit einsehbar. Dazu eine
  freundliche Erinnerung höchstens einmal pro Beitrag und Tag
  („Heute nicht“ ist eine erlaubte Antwort) und ein optionaler
  Wochen-Review.
- **Kinderprofile** mit eigener Wusel und eigener Absprache.
  Profilwechsel geht immer nur mit PIN (Kind-PIN, sonst
  Eltern-PIN). Die laufende Runde wird immer zu Ende gespielt;
  ist die Zeit für heute um, bleibt der Wusel besuchbar und
  morgen gibt es neue Basiszeit. Zeit läuft nur beim Spielen –
  Wusel besuchen, Album schauen und Absprache lesen zählen nie.
- **Ehrlich:** Der Eltern-Modus steuert nur Wuselfang auf diesem
  Gerät. Andere Apps oder Geräte begrenzt er nicht – dafür gibt
  es Google Family Link. Alles bleibt lokal auf dem Handy,
  Eltern-PIN und Kinderprofile werden nicht in Cloud-Backups
  gesichert. Für die PIN gibt es keine Wiederherstellung –
  bitte aufschreiben und sicher verwahren.

Einschalten: **Optionen → Familienbereich**, Eltern-PIN
festlegen und dann gemeinsam mit dem Kind einrichten
(Basiszeit vereinbaren, Beiträge auswählen, Absprache
anschauen). Konzept und Entscheidungen stehen in
[`docs/ELTERN-MODUS-KONZEPT-V2.md`](docs/ELTERN-MODUS-KONZEPT-V2.md).
Wer den alten Eltern-Modus schon nutzt, verliert nichts:
Bisherige Zeit bleibt als Zusatzzeit erhalten, die Basiszeit
gibt es am Umstellungstag zusätzlich.

## 📱 Foldable, Tablet & Querformat

Wuselfang ist **Mobile First** gebaut: Auf dem Handy (hoch
wie quer) eine Spalte, Inhalt scrollt, alle Aktionen unten
in der Daumenzone, oben nur Titel und Info. Auf Tablet und
aufgeklapptem Foldable gilt Zwei-Daumen-Bedienung: Zurück
unten links, Hauptaktion unten rechts in den Ecken, Inhalt
zentriert mit begrenzter Breite, zwei Spalten nur wo
natürlich (Start, Wusel gestalten). Im Spiel nutzt die
Arena den maximalen Platz: hoch fast die volle Breite
direkt unter der kompakten Kopfzeile (Restzeit, Platz,
Modus), quer die volle Höhe; Joystick und „Flitz!“ liegen
in den unteren Ecken, die Kopfzeile zeigt nur an. Drehen während Runde oder Lobby setzt
nichts zurück. Die wenigen Regeln stehen in
[`docs/LAYOUT.md`](docs/LAYOUT.md).

## 🛠️ Für Entwickler

Native Android-App (Kotlin + Jetpack Compose, Canvas-Arena, keine
Bild-Assets für die Wusel), host-autoritative Simulation über TCP im
LAN, Discovery per mDNS/NSD mit Raumcode-Fallback. Kein Server, kein
Konto, keine neuen Dependencies fürs Netzwerk.

Setup: Gradle 9.6.0 (wrapper), Android Gradle Plugin 9.5.3
(built-in Kotlin), Kotlin 2.5.0 via Compose plugin,
Compose BOM 2024.12.01, compileSdk 37, minSdk 26, Java 17.

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Jeder Push auf `main` baut per GitHub Actions Tests + Debug-APK als
Artefakt. Signierte Releases entstehen über einen Versions-Tag
(`v0.5.0`) oder den manuell gestarteten Workflow – Ablauf und Signing
stehen in [`docs/RELEASING.md`](docs/RELEASING.md), die komplette
Planung in [`docs/SPEC.md`](docs/SPEC.md).

## Lizenz

[MIT](LICENSE) – du darfst die App und den Code frei nutzen, verändern
und weitergeben.
