# Layout-Regeln (Mobile First)

Bewusst einfach gehalten (v0.7.3, Kopfzeile/Arena v0.7.4, Scroll-Ränder + Hintergründe v0.7.5). Es gibt genau drei Modi,
entschieden von einer reinen Funktion
(`core/Responsive.kt`, Tests in `ResponsiveTest`):

| Modus | Fenster | Regel |
|---|---|---|
| **MOBILE** | Handy hoch, Foldable zugeklappt | Referenzfall: eine Spalte, Inhalt scrollt, primäre Aktionen/Navigation unten in der Daumenzone, oben nur Titel/Info. |
| **LANDSCAPE** | Handy quer (breiter als hoch, Höhe < 600 dp) | Gleiche Logik wie MOBILE. Im Spiel: Arena volle Höhe, Steuerung/Flitz unten links/rechts, HUD oben kompakt nur Anzeige. |
| **LARGE** | Tablet / Foldable aufgeklappt (beide Seiten ≥ 600 dp) | Zwei-Daumen-Bedienung: Aktionen/Navigation unten links und unten rechts in den Ecken, Inhalt zentriert mit Maximalbreite, zwei Spalten nur wo natürlich (Start, Figur-Editor). |

## Gemeinsame Regeln statt Sonderfälle pro Seite

- **Oben steht nur Titel/Info**, keine primären Bedienelemente.
  Zurück sitzt unten links, die Hauptaktion unten rechts
  (`ThumbNavBar` in der `bottomBar` von `AdaptiveContent`).
- Die **untere Aktionsleiste spannt immer die volle
  Fensterbreite** – auf LARGE/LANDSCAPE (ab 600 dp Breite)
  landen die Knöpfe damit in den unteren Ecken bei den
  Daumen, auf dem Handy hoch als kompakte Leiste unten.
- **Inhalt** ist zentriert und begrenzt: einspaltig max.
  720 dp, zweispaltig max. 1040 dp, statt endlos breit
  gezogen zu werden. Kurze Inhalte werden vertikal
  zentriert, lange scrollen (`CenteredScrollColumn`).
- **Scrollflächen spannen die volle Fensterbreite**
  (v0.7.5): Wischen ganz links/rechts am Bildschirmrand
  scrollt genauso wie in der Mitte. Der Inhaltsabstand
  (Zentrier-Rand + 20 dp, `LocalContentSidePadding`) wird
  deshalb erst innen im Scroll-Inhalt angewendet, nicht
  als äußerer Container/Padding um die Scrollfläche –
  sonst sind die cremefarbenen Ränder tote Fläche. Feste
  Teile (Kopfzeile, Vorschau) nutzen denselben Abstand
  als Padding; die untere Aktionsleiste bleibt fest und
  ist nicht Teil der Scrollfläche.
- **Zwei Spalten** nur auf LARGE und im breiten
  Handy-Querformat (≥ 720 dp), sonst eine Spalte.
- **Einheitliche Kopfzeile auf allen Seiten** (`AppHeader`):
  kompakt, Titel links, kleine Info darunter oder rechts
  (Version, Eltern-Timer). Die Safe Area (Abstand zu
  Status-/Navigationsleiste) hält die Wurzel in der
  `MainActivity` per `windowInsetsPadding(safeDrawing)`
  für alle Seiten gleich ein – nichts liegt unter der
  System-Uhr (targetSdk 35 erzwingt Edge-to-Edge).
- **Im Spiel** eine kompakte Kopfzeile: Restzeit, Platz,
  Modus/Modifier klein integriert, Eltern-Timer falls
  aktiv, darunter dezent der Rollen-Hinweis – keine
  gestapelten Pillen-Zeilen, kein großes Banner.
- **Arena maximal groß** (`arenaDiameterDp` in
  `core/Responsive.kt`): Hochformat fast volle Breite
  (4 dp Rand), direkt unter der Kopfzeile ausgerichtet,
  nicht vertikal mittig – unten bleibt die Daumenzone
  frei. Querformat/Foldable: kleinere Seite maximal,
  Kopfzeile/Steuerung als halbtransparentes Overlay in
  den Ecken, kein Spielfeld-Abschnitt verdeckt.
- **Im Spiel** sind Joystick(-Fläche) und Flitz immer in
  gegenüberliegenden unteren Ecken – unten sonst nichts,
  damit die Joystick-Fläche frei bleibt (v0.12.4).
- **Kamera + Abbrechen** (v0.12.4, Papas Handy/kleine
  Auflösung): kleine runde Icon-Knöpfe (48 dp) rechts in
  der Kopfzeile statt gestapelter Pillen unten in der
  Mitte. Flitz 68 dp (kompakt 60 dp, nur 💨), Hinweisfläche
  92 dp (kompakt 76 dp), fester Joystick 120 dp (kompakt
  104 dp). Kompakt = Breite < 370 dp, Höhe < 640 dp oder
  fontScale > 1,15 (`compactGameHud`); Kopfzeilen-Hinweis
  dann einzeilig. Im Zoom
  sitzt die Minimap kompakt oben links in der Arena
  (24 % der kleineren Arena-Seite, 64–120 dp), Rand-Pfeile
  am Arena-Rand – Steuerung/HUD bleiben unverändert.
- Formular-Aktionen (z. B. „Verbinden“ beim Raumcode,
  PIN-/Aufgaben-Knöpfe) bleiben beim jeweiligen Inhalt,
  damit sie nicht hinter der Tastatur verschwinden.
- Drehen/Falten während Runde oder Lobby setzt nichts
  zurück (`configChanges`, keine Activity-Neuerstellung).

- **Animierte Hintergründe** (v0.7.5, `ui/AppBackground.kt`):
  fünf wählbare Themen (🌅 Sonnenuntergang Standard, 🏔️ Berge,
  🏜️ Wüste, 🌿 Wiese, 🏠 Räume v0.14.0), per Canvas gezeichnet, füllen immer das
  ganze Fenster inkl. hinter den Systemleisten; die Safe Area
  für Inhalte bleibt. Hell + heller Schleier, damit Karten,
  Kopfzeile und Text lesbar bleiben. Animation nur im
  Vordergrund (~20 fps), abschaltbar (Einstellungen →
  Hintergrund-Animation), respektiert die System-
  Animationsskala; im Spiel/Lobby still und stärker
  aufgehellt (Arena ist Fokus).

Mehr wird erst mal nicht optimiert.

- **Tab-Leiste** (v0.10.0, Reihenfolge v0.13.0): unten
  volle Fensterbreite, 🏠 Home links, 🎨 Figur, 🏆 Album,
  ⚙️ Optionen ganz rechts (Foldable: Home/Optionen bei
  den Daumen). Home hat keine doppelten Knöpfe zu den
  Tabs; Spiel-Einstellungen als ⚙️-Icon rechts neben
  „Mit Bots üben“; Name links oben auf der Figuren-Bühne
  (nur Anzeige, Ändern im Figur-Bereich).
  Wischen wechselt den Tab (HorizontalPager); Slider und
  vertikales Scrollen in den Tabs bleiben bedienbar.
  Unterbereiche (Spiel-Einstellungen, Eltern, Lobby, Spiel)
  sind eigene Seiten mit Zurück unten, ohne Tab-Leiste.

- **OPA-Auflösung** (v0.12.1): kleines Display und/oder
  große System-Schrift (fontScale > 1,15): Home-Bühne
  150 statt 208 dp, Figur 118 statt 172 dp, Sprechblase
  kompakter (max. 3 Zeilen), Tab-Labels einzeilig
  („Optionen“ statt „Einstellungen“), Knopf-Texte
  einzeilig mit Ellipsis, Inhalt scrollt wie bisher.
  Schrift-/Displaywechsel ohne Activity-Neuerstellung.

<!-- v0.12.4 CI-Wiederholung nach rotem Lauf 51634504414 -->

- **Räume + Transparenz** (v0.14.0): Menü-Flächen
  (Karten, Buttons, Tab-Leiste) leicht transparent,
  Hintergrund scheint durch, Kontrast getestet.
  Räume-Hintergrund: Home = Bühne, Figur = Ankleide,
  Album = Sammelzimmer, Optionen/Spiel-Einstellungen/
  Eltern = Werkstatt; Tab-Wechsel blendet den Raum
  sanft über. Lobby/Spiel bleiben ruhig (Bühne,
  aufgehellt), Arena bleibt Fokus.

- **Online-Wusel** (v0.16.0): andere Wusel aus dem WLAN
  klein (40/48 dp) als NPCs nur im Bodenband unten auf
  der Home-Bühne, eigener Wusel bleibt Hauptfigur,
  Sprechblase/Name/Knöpfe frei. Max. 4 (OPA/klein) /
  6 (Handy) / 8 (groß), Rest als „+n“-Pille unten rechts;
  Status-Pille oben rechts, Name oben links gedeckelt.
