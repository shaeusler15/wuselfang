# Persönlichkeiten – System und Ausbauplan

Stand: Korrektur Simon, 2026-12-25 (lokal v0.16.0, noch
kein Release). Ziel: Der Wusel ist ein Lieblingskuscheltier,
das man wiedererkennt und das einen wiedererkennt – seine
Gestalt gestaltet der Nutzer, seine Persönlichkeit macht
ihn lebendig.

## Grundregel (Simons Korrektur)

**Die Persönlichkeit bestimmt nur Verhalten – Sprechblasen,
Sprüche, Lieblingstrick, Animationen, Reaktionen. Sie
bestimmt niemals das Aussehen.** Farbe, Körperform, Ohren,
Augen, Mund und Accessoires kommen allein aus der
nutzerkonfigurierten Wusel-Gestalt (`FigureConfig`).
Ein Persönlichkeitswechsel lässt die Gestalt und alle
Zeichenparameter (2D, 3D, Vorschau-Bounds) unverändert;
das halten Tests fest (`PersonalitiesTest`).

Bis v0.15.0 hießen die Einträge „Charaktere“ und waren
Tiere (Wusel, Hase, Katze, Fuchs, Panda, Frosch, Eule,
Dino), die Ohren/Schnauze/Patches/Schnabel mitbestimmten.
Das war zu viel Interpretation und ist komplett entfernt:
keine charakterabhängige Optik mehr in `FigureDrawing`,
`WuselStage`, `ThreeDArena` oder `FigureBounds`.

## Jetzt gebaut

- **8 Persönlichkeiten**: Fröhlich 🌼, Schüchtern 🌸,
  Neugierig 🔍, Frech 😜, Ruhig 🌿, Albern 🤪,
  Verträumt 💭, Mutig ⭐. Auswahl im Wusel-Bereich
  („Persönlichkeit“, mit Hinweis, dass sie nur Sprüche/
  Trick/Verhalten ändert), bewusst gewählt (kein Zufall),
  gespeichert; Gestalt frei dazu kombinierbar.
- **Sprüche & Reaktionen** je Persönlichkeit
  (`core/Personalities.kt` als Daten): Idle-, Tipp-,
  Streichel-, Trick- und versteckte Sprüche – ohne
  Tier-Optik-Bezug (kein Miau/Quak/Bambus …).
- **Lieblingstrick** je Persönlichkeit (Fröhlich
  Purzelbaum, Schüchtern Kleiner Mut-Hopser, Albern
  Albern-Sprung …) bei langem Streicheln; die Animation
  (Drehen/Wiegen/Hüpfen, `TrickStyle`) ist reine Bewegung.
- **Streicheln** (Wisch über den Wusel): wird schläfrig-
  glücklich, Augen zu, Schnurren/Seufzen über das
  gewählte Soundpaket.
- **Er merkt sich dich**: Begrüßung nach Tageszeit,
  Freude bei Rückkehr nach Pause.
- **Kuscheltier-Leben**: ruhiges Atmen, Blinzeln,
  Ohrenwackeln (die konfigurierten Ohren), Blick folgt
  dem Finger, drehbar per Finger (federt sanft zurück,
  schaut einen an).
- **Versteckte Reaktionen**: 3× schnell antippen =
  Überraschungsspruch + Herzen, langes Streicheln =
  Trick.
- **Multiplayer/Presence**: Andere sehen die Gestalt wie
  konfiguriert; die Persönlichkeit reist als Verhalten/
  Text mit (Lobby- und Online-Wusel-Karte zeigen sie als
  Beschriftung, Online-NPCs verhalten sich entsprechend:
  Schüchterne/Ruhige wandern mehr, Freche/Mutige jagen
  gern, Alberne hüpfen/lachen viel). Protokoll-Feld
  `p<ordinal>` hinten an der Figur; alte Clients
  ignorieren es und zeigen die konfigurierte Gestalt.
- **Niedlicher in 3D**: rundere Körper, große Augen mit
  Glanz, Wangen, Füßchen, weiche Schattierung – Ohren
  allein aus der Gestalt-Auswahl, Arena-3D, Home und
  Vorschau gleich.

## Migration alt → neu

Reihenfolge/Ordinal bleibt exakt die alte, damit
gespeicherte Auswahlen und alte Protokoll-Felder
(`c<ordinal>`) auf die neue Persönlichkeit zeigen:

| Alt (v0.15.0) | Ordinal | Neu |
|---|---|---|
| WUSEL | 0 | Fröhlich 🌼 |
| HASE | 1 | Schüchtern 🌸 |
| KATZE | 2 | Neugierig 🔍 |
| FUCHS | 3 | Frech 😜 |
| PANDA | 4 | Ruhig 🌿 |
| FROSCH | 5 | Albern 🤪 |
| EULE | 6 | Verträumt 💭 |
| DINO | 7 | Mutig ⭐ |

- **Gespeichert**: neuer Key `personality`; steht nur der
  alte Key `character` mit Tier-Name, wird er migriert.
  Der alte Key wird weiter mit dem gemappten Alt-Namen
  geschrieben, damit ein Downgrade die Auswahl findet.
- **Protokoll**: neu `p<ordinal>`, alt `c<ordinal>` wird
  gelesen und gemappt; fehlend/kaputt = Fröhlich
  (Standard), nie Absturz. Das Aussehen kommt in jedem
  Fall nur aus den Gestalt-Feldern.
- **Kinderprofile**: Persönlichkeit wird mitgespeichert
  (Feld hinten an der Codec-Zeile); alte Daten ohne Feld
  lesen den Standard.

## Ausbauplan (später, vorbereitet)

Das Datenmodell ist erweiterbar: Neue Persönlichkeiten
sind ein Eintrag in `Personality` (Sprüche/Trick als
Daten) – Zeichen-Merkmale gibt es bewusst keine.
Geplant/denkbar, bewusst noch nicht gebaut:

1. **Kleidung**: Outfits als Teil der Gestalt-Auswahl
   (Schal, Mütze, Kostüme), über Sticker/Lebenspunkte
   freischaltbar, kein Shop/Geld. Kleidung ist Aussehen
   und gehört damit zur Gestalt, nicht zur Persönlichkeit.
2. **Zimmer**: Räume im Räume-Hintergrund mit Deko aus
   Erfolgen – unabhängig von der Persönlichkeit.
3. **Bindung**: Freundschafts-Level durch Spielen,
   Streicheln und Aufgaben; neue Sprüche/Tricks als
   Belohnung, ohne Druck/Streaks.
4. **Mehr Persönlichkeiten**: z. B. Stolz, Kuschelig,
   Witzig – je mit Trick und Sprüchen; Auswahl bleibt
   übersichtlich.
5. **Stimmen**: kurze echte Geräusche je Persönlichkeit
   (Kichern, Staunen, Seufzen) als CC0-Clips wie bei den
   Soundpaketen, Lizenz in docs/SOUNDS.md.
