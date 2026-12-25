# Charaktere – System und Ausbauplan

Stand: v0.15.0 (Simon, 2026-12-25, „Alle Ideen mit
einbauen“). Ziel: Der Wusel ist ein Lieblingskuscheltier,
das man wiedererkennt und das einen wiedererkennt.

## Jetzt gebaut

- **8 Charaktere**: Wusel 🐾, Hase 🐰, Katze 🐱, Fuchs 🦊,
  Panda 🐼, Frosch 🐸, Eule 🦉, Dino 🦖. Auswahl im
  Wusel-Bereich („Charakter“), bewusst gewählt (kein
  Zufall), gespeichert; Farben/Accessoires frei dazu.
- **Persönlichkeit & Sprüche** je Charakter
  (`core/Characters.kt` als Daten): Idle-, Tipp-,
  Streichel-, Trick- und versteckte Sprüche.
- **Lieblingstrick** je Charakter (Frosch Quak-Sprung,
  Eule Kopf-Dreher, Panda Kuller-Rolle …) bei langem
  Streicheln.
- **Streicheln** (Wisch über den Wusel): wird schläfrig-
  glücklich, Augen zu, Schnurren/Seufzen über das
  gewählte Soundpaket.
- **Er merkt sich dich**: Begrüßung nach Tageszeit,
  Freude bei Rückkehr nach Pause.
- **Kuscheltier-Leben**: ruhiges Atmen, Blinzeln,
  Ohrenwackeln, Blick folgt dem Finger, drehbar per
  Finger (federt sanft zurück, schaut einen an).
- **Versteckte Reaktionen**: 3× schnell antippen =
  Überraschungsspruch + Herzen, langes Streicheln =
  Trick. Schütteln bewusst nicht (Sensor-Überraschungen
  sind auf Kindergeräten unzuverlässig; Tipp/Streichel
  deckt es ab).
- **Multiplayer**: Andere sehen den Charakter
  (Protokoll-Feld `c<ordinal>` hinten an der Figur;
  alte Clients ignorieren es und zeigen Standard-Wusel).
- **Niedlicher in 3D**: rundere Körper, große Augen mit
  Glanz, Wangen, Füßchen, weiche Schattierung, Ohren/
  Schnauze je Charakter – Arena-3D, Home und Vorschau.

## Ausbauplan (später, vorbereitet)

Das Datenmodell ist erweiterbar: Neue Charaktere sind
ein Eintrag in `CharacterKind` plus Zeichen-Merkmale.
Geplant/denkbar, bewusst noch nicht gebaut:

1. **Kleidung**: Outfits je Charakter (Schal, Mütze,
   Kostüme), über Sticker/Lebenspunkte freischaltbar,
   kein Shop/Geld.
2. **Zimmer**: Jeder Charakter bekommt ein Zimmer im
   Räume-Hintergrund (Frosch-Teich, Eulen-Baumhaus …),
   mit Deko aus Erfolgen.
3. **Bindung**: Freundschafts-Level durch Spielen,
   Streicheln und Aufgaben; neue Sprüche/Tricks als
   Belohnung, ohne Druck/Streaks.
4. **Mehr Charaktere**: z. B. Pinguin, Koala, Axolotl –
   je mit Trick und Sprüchen; Auswahl bleibt übersichtlich.
5. **Stimmen**: kurze echte Geräusche je Charakter
   (Quak, Miau, Schnurren) als CC0-Clips wie bei den
   Soundpaketen, Lizenz in docs/SOUNDS.md.
