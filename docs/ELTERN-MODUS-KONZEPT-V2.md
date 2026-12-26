# Wuselfang Eltern-Modus V2 – Familienabsprache statt Minuten-Währung

Stand: 2026-12-25 · Status: **Implementiert in v0.17.0**
(Offene Entscheidungen O1–O6 alle mit der Empfehlung
übernommen: Basis-Minimum 5/Default 10, Start ab
2 Minuten, Zusatzzeit Default aus + Tagesdeckel
30 Min. + migrierte Familien zunächst an, „App offen“
abgeschafft, Hausaufgaben ohne Zusatzzeit, kein
PIN-Recovery) ·
Entscheidung von Simon nach kinderpsychologischer Empfehlung ·
Ersetzt inhaltlich die Leitidee von `docs/ELTERN-MODUS.md` (v0.7.0/v0.7.1),
löscht sie aber nicht: Das alte Dokument bleibt als Historie und
Begründung des bisherigen Stands liegen.

## 1. Die Entscheidung in einem Satz

Wuselfang bekommt eine **feste Basis-Spielzeit pro Tag, die dem Kind
gehört und nie als Strafe weggenommen wird**. Aufgaben sind keine
Währung und keine Bedingung zum Spielen, sondern **Familienbeiträge**
aus einer gemeinsamen Absprache: Die App erinnert freundlich daran und
feiert, wenn etwas erledigt ist. Minuten für Aufgaben gibt es nur noch
als **optionale Zusatzzeit**, wenn die Familie das ausdrücklich so
vereinbart.

Leitsätze (gelten als Invarianten, auch in Tests):

1. **Basiszeit ist ein Recht, kein Lohn.** Sie kommt jeden Tag neu,
   unabhängig von Verhalten, Aufgaben oder Eltern-Laune.
2. **Nichts wird als Strafe gestrichen.** Weder Basiszeit noch
   Zusatzzeit noch erledigte Beiträge. Korrekturen sind nur für
   Versehen da und stehen sichtbar im Verlauf.
3. **Beiträge sind Beitrag, nicht Bezahlung.** Ein Kind hilft, weil es
   zur Familie gehört – die App sagt Danke, sie rechnet nicht ab.
4. **Vorhersehbarkeit vor Kontrolle.** Regeln werden gemeinsam
   festgelegt, sind für das Kind jederzeit einsehbar und ändern sich
   frühestens zum nächsten Tag.
5. **Mitbestimmung ist eingebaut.** Das Kind wählt Beiträge mit aus,
   kann eigene vorschlagen und sieht die Absprache in eigenen Worten.
6. **Die laufende Runde wird immer zu Ende gespielt.** Keine Ausnahme,
   auch nicht bei Tageswechsel, leerer Zeit oder Regeländerung.
7. **Zielalter 6–10**, darunter nur mit Begleitung. Texte kurz,
   bildgestützt, große Tippflächen; keine Lese-Hürde fürs Spielen.

## 2. Warum der Umbau (Ist-Stand ehrlich benannt)

Der aktuelle Eltern-Modus (v0.7.0/v0.7.1, `core/ParentMode.kt`,
`ui/ParentModeScreens.kt`) ist technisch solide, folgt aber der
Markt-Logik „Aufgabe → Genehmigung → Minuten → Spielen“:

- Basisminuten und Aufgaben-Minuten landen im **selben Guthaben**
  (`balanceSeconds`). Ist es leer, ist Spielen blockiert, und der
  Leer-Bildschirm zeigt die nächste Aufgabe als Ausweg
  („Verdiene dir Minuten!“, „noch eine Aufgabe, dann geht's weiter!“).
  Damit ist die Aufgabe faktisch die Bedingung zum Weiterspielen.
- `dailyBaseMinutes` darf **0** sein – dann gibt es gar keine
  garantierte Basiszeit, der Total-Null-Tag ist möglich.
- Jede Aufgabe hat zwingend einen Minutenwert (5–120), Vorlagen
  5–20 Minuten. Der Preis steht auf jeder Aufgabenkarte
  („+15 Minuten ⏰“). Das trainiert: Helfen lohnt sich nur gegen Zeit.
- Eltern „genehmigen“ oder lehnen ab („Noch nicht“). Das ist eine
  Kontroll-Geste, keine Dankes-Geste.
- Basisminuten werden aufs Guthaben **addiert** und können sich über
  Tage ansammeln bzw. durch Spielen an einem Tag komplett verbraucht
  sein, sodass am nächsten Tag ohne neue Basis nichts geht, wenn die
  Basis klein eingestellt ist.

Kinderpsychologisch ist das der falsche Hebel: Belohnungssysteme
verschieben die Motivation vom Tun selbst („ich gehöre dazu, ich kann
das“) zum Preis („was bekomme ich dafür?“). Fällt der Preis weg, fällt
oft auch das Verhalten weg. Gleichzeitig brauchen Kinder in diesem
Alter vor allem **Vorhersehbarkeit, Autonomie-Erleben und Zugehörigkeit**
– genau das liefert die Familienabsprache.

Wichtig: Der Umbau ist **kein Wegwerfen**. PIN-System, Kinderprofile,
Timer-Mechanik, Tageswechsel, Verlauf, Vorlagen, Auto-Reset und die
freundlichen Leer-Zustände bleiben die technische Basis. Geändert wird
die **Semantik**: was Basiszeit ist, was Aufgaben bedeuten und welche
Texte die App benutzt.

## 3. Das neue Modell: drei getrennte Dinge

V2 trennt strikt, was V1 in einem Guthaben vermischt hat:

| Baustein | Bedeutung | Verfällt? | Wegnehmbar? |
|---|---|---|---|
| **Basiszeit heute** | Feste Spielzeit pro Tag, gehört dem Kind | Ja, am Tagesende (morgen neu) | **Nein, nie** |
| **Zusatzzeit** | Optionale Extra-Minuten (Beiträge mit Zusatz, Geschenk) | Nein, bleibt erhalten | Nein (nur Versehen-Korrektur, sichtbar) |
| **Familienbeiträge** | Abgesprochene Alltagsdinge, werden gefeiert | Wiederkehrend laut Absprache | Erledigtes bleibt erledigt |

Spielbar ist die Summe aus Basiszeit-Rest + Zusatzzeit, weiterhin
gedeckelt durch ein optionales Tagesmaximum (Familienrahmen, siehe
§6.4). Verbraucht wird **zuerst die Basiszeit** (sie verfällt ohnehin
am Abend), Zusatzzeit bleibt als Reserve erhalten. Das ist für Kinder
erklärbar: „Erst deine Zeit von heute, deine Zusatzzeit heben wir auf.“

### 3.1 Basiszeit

- Pro Kind einstellbar, **Minimum 5 Minuten, Default 10** (wie bisher),
  Maximum 120. Die 0 wird abgeschafft: Wer den Eltern-Modus einschaltet,
  vereinbart eine Basiszeit größer null. (Offene Entscheidung O1:
  Minimum/Default bestätigen.)
- Jeden Tag wird die Basiszeit **neu auf den vollen Wert gesetzt**
  (nicht addiert). Verpasste Tage summieren sich nicht, ein
  Urlaubs-Berg entsteht nicht, ein Null-Tag auch nicht.
- Basiszeit kann **nicht** durch Eltern-Aktionen reduziert werden:
  Kein „−5“-Knopf auf Basiszeit, keine Korrektur, kein Streichen bei
  Streit. Ändert die Familie die Basiszeit, gilt der neue Wert **ab
  morgen** und die App sagt das beiden Seiten („Ab morgen: 15 Minuten
  Basiszeit. Heute bleibt es bei 10.“).
- Ist die Basiszeit für heute aufgebraucht und keine Zusatzzeit da,
  ist das kein „gesperrt“, sondern ein ruhiger Tagesabschluss
  (Texte in §8). Morgen gibt es neue Basiszeit – das Kind weiß das
  vorher, es ist keine Überraschung und keine Strafe.

### 3.2 Familienbeiträge statt Aufgaben

- Umbenennung in der UI: **„Unsere Beiträge“** / „Mein Beitrag“.
  Intern darf die Klasse zunächst `ChoreTask` bleiben (siehe §10),
  sichtbar ist nur der neue Begriff.
- Ein Beitrag hat **keinen Pflicht-Minutenwert** mehr. Standard ist:
  erledigt → Danke + Feier. Zusatzzeit ist ein optionales Feld
  (`extraMinutes`, Default 0), das nur sichtbar wird, wenn die Familie
  Zusatzzeit überhaupt aktiviert hat (§3.3).
- Drei Kategorien helfen beim Absprechen und geben dem Kind Wahl:
  - **Für mich** (Zähne putzen, Ranzen packen, Zimmer)
  - **Für uns zuhause** (Tisch decken, Müll, Spülmaschine)
  - **Für andere** (etwas Nettes tun, Nachbarin helfen, trösten)
- Vorlagen bleiben, aber ohne Preis-Etikett und mit Kategorie.
  „Hausaufgaben“ bleibt als Vorlage möglich, wird aber nicht als
  Beitrag mit Zusatzzeit empfohlen (Schule ist keine Familienleistung
  gegen Spielzeit; offene Entscheidung O5).
- Ablauf: Kind tippt „Erledigt ✓“ → Wusel feiert sofort (Sprechblase,
  Konfetti je nach Bewegungs-Einstellung, Soundpaket respektiert) →
  Beitrag wartet auf **„Danke“** der Eltern statt auf „Genehmigung“.
  Eltern-Knöpfe: **„Danke! 💛“** und **„Noch nicht ganz – schau noch
  einmal“**. Letzteres setzt den Beitrag wieder auf offen, kostet
  nichts, löscht keine Feier rückwirkend und steht nicht als Fehler
  im Verlauf, sondern gar nicht oder neutral („noch einmal geschaut“).
- **Vertrauens-Beiträge** (bisher Auto-Genehmigung): Erledigt genügt,
  Danke kommt automatisch vom Wusel. Für Dinge, die niemand prüfen
  muss (Zähne putzen).
- **Kind schlägt vor:** Im Beitrags-Bereich kann das Kind einen eigenen
  Beitrag vorschlagen („Ich möchte …“ mit Vorlage-Chips + Freitext).
  Er wird erst aktiv, wenn Eltern ihn im Familienbereich bestätigen –
  Mitbestimmung mit Eltern-Rahmen, kein Alleingang.
- Keine Streaks, keine Beitrags-Rangliste zwischen Geschwistern,
  kein „du hast diese Woche weniger gemacht als …“. Die
  Wochenübersicht bleibt positiv und pro Kind getrennt
  („Diese Woche hast du 6-mal geholfen 💛“), ohne Vergleich.

### 3.3 Zusatzzeit (optional, bewusst klein gehalten)

- Familien-Einstellung **„Zusatzzeit für Beiträge“**, Default **aus**
  bei Neueinrichtung. Wer sie einschaltet, legt pro Beitrag fest, ob
  und wie viel Zusatzzeit es gibt (5er-Schritte, wie bisher).
- Zusatzzeit wird erst mit dem elterlichen „Danke“ gutgeschrieben
  (bzw. sofort bei Vertrauens-Beiträgen) und steht getrennt von der
  Basiszeit im Verlauf („+10 Min. Zusatzzeit – danke fürs Tischdecken“).
- **Tagesdeckel für Zusatzzeit aus Beiträgen** (Vorschlag: max.
  30 Minuten/Tag), damit Beiträge nicht zum Minuten-Farmen werden.
  Ist der Deckel erreicht, wird trotzdem gefeiert und gedankt, nur
  eben ohne weitere Minuten – der Text sagt das ehrlich vorher, nicht
  erst hinterher („Heute gibt es keine Zusatzzeit mehr, Danke zählt
  trotzdem 💛“). (Offene Entscheidung O3.)
- Zusatzzeit abschalten wirkt nur auf zukünftige Beiträge. Bereits
  vorhandene Zusatzzeit bleibt spielbar – versprochen ist versprochen.
- „Zeit schenken“ (+15) bleibt als Eltern-Geste und landet in der
  Zusatzzeit. Schenken ist Beziehung, kein Lohn – das darf bleiben.
- Korrektur (±) gibt es nur noch auf Zusatzzeit, nur im Elternbereich,
  immer mit Verlaufseintrag. Basiszeit ist für Korrekturen tabu.

### 3.4 Tagesmaximum als Familienrahmen

- Bleibt optional pro Kind (0 = kein Maximum). Es deckelt, wie viel
  von Basis + Zusatz an einem Tag gespielt wird; der Rest bleibt
  erhalten (Zusatz) bzw. kommt morgen neu (Basis).
- Wichtig für die Garantie: Das Tagesmaximum darf die Basiszeit nicht
  faktisch aushebeln. Regel: **Tagesmaximum ≥ Basiszeit** wird in der
  UI erzwungen (kleinere Werte werden auf die Basiszeit angehoben und
  erklärt). Sonst wäre die „garantierte“ Basiszeit eine Lüge.
- Änderungen am Tagesmaximum gelten wie Basis-Änderungen ab morgen,
  außer Erhöhungen, die sofort wirken dürfen (Großzügigkeit braucht
  keine Wartezeit, Einschränkung schon – Vorhersehbarkeit).

## 4. Die Familienabsprache (das Herz von V2)

Neu ist ein gemeinsamer Einrichtungs- und Review-Flow, der Eltern und
Kind zusammen durchläuft. Er ersetzt das bisherige „Eltern stellen
allein alles ein“.

### 4.1 Gemeinsam einrichten (erster Start des Eltern-Modus)

1. **Eltern-PIN setzen** (wie bisher, mit Warnung „keine Geburtstage“).
2. **Kind anlegen**: Name, Wusel gestalten (Kind darf selbst wählen),
   optionale Kind-PIN.
3. **Basiszeit vereinbaren**: App schlägt altersnah vor (z. B. 10–20
   Minuten), erklärt in einem Satz, was Basiszeit bedeutet:
   „Diese Zeit gehört [Name] jeden Tag. Sie wird nie weggenommen.“
   Kind sieht denselben Bildschirm – keine geheimen Einstellungen.
4. **Beiträge auswählen**: Kind wählt aus Vorlagen 2–4 Beiträge mit
   („Was möchtest du übernehmen?“), Eltern können ergänzen. Wenig
   anfangen schlägt lange Liste.
5. **Zusatzzeit-Frage** (nur Eltern, kurz erklärt, Default Nein):
   „Soll es für manche Beiträge Zusatzzeit geben? Das ist nicht nötig,
   damit Beiträge zählen.“
6. **Absprache-Karte**: Die App formuliert die Absprache in
   Kindersprache und zeigt sie beiden:
   „[Name] spielt jeden Tag 10 Minuten Wuselfang. [Name] hilft bei:
   Tisch decken, Zimmer aufräumen. Wenn die Zeit um ist, spielen wir
   die Runde zu Ende und machen morgen weiter. 💛“
   Beide tippen „Abgemacht 🤝“. Diese Karte ist jederzeit im
   Kind-Bereich einsehbar („Unsere Absprache“).

### 4.2 Wöchentlicher Review (leicht, optional)

- Einmal pro Woche (z. B. Sonntag) bietet die App im Familienbereich
  einen 2-Minuten-Review an: Was hat gut geklappt? Beiträge tauschen?
  Basiszeit anpassen (gilt ab morgen)? Kein Zwang, wegwischbar,
  keine Erinnerungs-Eskalation.
- Der Review ist der vorgesehene Ort für Regeländerungen – nicht der
  Streitmoment. Die App darf das freundlich so benennen:
  „Regeln ändern wir in Ruhe, nicht mitten im Spiel.“

### 4.3 Erinnerungen

- Nur **in der App**, keine Push-Nachrichten (Zero-Data-Prinzip bleibt).
- Höchstens eine freundliche Erinnerung pro Beitrag und Tag, wenn das
  Kind die App öffnet: „Heute wartet noch: Tisch decken 🍽️ – magst du?“
  Mit „Später“ und „Heute nicht“ (ohne Begründungspflicht, ohne
  Konsequenz außer: kein Danke, keine Zusatzzeit). „Heute nicht“ ist
  eine erlaubte Antwort – Autonomie, die nur bei Ja gilt, ist keine.
- Keine Erinnerung während einer laufenden Runde, keine Erinnerung
  an Eltern, das Kind zu kontrollieren („3 Beiträge offen!“ ist ein
  Kontroll-Text und wird nicht gebaut).

## 5. UI-Flows

### 5.1 Kind-Ansicht

- **Home**: Wusel wie bisher, dazu ruhige Zeit-Anzeige statt
  Guthaben-Banner:
  „🌅 Deine Basiszeit heute: noch 8 Minuten“ und, falls vorhanden,
  „⭐ Zusatzzeit: 12 Minuten“. Kein Rot, kein Countdown-Druck in den
  Menüs; die Timer-Pille im Spiel bleibt (5/1-Minuten-Warnungen wie
  bisher, freundlich formuliert).
- **„Unsere Absprache“** (eigener Bereich, ersetzt „Meine Aufgaben“):
  Absprache-Karte oben, darunter die heutigen Beiträge mit Kategorie-
  Icon, Status („offen“, „erledigt – wartet auf Danke 💛“,
  „danke! ✓“) und großem „Erledigt ✓“-Knopf. Zusatzzeit steht, wenn
  aktiviert, klein und sekundär am Beitrag („+10 Min. Zusatzzeit“),
  nie als Haupt-Überschrift.
- **Feier-Moment** beim Erledigen: Wusel-Sprechblase mit
  beitragsbezogenem Danke („Danke fürs Tischdecken! Jetzt können alle
  essen 🍽️💛“), Herzchen/Konfetti nach Bewegungs-Einstellung,
  Sound aus dem gewählten Soundpaket, Sticker ins Album wie bisher
  (Sticker für Beiträge bleiben – Anerkennung ohne Währung).
- **Zeit um (Basis + Zusatz leer)**: Kein Sperr-Bildschirm. Wusel
  bleibt besuchbar (streicheln, Album, Absprache ansehen geht immer),
  nur neue Spiel-Sessions starten nicht. Text siehe §8. Der Beitrags-
  Bereich wird **nicht** als Ausweg präsentiert; er ist einfach da,
  wie immer. Wenn Zusatzzeit aktiviert ist, darf ein neutraler Satz
  darauf hinweisen, ohne Druck („Zusatzzeit gibt es für Beiträge,
  wenn du magst.“).
- **Profilwechsel** wie bisher nur mit PIN (Kind-PIN oder Eltern-PIN).
  Begründung verschiebt sich leicht: Es geht nicht mehr um
  Guthaben-Shopping, sondern um „jeder hat seine eigene Absprache“.

### 5.2 Eltern-/Familienbereich

- Umbenennung in der UI: **„Familienbereich“** (PIN-geschützt wie
  bisher). Einstiegstext erklärt die Haltung in zwei Sätzen, damit
  Eltern, die das alte Modell kennen, den Wechsel verstehen.
- **„Wartet auf Danke“** statt Genehmigungs-Liste: pro Beitrag
  „Danke! 💛“ / „Noch nicht ganz“, plus „Allen danken“ statt
  „Alle genehmigen“.
- **Pro Kind**: Basiszeit (Änderung ab morgen, mit Hinweis),
  Tagesmaximum (≥ Basiszeit erzwungen), Zusatzzeit-Stand,
  „Zeit schenken 🎁“, Korrektur nur auf Zusatzzeit, Kind-PIN,
  Beiträge verwalten (Vorlagen, eigene, Kategorie, Wiederholung,
  Vertrauens-Schalter, optionale Zusatzzeit pro Beitrag),
  Verlauf (positiv formuliert, letzte 30 Einträge wie bisher).
- **Familien-Einstellungen**: Zusatzzeit an/aus + Tagesdeckel,
  „Zeit läuft“-Modus (siehe §6.3), Erinnerungen an/aus,
  wöchentlicher Review an/aus, Eltern-PIN ändern, Eltern-Modus
  deaktivieren (Daten bleiben, wie bisher).
- **Vorschläge des Kindes** erscheinen als eigene Karte:
  „[Name] möchte übernehmen: Pflanzen gießen 🌱 – Abgemacht? /
  Lieber nicht“.

### 5.3 Spiel-Screens (unverändert im Kern)

- Session betreten (Erstellen/Beitreten/Training) nur mit
  ausreichender Restzeit, neue Runde nur mit Restzeit > 0, laufende
  Runde immer zu Ende – Mechanik wie bisher, Schwelle siehe §6.2.
- Multiplayer-Regel unverändert: Die Absprache gilt nur auf dem
  eigenen Gerät, Protokoll kennt keine Zeitdaten, andere Geräte sind
  unberührt. Läuft die Zeit in einer Session aus, spielt das Kind die
  Runde zu Ende und verlässt danach freundlich (Absprache-Bildschirm
  statt neuer Runde). Als Host ist „Nochmal“ dann deaktiviert, mit
  erklärendem Text statt grauem Rätsel-Knopf.
- Update-Hinweis bleibt im Eltern-Modus ausgeblendet (wie bisher).

## 6. Regeln im Detail

### 6.1 Tageswechsel

- Neuer Tag (lokale Gerätezeit, Epoch-Day wie bisher): Basiszeit wird
  auf den vereinbarten Wert **zurückgesetzt** (nicht addiert),
  Tagesverbrauch auf 0, tägliche Beiträge wieder offen, wöchentliche
  nach 7 Tagen, „wartet auf Danke“ bleibt bestehen (ein Danke darf
  auch morgen kommen; Zusatzzeit wird dann gutgeschrieben).
- Verpasste Tage: keine Summierung, keine Nachhol-Schuld, keine
  „du hast 3 Tage nichts gemacht“-Texte. Der neue Tag ist ein
  Neustart, kein Kontoauszug.
- Tageswechsel **während** einer laufenden Runde: Die Runde läuft zu
  Ende, abgebucht wird auf den alten Tag, danach gilt der neue Tag
  mit frischer Basiszeit. Niemand verliert eine Runde an Mitternacht.
- Uhrzeit-Manipulation / Zeitzonenwechsel: Wie bisher ehrlich
  benannt – Wuselfang steuert nur sich selbst auf diesem Gerät.
  Der Timer selbst zählt monotone Vordergrund-Zeit, nicht Wanduhr.

### 6.2 Mindestzeit zum Starten

- Bisher: Session nur mit ≥ 5 Minuten. Mit garantierter Basiszeit
  von mindestens 5 Minuten wäre ein Kind mit z. B. 3 Minuten Rest
  (Basis fast verbraucht, keine Zusatzzeit) ausgesperrt, obwohl
  Zeit da ist – das widerspricht dem Garantie-Gefühl.
- Vorschlag: **Session betreten ab 2 Minuten Restzeit**, neue Runde
  ab > 0, laufende Runde immer zu Ende. Eine Runde dauert 60–120
  Sekunden, 2 Minuten reichen für Lobby + eine Runde. Warnungen
  5/1 Minute bleiben, greifen bei kleinen Resten entsprechend früher.
  (Offene Entscheidung O2.)

### 6.3 Wann läuft die Zeit?

- Bisherige Eltern-Einstellung: „Nur beim Spielen 🎮“ (Default) oder
  „Solange die App offen ist 📱“.
- Empfehlung V2: **„App offen“ abschaffen** bzw. auf „Nur beim
  Spielen“ festlegen. Wusel besuchen, Album schauen, Absprache lesen
  und Beiträge markieren sind keine Spielzeit, die man rationieren
  sollte – gerade der Wusel-Kontakt ist Bindung, kein Konsum.
  Migration: Wer „App offen“ eingestellt hat, bekommt beim ersten
  Start nach dem Update einen erklärenden Hinweis im Familienbereich
  und wird auf „Nur beim Spielen“ umgestellt. (Offene Entscheidung O4;
  Alternative: Modus behalten, aber Absprache-/Beitrags-Bereich und
  Album vom Zählen ausnehmen.)

### 6.4 Geschwister und Fairness

- Jedes Kind hat eigene Basiszeit, eigene Beiträge, eigene Absprache.
  Unterschiedliche Basiszeiten (Alter!) sind erlaubt und werden als
  normal erklärt („Jeder hat seine eigene Absprache“), nie verglichen.
- Beiträge gehören genau einem Kind (wie bisher). Gemeinsame Beiträge
  („zusammen Tisch decken“) sind ein späterer Ausbau, kein V2-Muss.
- Kein Kind kann die Zeit oder Beiträge eines anderen sehen oder
  verändern (PIN-Wechsel wie bisher).

### 6.5 Alter 6–10, darunter Begleitung

- Einrichtungs-Flow fragt kein Geburtsdatum ab (Zero-Data), zeigt aber
  einen ehrlichen Hinweis: „Wuselfang ist für Kinder von 6 bis 10.
  Jüngere spielen am besten zusammen mit einem Erwachsenen.“
- Für Begleitungs-Fälle: Basiszeit eher großzügig, Beiträge als
  gemeinsame Rituale („zusammen aufräumen“), Kind-PIN optional aus.
  Keine eigene Unter-6-Logik in V2, nur Texte und Defaults.

## 7. Datenmodell-Änderungen

Ausgangspunkt: `ParentModeState`, `ChildProfile`, `ChoreTask` in
`core/ParentMode.kt`, Persistenz als zeilenbasierter Codec
(`ParentModeCodec`, Kopfzeile `V1`) in SharedPreferences
(`data/ParentModeStore.kt`, Key `state_v1`). V2 bleibt bei diesem
Format (kein JSON, keine neue Abhängigkeit), führt aber eine
`V2`-Kopfzeile ein und liest `V1` weiter (Migration §9).

### 7.1 `ChildProfile`

| Feld | V1 | V2 |
|---|---|---|
| `balanceSeconds` | Ein Guthaben für alles | **Entfällt**, ersetzt durch zwei Felder ↓ |
| `baseRemainingSeconds` | – | **Neu**: Rest der heutigen Basiszeit, 0…Basiszeit |
| `extraBalanceSeconds` | – | **Neu**: Zusatzzeit-Reserve, Deckel wie bisher 600 Min. |
| `dailyBaseMinutes` | 0…120, Default 10 | 5…120, Default 10; 0 wird migriert (§9) |
| `pendingBaseMinutes` | – | **Neu**: vereinbarte Basiszeit ab morgen, -1 = keine Änderung |
| `dailyMaxMinutes` | 0 = unbegrenzt | Wie bisher, aber ≥ Basiszeit erzwungen |
| `usedTodaySeconds` | Tagesverbrauch | Wie bisher |
| `extraEarnedTodayMinutes` | – | **Neu**: für Zusatzzeit-Tagesdeckel |
| `lastDayEpochDay`, PIN-Felder, `history`, `figure`, `personality` | – | Unverändert |

Abgeleitete Werte (statt gespeicherter Wahrheit):

- `effectiveRemainingSeconds` = min(Tagesmaximum-Rest, falls gesetzt;
  `baseRemainingSeconds + extraBalanceSeconds`)
- `tick(seconds)`: bucht zuerst von `baseRemainingSeconds`, dann von
  `extraBalanceSeconds`, nie unter 0, nie mehr als effektiv übrig;
  `usedTodaySeconds` zählt mit.

### 7.2 `ChoreTask` → semantisch „Familienbeitrag“

| Feld | V1 | V2 |
|---|---|---|
| `minutes` | Pflicht, 5…120 | **`extraMinutes`**, 0…120, Default 0 |
| `autoApprove` | Auto-Genehmigung | **`autoThanks`** (Vertrauens-Beitrag) |
| `status` | AVAILABLE/PENDING/DONE | Gleiche Werte, neue Bedeutung: PENDING = „wartet auf Danke“ |
| `category` | – | **Neu**: `SELF` / `HOME` / `OTHERS` |
| `proposedByChild` | – | **Neu**: Vorschlag des Kindes, noch nicht aktiv |
| `repeat`, `nextAvailableEpochDay`, `title`, `childId`, `id` | – | Unverändert |

Vorlagen (`CHORE_TEMPLATES`) bekommen Kategorie und
`extraMinutes = 0` als Default; die bisherigen Minutenwerte werden
zu **Vorschlagswerten**, die nur erscheinen, wenn Zusatzzeit aktiv ist
und Eltern sie pro Beitrag übernehmen.

### 7.3 `ParentModeState`

| Feld | V2 |
|---|---|
| `extraTimeEnabled: Boolean` | **Neu**, Default false (Migration §9) |
| `extraDailyCapMinutes: Int` | **Neu**, Default 30 |
| `remindersEnabled: Boolean` | **Neu**, Default true |
| `weeklyReviewEnabled: Boolean` | **Neu**, Default true |
| `agreementVersion: Int` | **Neu**, 1 = altes Modell, 2 = Familienabsprache (für Migrations-Hinweise) |
| `timeCountMode` | Bleibt im Codec lesbar; UI bietet je nach O4 nur noch „Nur beim Spielen“ |
| PIN-Felder, `children`, `tasks`, `enabled` | Unverändert |

### 7.4 Verlauf

- Bleibt String-Liste, letzte 30 Einträge, neueste zuerst (kein
  Formatbruch nötig). Neue Einträge in neuer Sprache:
  - „🌅 Basiszeit für heute: 10 Minuten“ (nur im Eltern-Verlauf,
    nicht als Kind-Benachrichtigung)
  - „💛 Danke fürs Tischdecken 🍽️“
  - „+10 Min. Zusatzzeit – danke fürs Tischdecken ⭐“ (nur wenn aktiv)
  - „🎁 +15 Min. Zusatzzeit geschenkt“
  - Keine Einträge für „noch nicht ganz“, „heute nicht“, verpasste
    Tage oder abgelehnte Vorschläge. Der Verlauf ist ein Dankesbuch,
    kein Fehlverhalten-Protokoll.

## 8. Texte und Ton (verbindliche Beispiele)

Ton: warm, kurz, ohne Druck, ohne Vergleich, ohne „verdienen“,
ohne „gesperrt“, ohne Ausrufezeichen-Ketten. Der Wusel spricht,
nicht die Behörde.

| Situation | V1 (alt) | V2 (neu) |
|---|---|---|
| Zeit-Anzeige | „⏰ Noch 8 Minuten Spielzeit“ | „🌅 Deine Basiszeit heute: noch 8 Minuten“ |
| Fast leer | „💪 Fast geschafft – noch eine Aufgabe, dann geht's weiter! ⭐“ | „Gleich ist deine Zeit für heute um. Die Runde spielen wir zu Ende 💛“ |
| Zeit um | „Spielzeit leer – verdiene dir neue Minuten! ⭐“ | „Deine Spielzeit für heute ist um. Morgen gibt es neue Basiszeit 🌅 Dein Wusel freut sich trotzdem über deinen Besuch!“ |
| Beitrag offen | „⭐ Aufgaben warten auf dich!“ | „🍽️ Heute in unserer Absprache: Tisch decken“ |
| Erledigt | „+15 Minuten ⏰“ | „Danke fürs Tischdecken! 💛“ (Zusatzzeit klein darunter, falls aktiv) |
| Wartet | „Wartet auf Genehmigung“ | „Erledigt ✓ – wartet auf Danke 💛“ |
| Eltern-Knopf | „Genehmigen ✅“ / „Noch nicht“ | „Danke! 💛“ / „Noch nicht ganz“ |
| Absprache | – | „[Name] spielt jeden Tag 10 Minuten. [Name] hilft bei: … Wenn die Zeit um ist, spielen wir die Runde zu Ende. Abgemacht 🤝“ |
| Regeländerung | – | „Ab morgen: 15 Minuten Basiszeit. Heute bleibt es bei 10.“ |
| Erinnerung | – | „Magst du heute noch Tisch decken? 🍽️“ mit „Ja, gleich“ / „Später“ / „Heute nicht“ |

Verbotene Wörter in Kind-Texten: verdienen, Guthaben, gesperrt,
Strafe, brav, fleißig (als Bedingung), „nur noch eine Aufgabe, dann…“.
Erlaubt und erwünscht: danke, abgemacht, deine Zeit, morgen wieder,
zusammen, magst du.

## 9. Migrationsplan vom aktuellen Stand

Grundsatz: **Niemand verliert etwas durch das Update.** Kein Kind
wacht mit weniger Zeit auf, kein Beitrag verschwindet, keine PIN
ändert sich. Die Migration läuft einmalig beim ersten Laden von
`V1`-Daten und schreibt danach `V2`.

1. **Guthaben → Zusatzzeit:** `balanceSeconds` wird vollständig zu
   `extraBalanceSeconds`. Was ein Kind sich „verdient“ hat, bleibt
   seins – nur der Name ändert sich.
2. **Basiszeit heute großzügig:** `baseRemainingSeconds` wird auf die
   volle Basiszeit gesetzt, unabhängig davon, was heute schon gespielt
   wurde. Einmalige Großzügigkeit am Umstellungstag ist gewollt und
   wird im Familienbereich erklärt („Heute gibt es die Basiszeit
   zusätzlich – ab morgen läuft es wie abgemacht.“).
3. **Basiszeit 0 → 5:** Kinder mit `dailyBaseMinutes = 0` bekommen
   das neue Minimum 5, mit Hinweis im Familienbereich, dass die
   Basiszeit jetzt garantiert ist und angepasst werden kann.
4. **Aufgaben → Beiträge:** Titel, Wiederholung, Status und
   `nextAvailableEpochDay` bleiben. `minutes` wird zu `extraMinutes`
   (versprochene Minuten bleiben versprochen), `autoApprove` zu
   `autoThanks`, Kategorie wird aus der Vorlage geraten bzw. `HOME`
   als Default. Ausstehende Genehmigungen werden zu „wartet auf
   Danke“ – der Danke-Knopf schreibt die Zusatzzeit wie bisher gut.
5. **Zusatzzeit-Einstellung:** `extraTimeEnabled` startet bei
   migrierten Familien auf **true** (ihre Beiträge tragen ja
   Zusatzminuten), bei Neueinrichtungen auf **false**. Der
   Familienbereich zeigt einmalig den Hinweis, dass Zusatzzeit jetzt
   optional ist und abgeschaltet werden kann, ohne dass vorhandene
   Zusatzzeit verfällt.
6. **„Zeit läuft“-Modus:** Je nach Entscheidung O4 Umstellung auf
   „Nur beim Spielen“ mit erklärendem Hinweis, oder Beibehaltung mit
   ausgenommenen Bereichen.
7. **Verlauf:** Alte Einträge bleiben unverändert lesbar (Historie
   wird nicht umgeschrieben), neue Einträge nutzen die neue Sprache.
8. **Absprache-Karte:** Migrierte Familien bekommen beim nächsten
   Öffnen des Familienbereichs das Angebot, die Absprache gemeinsam
   anzusehen und mit „Abgemacht 🤝“ zu bestätigen – kein Zwang,
   kein Blockieren des Spiels, bis dahin gilt der migrierte Stand.
9. **Codec:** `decode` erkennt `V1` und `V2`; `encode` schreibt nur
   noch `V2`. Kaputte Zeilen werden wie bisher übersprungen statt zu
   crashen. Der SharedPreferences-Key kann `state_v1` bleiben (Inhalt
   trägt die Version), oder auf `state_v2` wechseln mit Fallback aufs
   Lesen von `state_v1` – Implementierungsdetail, Test entscheidet.

## 10. Was bleibt, was umgebaut wird

**Bleibt unverändert (bewährt, nicht anfassen):**

- Eltern-PIN + Kind-PIN, Salz + SHA-256, Fehlversuch-Verzögerung,
  Profilwechsel nur mit PIN, Eltern-PIN als Override.
- Kinderprofile mit Wusel/Persönlichkeit, Aufgaben pro Kind,
  Vorlagen-Prinzip, Wiederholung täglich/wöchentlich/einmalig,
  Auto-Reset, „alle auf einmal“-Knopf (umbenannt).
- Timer-Mechanik: monotone Vordergrund-Zeit, sekundenweise Abbuchung,
  sofort gespeichert, Warnungen 5/1 Minute, laufende Runde zu Ende,
  Hintergrund zählt nicht.
- Multiplayer-Regel nur auf dem eigenen Gerät, Protokoll unverändert,
  keine Zeitdaten im Netz.
- Zero-Data: kein Konto, keine Cloud, keine Push, kein Tracking.
  Ehrlicher Hinweis auf Family Link für Geräte-Grenzen bleibt.
- Stickeralbum, Tagesüberraschung, Podium-Titel, Wochenübersicht
  (positiv), Soundpakete, Bewegungs-Einstellung wird bei Feiern
  respektiert.

**Wird umgebaut:**

- Guthaben-Semantik: ein Topf → Basiszeit heute + Zusatzzeit (§3, §7).
- Basiszeit: addiert → täglich zurückgesetzt; 0 abgeschafft;
  Änderungen erst ab morgen; nicht streichbar.
- Aufgaben: Pflicht-Minuten → optionale Zusatzzeit; „Genehmigung“ →
  „Danke“; Kategorien; Kind-Vorschläge; Feier statt Abrechnung.
- Texte überall: „verdienen/Guthaben/gesperrt“ raus, Absprache-Sprache
  rein (§8). Betroffen: `ParentModeScreens.kt`, Timer-Banner und
  Leer-Texte in `MainActivity.kt`, Lobby-Hinweise in
  `LobbyScreens.kt`.
- Einrichtung: Eltern-allein-Formular → gemeinsamer Absprache-Flow
  mit Karte und „Abgemacht 🤝“ (§4.1).
- Leer-Zustand: Aufgaben als Ausweg → ruhiger Tagesabschluss,
  Wusel-Besuch bleibt möglich (§5.1).
- Korrektur/Geschenk: nur noch auf Zusatzzeit, Basiszeit tabu.

**Bewusst nicht in V2:** Zeitfenster („nur 16–18 Uhr“),
Wochentagspläne, gemeinsame Geschwister-Beiträge, Foto-Nachweis,
Taschengeld/Punkte/Shop, Streaks, Eltern-Push, Cloud-Sync,
fremde Apps sperren. Wie bisher: erst Alltag, dann Ausbau.

## 11. Edge Cases

- **Basiszeit kleiner als eine Runde:** Minimum 5 Minuten verhindert
  das; mit 2-Minuten-Startschwelle (O2) bleibt auch ein Rest sinnvoll
  spielbar.
- **Tagesmaximum = Basiszeit:** Zusatzzeit ist dann heute nicht
  spielbar, bleibt aber erhalten. UI erklärt das beim Einstellen,
  statt das Kind es entdecken zu lassen.
- **Zusatzzeit-Deckel erreicht, Kind erledigt weiter Beiträge:**
  Feier + Danke wie immer, Text ehrlich vorab (§3.3). Kein
  „umsonst gemacht“-Gefühl durch Schweigen.
- **Eltern danken erst Tage später:** Beitrag bleibt „wartet auf
  Danke“, Zusatzzeit wird beim Danken gutgeschrieben, Tagesdeckel
  zählt auf den Danke-Tag. Tägliche Beiträge sind am nächsten Tag
  trotzdem wieder offen (der gestrige wartet noch aufs Danke, der
  heutige ist neu) – Status muss das abbilden können; falls das
  Modell nur einen Status pro Beitrag kennt, ist das ein
  Implementierungsdetail für Phase 1 (ggf. `pendingSinceEpochDay`).
- **Kind markiert versehentlich erledigt:** „Doch nicht“-Rücknahme
  durch das Kind, solange kein Danke kam. Nach dem Danke ist es
  erledigt und bleibt es – kein Rückabwickeln von Anerkennung.
- **Eltern sagen „Noch nicht ganz“ wiederholt:** Kein Zähler, kein
  Verlaufseintrag, kein Druck. Die App mischt sich nicht in
  Erziehungsfragen ein; sie macht nur keine Strafe daraus.
- **Mitternacht in der Lobby:** Neue Runde nach Tageswechsel nutzt
  die frische Basiszeit; kein Rauswurf, keine doppelte Abbuchung.
- **App-Kill/Absturz:** Sekundenweise gespeicherte Abbuchung wie
  bisher; Basiszeit-Rest und Zusatzzeit sind persistiert, nichts
  wird doppelt gutgeschrieben (Tageswechsel idempotent über
  `lastDayEpochDay`).
- **Gerät ohne Eltern-Modus / zweites Gerät:** Wie bisher nicht
  technisch verhindert, ehrlich benannt. Die Absprache ist eine
  Familienregel, keine Kindersicherung.
- **PIN vergessen:** Wie bisher kein Recovery-Verfahren (lokal, kein
  Konto). Familienbereich-Hinweis bei Einrichtung: PIN aufschreiben
  und sicher verwahren. (Offene Entscheidung O6, ob V2 hier etwas
  ändert – Empfehlung: nein, Ehrlichkeit statt Scheinsicherheit.)
- **Kind löscht App-Daten:** Alles weg, wie bisher. Kein Schutz
  dagegen, wird nicht vorgetäuscht.
- **Sehr viele Beiträge:** UI schlägt 2–4 vor und warnt freundlich
  ab mehr als 6 aktiven Beiträgen pro Kind („Das ist viel auf einmal
  – weniger ist oft mehr 💛“), verbietet es aber nicht.
- **Barrierefreiheit:** Feier-Animationen respektieren
  „Weniger Bewegung“, TalkBack liest Absprache und Zeit-Anzeige vor,
  Tippflächen ≥ 48 dp, keine reine Farb-Codierung für Status.

## 12. Tests

Bestehend: `ParentModeTest.kt` mit 40 Tests (Basis, Aufgaben,
Genehmigung, Timer, PIN, Wechsel, Zeit-Modi, Codec). V2 passt sie an
und ergänzt gezielt – gleiche Testpyramide wie im Projekt üblich
(Unit → UI/Screenshot → Emulator-Journey).

**Anzupassen:** Basis-Tests (zurücksetzen statt addieren, Minimum 5),
Aufgaben-Tests (Danke statt Genehmigung, `extraMinutes` 0 erlaubt),
Session-Schwelle, Verlaufstexte, Codec-Runde V2.

**Neu (Unit, `core/ParentMode.kt`):**

- Invariante: Basiszeit kann durch keine Operation sinken außer durch
  Spielen und Tageswechsel (Property-artiger Test über alle
  öffentlichen Funktionen).
- Verbrauchsreihenfolge: erst Basis, dann Zusatz; nie unter 0;
  Tagesmaximum deckelt Summe, Zusatz bleibt erhalten.
- Tagesmaximum < Basiszeit wird angehoben; Basis-Änderung gilt erst
  ab morgen (`pendingBaseMinutes`), Erhöhung des Tagesmaximums sofort.
- Zusatzzeit: aus = keine Gutschrift trotz `extraMinutes`;
  Tagesdeckel greift, Feier/Danke trotzdem; Abschalten lässt
  vorhandene Zusatzzeit spielbar.
- „Noch nicht ganz“ und „Heute nicht“: kein Zeitabzug, kein
  Verlaufseintrag, Beitrag wieder offen bzw. heute pausiert.
- Migration: festes V1-Fixture (Kinder, Guthaben, Aufgaben in allen
  Status, Basis 0, „App offen“-Modus) → V2-Zustand prüfen:
  Guthaben = Zusatzzeit, Basis heute voll, PINs unverändert,
  ausstehende Danke-Fälle erhalten. Kaputte V1-Zeilen crashen nicht.
- Tageswechsel während Session, doppelte Tageswechsel-Aufrufe
  (idempotent), verpasste Tage ohne Summierung.

**Neu (UI/Emulator):**

- Einrichtungs-Flow gemeinsam durchspielen (PIN → Kind → Basis →
  Beiträge → Absprache-Karte → „Abgemacht“), Screenshots in den
  üblichen Größen inkl. kleiner Anzeige/großer Schrift (OPA-Layout).
- Kind-Journey: Basiszeit sehen, Beitrag erledigen, Feier, „wartet
  auf Danke“, Eltern danken, Zusatzzeit erscheint (falls aktiv).
- Zeit-um-Journey: ruhiger Tagesabschluss, Wusel besuchbar, neue
  Session startet nicht, laufende Runde endet normal.
- Migrations-Journey: V1-Daten einspielen, App starten, Kind hat
  Zusatzzeit + volle Basiszeit, Hinweis im Familienbereich sichtbar.

## 13. Umsetzungsphasen

Jede Phase ist für sich releasefähig; Reihenfolge nach Wirkung,
nicht nach Bequemlichkeit.

- **Phase 0 – Entscheidungen:** Offene Punkte O1–O6 mit Simon klären
  (kurz, Auswahl statt Diskussion). Kein Code.
- **Phase 1 – Semantik und Migration:** Datenmodell §7, Codec V2 +
  V1-Migration §9, Logik (Basis/Zusatz/Tick/Tageswechsel/Danke),
  Texte §8 in Kind- und Eltern-Ansicht, Leer-Zustand neu.
  Das ist der eigentliche Umbau; danach ist die App schon V2,
  auch ohne neuen Einrichtungs-Flow.
- **Phase 2 – Absprache erleben:** Gemeinsamer Einrichtungs-Flow mit
  Karte, Kategorien, Kind-Vorschläge, Feier-Momente, Erinnerungen,
  „Unsere Absprache“-Bereich.
- **Phase 3 – Review und Feinschliff:** Wöchentlicher Review,
  Wochenübersicht in neuer Sprache, Barrierefreiheit prüfen
  (TalkBack, weniger Bewegung), Store-Texte/Hilfe anpassen
  (F-Droid-Vorbereitung spricht dann von Familienabsprache,
  nicht von Aufgaben gegen Minuten).
- **Phase 4 – Aufräumen (optional, später):** Interne Umbenennungen
  (`ChoreTask` → `FamilyContribution` etc.), falls sie sich lohnen;
  kein Selbstzweck, nur wenn der Code dadurch klarer wird.

## 14. Offene Entscheidungen für Simon

Jeweils mit Empfehlung, damit Simon mit einem Satz entscheiden kann:

- **O1 – Basiszeit Minimum/Default:** Minimum 5, Default 10 Minuten
  (wie bisheriger Default, nur 0 abgeschafft)?
  *Empfehlung: ja.*
- **O2 – Start-Schwelle:** Session ab 2 Minuten Restzeit statt 5?
  *Empfehlung: ja, sonst widerspricht die Schwelle der Garantie.*
- **O3 – Zusatzzeit:** Default aus bei Neueinrichtung, Tagesdeckel
  30 Minuten, migrierte Familien behalten sie zunächst an?
  *Empfehlung: ja.*
- **O4 – „Zeit läuft“-Modus:** „Solange die App offen ist“ abschaffen
  (nur noch „Nur beim Spielen“) oder behalten mit ausgenommenen
  Bereichen (Absprache/Album/Wusel-Besuch zählen nie)?
  *Empfehlung: abschaffen, einfacher und bindungsfreundlicher.*
- **O5 – Hausaufgaben-Vorlage:** Als Beitrag ohne Zusatzzeit behalten
  oder ganz aus den Vorlagen nehmen?
  *Empfehlung: behalten, aber nie mit Zusatzzeit vorschlagen.*
- **O6 – PIN vergessen:** Weiterhin kein Recovery (ehrlich benannt)
  oder ein Eltern-Notfallweg (z. B. lange Wartezeit + Geräte-PIN)?
  *Empfehlung: kein Recovery in V2, Hinweis bei Einrichtung genügt.*

Nicht offen (durch Simons Entscheidung vom 2026-12-25 festgelegt):
Basiszeit nie als Strafe wegnehmen, Beiträge nicht als Währung oder
Spiel-Bedingung, Zusatzzeit nur optional, Vorhersehbarkeit und
Mitbestimmung, laufende Runde immer zu Ende, Zielalter 6–10 mit
Begleitung darunter.
