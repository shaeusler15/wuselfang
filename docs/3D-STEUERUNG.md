# 3D-Steuerung – Arten und unsere Auswahl

Stand: v0.15.0 (Simon, 2026-12-25). Anlass: In der
3D-Ansicht schwenkte die Kamera super schnell und dadurch
unberechenbar; außerdem wirkte der Joystick weltfest
statt relativ zur Blickrichtung.

## Gängige Steuerungsarten

| Art | Wie sie funktioniert | Stärken | Schwächen |
| --- | --- | --- | --- |
| Verfolgerkamera, gedämpft | Kamera folgt der Laufrichtung mit Trägheit | Immer Blick nach vorne, wenig Eingaben | Schwindel/unberechenbar, wenn zu schnell oder ohne Totzone |
| Feste Kamera (Nordausrichtung) | Kamera schaut immer in dieselbe Richtung, Figur bewegt sich bildschirmrelativ | Maximal vorhersehbar, wie 2D-Totale | Man sieht nicht „hinter“ die Figur |
| Frei drehbar (Wisch) | Spieler dreht die Kamera selbst per Wisch, Joystick relativ zur Kamera | Volle Kontrolle, Übersicht nach Wunsch | Braucht zweiten Finger bzw. Unterbrechung |
| Twin-Stick / Zwei Daumen (PUBG Mobile) | Linker Daumen läuft, rechter Daumen wischt zum Gucken, gleichzeitig | Bewegen und Gucken unabhängig, wie große Mobile-Spiele | Zwei Daumen nötig, auf kleinem Display enger |
| Ziel-/Fänger-zentriert | Kamera hält Figur und Ziel (z. B. Fänger) im Bild | Ziel immer sichtbar | Kamera fährt fremdgesteuert, schwer vorhersehbar |
| Schräge feste Verfolgerkamera | Kamera folgt Position, aber nie der Richtung (wie 2,5D) | Ruhig, räumlich, vorhersehbar | Kein Blick hinter die Figur |

## Was Wuselfang einbaut (v0.15.0)

Vier wählbare Arten in den Einstellungen (Kamera) plus
Schnellwechsel-Knopf im Spiel, wenn 3D aktiv ist.
Auswahl wird gespeichert, Standard ist „Ruhig“.

1. **Ruhig 🧭** (Standard): Kamera folgt der Laufrichtung
   stark gedämpft (1,1/s statt vorher 3,5/s), maximale
   Drehgeschwindigkeit ~63°/s, Totzone gegen Zittern,
   steht still, wenn die Figur steht.
2. **Fest 🗺️**: Kamera bleibt in fester Ausrichtung
   (Bildschirm-oben = Norden), Steuerung bildschirmrelativ
   wie in der Totale, nur in 3D.
3. **Frei 🎥**: Wisch auf der Arena dreht die Kamera,
   Joystick relativ zur Blickrichtung.
4. **Zwei Daumen 🎮** (wie PUBG): Linker Daumen =
   Joystick zum Laufen (linke Bildschirmhälfte), rechter
   Daumen wischt auf der rechten Hälfte zum Gucken –
   gleichzeitig, Multi-Touch sauber getrennt. Dash-Knopf
   bleibt erreichbar, Wisch-Dash mit dem Lauf-Daumen geht
   weiterhin.

In allen Arten gilt: Joystick hoch = von der Kamera weg,
rechts = Bildschirm-rechts. Die Eingabe (Joystick,
Feld-Touch, Wisch-Dash) wird dafür in Weltkoordinaten
gedreht (`ThreeDControlLogic.screenInputToWorld`), in
allen Spielmodi und Extras; Minimap und Rand-Pfeile
bleiben unverändert korrekt. Simulation und Protokoll
ändern sich nicht – nur die lokale Ansicht/Steuerung.

Nicht gebaut: Ziel-/Fänger-zentrierte Kamera (fremd-
gesteuerte Fahrt widerspricht „vorhersehbar“); bei Bedarf
später als fünfte Option denkbar.
