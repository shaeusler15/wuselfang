# Layout-Regeln (Mobile First)

Bewusst einfach gehalten (v0.7.3). Es gibt genau drei Modi,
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
- **Zwei Spalten** nur auf LARGE und im breiten
  Handy-Querformat (≥ 720 dp), sonst eine Spalte.
- **Im Spiel** sind Joystick(-Fläche) und Flitz immer in
  gegenüberliegenden unteren Ecken; Abbrechen/Verlassen ist
  eine kleine Pille unten in der Mitte zwischen den Daumen.
- Formular-Aktionen (z. B. „Verbinden“ beim Raumcode,
  PIN-/Aufgaben-Knöpfe) bleiben beim jeweiligen Inhalt,
  damit sie nicht hinter der Tastatur verschwinden.
- Drehen/Falten während Runde oder Lobby setzt nichts
  zurück (`configChanges`, keine Activity-Neuerstellung).

Mehr wird erst mal nicht optimiert.
