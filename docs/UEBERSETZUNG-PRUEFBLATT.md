# Wuselfang – Übersetzungs-Prüfblatt Deutsch / Englisch / Bayerisch

Stand: 25.12.2026, aus dem Code extrahiert (v0.16.1 plus laufender v0.17.0-Umbau Eltern-Modus; siehe Unsicherheiten unten). **779 Texte** (A–E, Dubletten zusammengeführt). Kein Text hier ist schon festgelegt – alles ist Vorschlag mit Prüfstatus **offen**.

## So prüft ihr (Simon + Familie)

1. **Laut vorlesen:** Bayerische Spalte laut lesen. Klingt es wie gesprochen – oder wie Hochdeutsch mit Dialektworten? Wo ihr stolpert oder lacht, markieren: Status auf `ändern` setzen und Wunsch daneben schreiben.
2. **Kinder-Test:** Englische und bayerische Sätze einem Kind vorlesen bzw. zeigen. Versteht es ohne Erklärung, was zu tun ist? Besonders Buttons, Hinweise im Spiel und Eltern-Modus.
3. **Kürze prüfen:** Buttons und Pillen müssen kurz bleiben (siehe Länge unten). Lange englische Sätze sind okay, wenn sie in Karten stehen.
4. **Glossar zuerst festlegen:** Die Kernbegriffe unten entscheiden, dann zieht sich das durch alle Zeilen.
5. Status-Werte: `offen` → `ok` / `ändern: …` / `weg` (Text verschwindet mit v0.17).

## Platzhalter

- `%s` = Text wird eingesetzt (Name, Titel, Label, Emoji, Version, IP …). Reihenfolge und Anzahl müssen in allen Sprachen gleich bleiben.
- `%d` = ganze Zahl wird eingesetzt (Punkte, Minuten, Anzahl …).
- Achtung Plural: Viele Vorlagen sagen immer „%d Minuten/Bots/Runden“, auch bei 1. Einzahl-Varianten sind als eigene Zeilen aufgenommen, wo es sie im Code gibt; sonst muss die Umsetzung Pluralregeln bekommen – Entscheidung offen.
- Eigene Namen und selbst geschriebene Beitragstitel werden nicht übersetzt; sie landen in den `%s`-Stellen.

## Länge und Umbruch

- Englisch ist oft 10–20 % länger, Bayerisch ähnlich lang wie Deutsch. Kritisch: Tab-Namen, Buttons („Spiel erstellen“, „Nochmal!“, „Raus“), Rang-Pille, Joystick-Hinweise, Modus-Namen auf Bildkarten.
- Lange Erklärungstexte (Online-Wusel, Eltern-Infokarte, Kamera) stehen in Karten und dürfen umbrechen – dort zählt Verständlichkeit, nicht Kürze.
- Sprechblasen: kurz und laut lesbar; Emoji am Ende bleibt.
- Vor Festlegung: Screenshots der Hauptbildschirme in allen drei Sprachen, kleines Display + große Schrift (OPA-Layout) mitprüfen.

## Glossar Kernbegriffe (Vorschlag, bitte festlegen)

| Begriff | Deutsch | Englisch | Bayerisch | Anmerkung |
|---|---|---|---|---|
| Wusel | Wusel | Wusel | Wusel | Eigenname, bleibt überall; Plural englisch „Wusels“ prüfen |
| Fänger | Fänger | catcher / chaser | Fänger / Fanga | „catcher“ kindereinfach; „chaser“ näher an Fangen-Spielen – festlegen |
| Läufer | Läufer | runner | Läufer | |
| Lobby | Lobby | lobby | Lobby | Lehnwort bleibt |
| Runde | Runde | round | Rund / Runde | Bayerisch kurz „Rund“ in Pillen, sonst „Runde“ |
| Beitrag | Beitrag | helping job | Beitrag | Nicht „chore“ (Pflicht-Ton), nicht „contribution“ (abstrakt) |
| Basiszeit | Basiszeit | base play time | Basiszeit | Erklärter Familienbegriff; Alternative „feste Spielzeit jeden Tag“ |
| Zusatzzeit | Zusatzzeit | extra time | Zusatzzeit | |
| Spielzeit | Spielzeit | play time | Spielzeit / Spuizeit | |
| Freimal | Freimal | safe spot / safe island | Freimal | Spielbegriff, englisch festlegen |
| Flitzen / Flitz | flitzen | zoom | flitzen | |
| Host | Host | host | Host | Lehnwort bleibt |
| Raumcode | Raumcode | room code | Raumcode | |
| Punkte-Konto | Punkte-Konto | points bank | Punkte-Konto | |
| Eltern-Modus | Eltern-Modus | parent mode / grown-ups mode | Eltern-Modus | Englisch festlegen |
| Aufgabe (alt, V1) | Aufgabe | task / job | Aufgabe | Wird in V2 durch Beitrag ersetzt |

## A – Modi, Extras, Persönlichkeiten, Sprüche, Sticker, Hintergründe, Kamera, Sounds

| ID | Kontext | Deutsch | Englisch | Bayerisch | Status |
|---|---|---|---|---|---|
| A001 | Modus-Name | Klassisch 🏃 | Classic 🏃 | Klassisch 🏃 | offen |
| A002 | Modus-Beschreibung | Ein Fänger mit rotem Schal! Wer gefangen wird, wird selbst Fänger. Punkte fürs Weglaufen und Fangen. | One chaser wears a red scarf! If you get caught, you become a chaser. Get points for running away and catching. | A Fänger mit am roten Schal! Wer gfangt werd, werd selber Fänger. Punkte gibt's fürs Weglaffa und Fanga. | offen |
| A003 | Modus-Name | Infektion 🦠 | Infection 🦠 | Infektion 🦠 | offen |
| A004 | Modus-Beschreibung | Vorsicht, ansteckend! Gefangene werden selbst Infizierte und jagen mit. Der letzte Läufer bekommt einen dicken Bonus! | Careful, it spreads! Caught players become infected and join the hunt. The last runner gets a big bonus! | Aufpassn, des steckt o! Wer gfangt werd, werd selber infiziert und jagt mit. Der letzte Läufer kriagt an dicken Bonus! | offen |
| A005 | Modus-Name | Versteinern 🗿 | Freeze Tag 🗿 | Versteinern 🗿 | offen |
| A006 | Modus-Beschreibung | Gefangene erstarren zu Stein! Freunde können sie durch Berührung befreien. Schafft der Fänger alle? | Caught players turn to stone! Friends can free them by touching them. Can the chaser catch everyone? | Wer gfangt werd, erstarrt zu Stein! Freunde kenna eam durch Ofassn befrein. Schafft der Fänger alle? | offen |
| A007 | Modus-Name | Kronenklau 👑 | Crown Steal 👑 | Kronenklau 👑 | offen |
| A008 | Modus-Beschreibung | Wer die Krone trägt, sammelt 2 Punkte pro Sekunde und ist ein bisschen schneller! Berührung klaut die Krone (+5), danach 1 Sekunde Klauschutz. | The crown wearer gets 2 points per second and is a bit faster! Touch them to steal the crown (+5). Then no stealing for 1 second. | Wer d'Kron trogt, sammelt 2 Punkte pro Sekund und is a bissl schneller! Ofassn klaut d'Kron (+5), danach 1 Sekund Klauschutz. | offen |
| A009 | Modus-Name | Bombenfangen 💣 | Bomb Tag 💣 | Bombenfangen 💣 | offen |
| A010 | Modus-Beschreibung | Die Bombe tickt! Gib sie per Berührung weiter (+5), bevor sie explodiert (−20). Je schneller sie blinkt, desto knapper wird es! | The bomb is ticking! Pass it on by touching someone (+5) before it explodes (−20). The faster it flashes, the less time you have! | D'Bomb tickt! Gib's durch Ofassn weida (+5), bevor's explodiert (−20). Je schneller's blinkt, desto knapper werd's! | offen |
| A011 | Modus-/Sticker-Name | Party-Mix 🎉 | Party Mix 🎉 | Party-Mix 🎉 | offen |
| A012 | Modus-Beschreibung | Jede Runde ein anderer Modus! Die Punkte zählen zur Gesamtrangliste zusammen – wer führt nach vielen Runden? | A different mode every round! All points count together. Who is first after many rounds? | Jede Rund a andrer Modus! D'Punkte zähln zur Gesamtrangliste zam – wer führt nach vui Rundn? | offen |
| A013 | Extra-Name | Schrumpfendes Feld 🌀 | Shrinking Field 🌀 | Schrumpfendes Feld 🌀 | offen |
| A014 | Extra-Beschreibung | Ab der Halbzeit wird das Feld langsam kleiner, bis nur noch gut die Hälfte übrig ist. Niemand scheidet aus! | After half-time, the field slowly gets smaller until only about half is left. Nobody is out! | Ab der Halbzeit werd des Feld langsam kleiner, bis nur no gut d'Hälfte übrig is. Koana scheidet aus! | offen |
| A015 | Extra-Name | Freimal 🏝️ | Safe Island 🏝️ | Freimal 🏝️ | offen |
| A016 | Extra-Beschreibung | Auf der hellen Insel bist du kurz sicher – aber nur 3 Sekunden und ohne Punkte! | On the bright island you are safe for a short time – but only for 3 seconds and with no points! | Auf der hellen Insel bist kurz sicher – aber nur 3 Sekundn und ohne Punkte! | offen |
| A017 | Extra-Name | Hindernisse 🌳 | Obstacles 🌳 | Hindernisse 🌳 | offen |
| A018 | Extra-Beschreibung | Bäume und Steine stehen im Feld. Drumherum flitzen statt hindurch! | Trees and rocks are in the field. Run around them, not through them! | Bäume und Steine stehn im Feld. Drumherum flitzen statt durch! | offen |
| A019 | Extra-Name | Power-ups ⭐ | Power-ups ⭐ | Power-ups ⭐ | offen |
| A020 | Extra-Beschreibung | Alle paar Sekunden erscheint ein Sternchen: Turbo-Schuh 👟, Schutzschild 🛡️ oder Doppelpunkte ✨! | Every few seconds, a little star appears: Turbo Shoe 👟, Shield 🛡️ or Double Points ✨! | Alle paar Sekundn erscheint a Sternderl: Turbo-Schuh 👟, Schutzschild 🛡️ oder Doppelpunkte ✨! | offen |
| A021 | Extra-Name | Naschen 🍓 | Snacking 🍓 | Naschen 🍓 | offen |
| A022 | Extra-Beschreibung | Leckereien liegen überall: Darüberlaufen gibt Punkte! Goldbeere ✨/Torte 🎂 geben 10 – aber wer dich fängt, lässt sie fallen und kann sie klauen! | Treats are everywhere: Run over them for points! A Gold Berry ✨ or Cake 🎂 gives 10 – but if someone catches you, you drop it and they can steal it! | Leckereien liegn überall: Drüberlaffa gibt Punkte! Goldbeere ✨/Torte 🎂 gebn 10 – aber wer di fangt, lässt sie falln und ko sie klaun! | offen |
| A023 | Hindernis | Baum 🌳 | Tree 🌳 | Baum 🌳 | offen |
| A024 | Hindernis | Stein 🪨 | Rock 🪨 | Stein 🪨 | offen |
| A025 | Power-up | Turbo-Schuh 👟 | Turbo Shoe 👟 | Turbo-Schuh 👟 | offen |
| A026 | Power-up | Schutzschild 🛡️ | Shield 🛡️ | Schutzschild 🛡️ | offen |
| A027 | Power-up | Doppelpunkte ✨ | Double Points ✨ | Doppelpunkte ✨ | offen |
| A028 | Persönlichkeit | Fröhlich 🌼 | Happy 🌼 | Fröhlich 🌼 | offen |
| A029 | Persönlichkeit-Beschreibung | Flink, fröhlich und immer bereit zum Flitzen. | Quick, happy and always ready to zoom. | Flink, fröhlich und immer bereit zum Flitzen. | offen |
| A030 | Lieblingstrick/Sticker | Purzelbaum 🤸 | Somersault 🤸 | Purzelbaum 🤸 | offen |
| A031 | Trickspruch | Wheee, Purzelbaum! 🤸✨ | Wheee, somersault! 🤸✨ | Wheee, Purzelbaum! 🤸✨ | offen |
| A032 | Streichelspruch | Mmmh … Streicheln ist das Beste … 😌💖 | Mmmh … Stroking is the best … 😌💖 | Mmmh … Streicheln is des Beste … 😌💖 | offen |
| A033 | Versteckter Spruch | Hihi, du hast meinen Kitzelpunkt gefunden! 🤭 | Hee-hee, you found my tickle spot! 🤭 | Hihi, du hast mein Kitzelpunkt gfundn! 🤭 | offen |
| A034 | Wartespruch | Ich übe schon mal Flitzen … 💨 | I am practising zooming … 💨 | I üb scho mal Flitzen … 💨 | offen |
| A035 | Wartespruch | Fang mich doch! 😜 | Catch me if you can! 😜 | Fang mi doch! 😜 | offen |
| A036 | Wartespruch | Heute fühle ich mich superschnell! 🚀 | Today I feel super fast! 🚀 | Heit fühl i mi superschnell! 🚀 | offen |
| A037 | Antippspruch | Hihi, das kitzelt! 💖 | Hee-hee, that tickles! 💖 | Hihi, des kitzelt! 💖 | offen |
| A038 | Antippspruch | Nochmal! Nochmal! 🎉 | Again! Again! 🎉 | Nomoi! Nomoi! 🎉 | offen |
| A039 | Persönlichkeit | Schüchtern 🌸 | Shy 🌸 | Schüchtern 🌸 | offen |
| A040 | Persönlichkeit-Beschreibung | Sanft und leise, braucht ein bisschen Mut – dann hoppelt er los. | Gentle and quiet. He needs a little courage – then he hops off. | Sanft und leise, braucht a bissl Mut – dann hoppelt er los. | offen |
| A041 | Lieblingstrick | Kleiner Mut-Hopser | Little Brave Hop | Kleiner Mut-Hopser | offen |
| A042 | Trickspruch | Hopp … ich trau mich! 🌸✨ | Hop … I can do it! 🌸✨ | Hopp … i trau mi! 🌸✨ | offen |
| A043 | Streichelspruch | Oh … so gemütlich … danke … 😌💖 | Oh … so cosy … thank you … 😌💖 | Oh … so gemütlich … danke … 😌💖 | offen |
| A044 | Versteckter Spruch | Psst … du bist mein Lieblingsmensch. 🌸💖 | Psst … you are my favourite person. 🌸💖 | Psst … du bist mei Lieblingsmensch. 🌸💖 | offen |
| A045 | Wartespruch | Ob heute jemand mit mir spielt? 🌼 | Will someone play with me today? 🌼 | Ob heit jemand mit mir spielt? 🌼 | offen |
| A046 | Wartespruch | Leise hopsen macht gute Laune … 🌸 | Quiet hopping makes me happy … 🌸 | Leise hopsen macht gute Laune … 🌸 | offen |
| A047 | Wartespruch | Ich höre alles, ganz leise … 👂 | I hear everything, very quietly … 👂 | I hör ois, ganz leise … 👂 | offen |
| A048 | Antippspruch | Huch! Das kitzelt … hihi. 🌸 | Ooh! That tickles … hee-hee. 🌸 | Huch! Des kitzelt … hihi. 🌸 | offen |
| A049 | Antippspruch | Danke, dass du da bist. 💖 | Thank you for being here. 💖 | Danke, dass du da bist. 💖 | offen |
| A050 | Persönlichkeit | Neugierig 🔍 | Curious 🔍 | Neugierig 🔍 | offen |
| A051 | Persönlichkeit-Beschreibung | Neugierig und wach, will alles entdecken und ausprobieren. | Curious and awake, wants to discover and try everything. | Neugierig und wach, will ois entdecken und ausprobiern. | offen |
| A052 | Lieblingstrick | Entdecker-Kreisel | Explorer Spin | Entdecker-Kreisel | offen |
| A053 | Trickspruch | Schau mal! Ich dreh mich im Kreis! 🔍🌀 | Look! I am spinning round! 🔍🌀 | Schau mal! I dreh mi im Kreis! 🔍🌀 | offen |
| A054 | Streichelspruch | Mmmh … nicht aufhören … 😌💖 | Mmmh … do not stop … 😌💖 | Mmmh … ned aufhörn … 😌💖 | offen |
| A055 | Versteckter Spruch | Geheimnis: Ich hab dich total lieb. 🔍💖 | Secret: I like you so much. 🔍💖 | Geheimnis: I hab di total lieb. 🔍💖 | offen |
| A056 | Wartespruch | Was ist denn da drüben? 🔍 | What is over there? 🔍 | Was is denn da drüben? 🔍 | offen |
| A057 | Wartespruch | Ich übe mein leises Anschleichen … 🐾 | I am practising sneaking quietly … 🐾 | I üb mei leises Anschleichen … 🐾 | offen |
| A058 | Wartespruch | Heute entdecke ich was Neues! ✨ | Today I will discover something new! ✨ | Heit entdeck i was Neues! ✨ | offen |
| A059 | Antippspruch | Hihi! Nochmal streicheln! 💖 | Hee-hee! Stroke me again! 💖 | Hihi! Nomoi streicheln! 💖 | offen |
| A060 | Antippspruch | Du bist lieb. Erzähl mir was! 🌼 | You are kind. Tell me something! 🌼 | Du bist lieb. Erzähl mir was! 🌼 | offen |
| A061 | Persönlichkeit | Frech 😜 | Cheeky 😜 | Frech 😜 | offen |
| A062 | Persönlichkeit-Beschreibung | Schlau und frech, kennt jedes Versteck. | Clever and cheeky, knows every hiding place. | Schlau und frech, kennt jedes Versteck. | offen |
| A063 | Lieblingstrick | Frech-Wirbel | Cheeky Whirl | Frech-Wirbel | offen |
| A064 | Trickspruch | Schau, wie ich wirble! 😜✨ | Look how I whirl! 😜✨ | Schau, wie i wirble! 😜✨ | offen |
| A065 | Streichelspruch | Mmmh, das mag ich … 😌💖 | Mmmh, I like that … 😌💖 | Mmmh, des mag i … 😌💖 | offen |
| A066 | Versteckter Spruch | Psst … du bist mein bester Freund. 😜🤫 | Psst … you are my best friend. 😜🤫 | Psst … du bist mei bester Freund. 😜🤫 | offen |
| A067 | Wartespruch | Ich kenne ein Versteck … 🌲 | I know a hiding place … 🌲 | I kenn a Versteck … 🌲 | offen |
| A068 | Wartespruch | Schlau und schnell, das bin ich! 😜 | Clever and fast, that is me! 😜 | Schlau und schnell, des bin i! 😜 | offen |
| A069 | Wartespruch | Fang mich doch – wenn du kannst! 😏 | Catch me – if you can! 😏 | Fang mi doch – wenn du kannst! 😏 | offen |
| A070 | Antippspruch | Hihi, erwischt! 😜 | Hee-hee, got me! 😜 | Hihi, erwischt! 😜 | offen |
| A071 | Antippspruch | Du hast mich gefunden! 💖 | You found me! 💖 | Du hast mi gfundn! 💖 | offen |
| A072 | Persönlichkeit | Ruhig 🌿 | Calm 🌿 | Ruhig 🌿 | offen |
| A073 | Persönlichkeit-Beschreibung | Ruhig und knuddelig, liebt Pausen und Gemütlichkeit. | Calm and cuddly, loves breaks and being cosy. | Ruhig und knuddelig, liebt Pausen und Gemütlichkeit. | offen |
| A074 | Lieblingstrick | Kuller-Rolle | Roly-Poly Roll | Kuller-Rolle | offen |
| A075 | Trickspruch | Kuller-kuller … Plumps! 🌿✨ | Roll, roll … Plop! 🌿✨ | Kuller-kuller … Plumps! 🌿✨ | offen |
| A076 | Streichelspruch | Brummm … sooo gemütlich … 🌿😌 | Hummm … sooo cosy … 🌿😌 | Brummm … sooo gemütlich … 🌿😌 | offen |
| A077 | Versteckter Spruch | Du bist mein Lieblings-Knuddelmensch. 🌿💖 | You are my favourite cuddle person. 🌿💖 | Du bist mei Lieblings-Knuddelmensch. 🌿💖 | offen |
| A078 | Wartespruch | Erst eine Pause, dann Flitzen. 🌿 | First a break, then zooming. 🌿 | Erst a Pause, dann Flitzen. 🌿 | offen |
| A079 | Wartespruch | Gemütlich ist auch schnell genug. 😌 | Cosy is fast enough too. 😌 | Gemütlich is aa schnell gnug. 😌 | offen |
| A080 | Wartespruch | Ich träume von einer Hängematte … 🌿 | I dream of a hammock … 🌿 | I träum von ana Hängematte … 🌿 | offen |
| A081 | Antippspruch | Brummel-brummel, danke! 🌿 | Rumble, rumble, thank you! 🌿 | Brummel-brummel, danke! 🌿 | offen |
| A082 | Antippspruch | Knuddeln geht immer! 💖 | Cuddles are always good! 💖 | Knuddeln geht immer! 💖 | offen |
| A083 | Persönlichkeit | Albern 🤪 | Silly 🤪 | Albern 🤪 | offen |
| A084 | Persönlichkeit-Beschreibung | Albern und sprungstark, lacht über jeden Quatsch. | Silly and bouncy, laughs at every joke. | Albern und sprungstark, lacht über jeden Quatsch. | offen |
| A085 | Lieblingstrick | Albern-Sprung | Silly Jump | Albern-Sprung | offen |
| A086 | Trickspruch | Hüpf-hüpf! Riesensprung! 🤪💦 | Hop, hop! Giant jump! 🤪💦 | Hüpf-hüpf! Riesensprung! 🤪💦 | offen |
| A087 | Streichelspruch | Hihi … sooo entspannt … 🤪😌 | Hee-hee … sooo relaxed … 🤪😌 | Hihi … sooo entspannt … 🤪😌 | offen |
| A088 | Versteckter Spruch | Hahaha! Du bist mein Lieblingsmensch! 🤪💖 | Hahaha! You are my favourite person! 🤪💖 | Hahaha! Du bist mei Lieblingsmensch! 🤪💖 | offen |
| A089 | Wartespruch | Heute wird gehüpft und gelacht! 🤪 | Today we hop and laugh! 🤪 | Heit werd ghüpft und glacht! 🤪 | offen |
| A090 | Wartespruch | Pfützen sind die besten Spielplätze! 💦 | Puddles are the best places to play! 💦 | Pfützen san die besten Spielplätze! 💦 | offen |
| A091 | Wartespruch | Ich übe meinen Weitsprung … 🏅 | I am practising my long jump … 🏅 | I üb mein Weitsprung … 🏅 | offen |
| A092 | Antippspruch | Hihi, das kitzelt! 🤪 | Hee-hee, that tickles! 🤪 | Hihi, des kitzelt! 🤪 | offen |
| A093 | Antippspruch | Hüpf-hüpf, nochmal! 💖 | Hop, hop, again! 💖 | Hüpf-hüpf, nomoi! 💖 | offen |
| A094 | Persönlichkeit | Verträumt 💭 | Dreamy 💭 | Verträumt 💭 | offen |
| A095 | Persönlichkeit-Beschreibung | Verträumt und wachsam, denkt an Sterne und Geschichten. | Dreamy and watchful, thinks of stars and stories. | Verträumt und wachsam, denkt an Sterne und Gschichten. | offen |
| A096 | Lieblingstrick | Traum-Wiegen | Dream Sway | Traum-Wiegen | offen |
| A097 | Trickspruch | Schau: Ich wiege mich wie im Traum … 💭🌀 | Look: I sway like in a dream … 💭🌀 | Schau: I wieg mi wie im Traum … 💭🌀 | offen |
| A098 | Streichelspruch | Mmmh … so schön ruhig … 💭😌 | Mmmh … so nice and calm … 💭😌 | Mmmh … so schön ruhig … 💭😌 | offen |
| A099 | Versteckter Spruch | Ich hab dich schon lange lieb. 💭💖 | I have liked you for a long time. 💭💖 | I hab di scho lang lieb. 💭💖 | offen |
| A100 | Wartespruch | Ich sehe dich … 👀 | I see you … 👀 | I seh di … 👀 | offen |
| A101 | Wartespruch | Nachts träume ich am schönsten. 🌙 | My best dreams come at night. 🌙 | Nachts träum i am schönsten. 🌙 | offen |
| A102 | Wartespruch | Leise flitzen, schön träumen. 💭 | Zoom quietly, dream nicely. 💭 | Leise flitzen, schön träumen. 💭 | offen |
| A103 | Antippspruch | Hihi, das kitzelt … 💭 | Hee-hee, that tickles … 💭 | Hihi, des kitzelt … 💭 | offen |
| A104 | Antippspruch | Danke, lieber Mensch. 💖 | Thank you, kind human. 💖 | Danke, lieber Mensch. 💖 | offen |
| A105 | Persönlichkeit | Mutig ⭐ | Brave ⭐ | Mutig ⭐ | offen |
| A106 | Persönlichkeit-Beschreibung | Stark, mutig und lieb, stampft fröhlich durch die Arena. | Strong, brave and kind, stomps happily through the arena. | Stark, mutig und lieb, stampft fröhlich durch d'Arena. | offen |
| A107 | Lieblingstrick | Mut-Stampf-Tanz | Brave Stomp Dance | Mut-Stampf-Tanz | offen |
| A108 | Trickspruch | Stampf-stampf! Mut-Tanz! ⭐🎵 | Stomp, stomp! Brave dance! ⭐🎵 | Stampf-stampf! Mut-Tanz! ⭐🎵 | offen |
| A109 | Streichelspruch | Mmmh … mutig sein macht müde und glücklich. ⭐😌 | Mmmh … being brave makes me tired and happy. ⭐😌 | Mmmh … mutig sei macht müde und glücklich. ⭐😌 | offen |
| A110 | Versteckter Spruch | Das heißt: Ich mag dich! ⭐💖 | That means: I like you! ⭐💖 | Des heißt: I mag di! ⭐💖 | offen |
| A111 | Wartespruch | Ich bin mutig und lieb! ⭐ | I am brave and kind! ⭐ | I bin mutig und lieb! ⭐ | offen |
| A112 | Wartespruch | Stampfen macht stark! 💪 | Stomping makes you strong! 💪 | Stampfen macht stark! 💪 | offen |
| A113 | Wartespruch | Zusammen schaffen wir alles! ✨ | Together we can do everything! ✨ | Zam schaffen mir ois! ✨ | offen |
| A114 | Antippspruch | Haha! Das kitzelt! ⭐ | Haha! That tickles! ⭐ | Haha! Des kitzelt! ⭐ | offen |
| A115 | Antippspruch | Mutige Wusel mögen Streicheln! 💖 | Brave Wusels like being stroked! 💖 | Mutige Wusel mögn Streicheln! 💖 | offen |
| A116 | Begrüßung morgens, %s Name, %s Emoji | Guten Morgen, %s! ☀️ Ich hab dich vermisst! %s💖 | Good morning, %s! ☀️ I missed you! %s💖 | Guatn Morgen, %s! ☀️ I hab di vermisst! %s💖 | offen |
| A117 | Begrüßung morgens | Guten Morgen, %s! ☀️ Bereit zum Flitzen? 💨 | Good morning, %s! ☀️ Ready to zoom? 💨 | Guatn Morgen, %s! ☀️ Bereit zum Flitzen? 💨 | offen |
| A118 | Begrüßung mittags | Hallo, %s! 🌼 Ich hab dich vermisst! %s💖 | Hello, %s! 🌼 I missed you! %s💖 | Hallo, %s! 🌼 I hab di vermisst! %s💖 | offen |
| A119 | Begrüßung mittags | Hallo, %s! 🌼 Bereit zum Flitzen? 💨 | Hello, %s! 🌼 Ready to zoom? 💨 | Hallo, %s! 🌼 Bereit zum Flitzen? 💨 | offen |
| A120 | Begrüßung nachmittags | Schön, dich zu sehen, %s! 🌈 Ich hab dich vermisst! %s💖 | Nice to see you, %s! 🌈 I missed you! %s💖 | Schön, di zu sehn, %s! 🌈 I hab di vermisst! %s💖 | offen |
| A121 | Begrüßung nachmittags | Schön, dich zu sehen, %s! 🌈 Bereit zum Flitzen? 💨 | Nice to see you, %s! 🌈 Ready to zoom? 💨 | Schön, di zu sehn, %s! 🌈 Bereit zum Flitzen? 💨 | offen |
| A122 | Begrüßung abends | Guten Abend, %s! 🌇 Ich hab dich vermisst! %s💖 | Good evening, %s! 🌇 I missed you! %s💖 | Guatn Abend, %s! 🌇 I hab di vermisst! %s💖 | offen |
| A123 | Begrüßung abends | Guten Abend, %s! 🌇 Bereit zum Flitzen? 💨 | Good evening, %s! 🌇 Ready to zoom? 💨 | Guatn Abend, %s! 🌇 Bereit zum Flitzen? 💨 | offen |
| A124 | Begrüßung nachts | Noch wach, %s? 🌙 Ich hab dich vermisst! %s💖 | Still awake, %s? 🌙 I missed you! %s💖 | No wach, %s? 🌙 I hab di vermisst! %s💖 | offen |
| A125 | Begrüßung nachts | Noch wach, %s? 🌙 Bereit zum Flitzen? 💨 | Still awake, %s? 🌙 Ready to zoom? 💨 | No wach, %s? 🌙 Bereit zum Flitzen? 💨 | offen |
| A126 | Standardname | Wusel | Wusel | Wusel | offen |
| A127 | Sticker | Erster Fang 🎯 | First Catch 🎯 | Erster Fang 🎯 | offen |
| A128 | Sticker-Beschreibung | Fange zum ersten Mal jemanden. | Catch someone for the first time. | Fang zum ersten Mal jemanden. | offen |
| A129 | Sticker | Fang-Profi 🐾 | Catch Pro 🐾 | Fang-Profi 🐾 | offen |
| A130 | Sticker-Beschreibung | Sammle insgesamt 10 Fänge. | Catch 10 players in total. | Sammel insgesamt 10 Fänge. | offen |
| A131 | Sticker | Runden-Star 🏆 | Round Star 🏆 | Runden-Star 🏆 | offen |
| A132 | Sticker-Beschreibung | Gewinne eine Runde. | Win a round. | Gewinn a Rund. | offen |
| A133 | Sticker | Kronen-Klau 👑 | Crown Steal 👑 | Kronen-Klau 👑 | offen |
| A134 | Sticker-Beschreibung | Klaue die Krone in Kronenklau. | Steal the crown in Crown Steal. | Klau d'Kron in Kronenklau. | offen |
| A135 | Sticker | Kronen-Glanz ✨ | Crown Shine ✨ | Kronen-Glanz ✨ | offen |
| A136 | Sticker-Beschreibung | Trage die Krone 20 Sekunden in einer Runde. | Wear the crown for 20 seconds in one round. | Trog d'Kron 20 Sekundn in ana Rund. | offen |
| A137 | Sticker | Bomben-Weitergeber 💣 | Bomb Passer 💣 | Bomben-Weitergeber 💣 | offen |
| A138 | Sticker-Beschreibung | Gib die Bombe weiter. | Pass the bomb on. | Gib d'Bomb weida. | offen |
| A139 | Sticker | Cool geblieben 🛡️ | Stayed Cool 🛡️ | Cool geblieben 🛡️ | offen |
| A140 | Sticker-Beschreibung | Beende eine Bomben-Runde ohne Explosion bei dir. | Finish a bomb round without it exploding on you. | Beend a Bomben-Rund ohne Explosion bei dir. | offen |
| A141 | Sticker | Mutiger Retter 🦸 | Brave Rescuer 🦸 | Mutiger Retter 🦸 | offen |
| A142 | Sticker-Beschreibung | Befreie einen versteinerten Freund. | Free a friend who turned to stone. | Befrei an versteinerten Freund. | offen |
| A143 | Sticker | Ansteckend 🦠 | Contagious 🦠 | Ansteckend 🦠 | offen |
| A144 | Sticker-Beschreibung | Infiziere jemanden in Infektion. | Infect someone in Infection. | Infizier jemanden in Infektion. | offen |
| A145 | Sticker | Klassisch gespielt 🏃 | Played Classic 🏃 | Klassisch gespielt 🏃 | offen |
| A146 | Sticker-Beschreibung | Spiele eine Runde Klassisch. | Play a round of Classic. | Spiel a Rund Klassisch. | offen |
| A147 | Sticker | Infektion gespielt 🤧 | Played Infection 🤧 | Infektion gespielt 🤧 | offen |
| A148 | Sticker-Beschreibung | Spiele eine Runde Infektion. | Play a round of Infection. | Spiel a Rund Infektion. | offen |
| A149 | Sticker | Versteinern gespielt 🗿 | Played Freeze Tag 🗿 | Versteinern gespielt 🗿 | offen |
| A150 | Sticker-Beschreibung | Spiele eine Runde Versteinern. | Play a round of Freeze Tag. | Spiel a Rund Versteinern. | offen |
| A151 | Sticker | Kronenklau gespielt 👑 | Played Crown Steal 👑 | Kronenklau gespielt 👑 | offen |
| A152 | Sticker-Beschreibung | Spiele eine Runde Kronenklau. | Play a round of Crown Steal. | Spiel a Rund Kronenklau. | offen |
| A153 | Sticker | Bombenfangen gespielt 💥 | Played Bomb Tag 💥 | Bombenfangen gespielt 💥 | offen |
| A154 | Sticker-Beschreibung | Spiele eine Runde Bombenfangen. | Play a round of Bomb Tag. | Spiel a Rund Bombenfangen. | offen |
| A155 | Sticker-Beschreibung | Spiele eine Party-Mix-Runde. | Play a Party Mix round. | Spiel a Party-Mix-Rund. | offen |
| A156 | Sticker | Erste Aufgabe ⭐ | First Task ⭐ | Erste Aufgabe ⭐ | offen |
| A157 | Sticker-Beschreibung | Erledige eine Aufgabe (Eltern-Modus). | Finish a task (Parent Mode). | Erledige a Aufgabe (Eltern-Modus). | offen |
| A158 | Sticker | Aufgaben-Star 🌟 | Task Star 🌟 | Aufgaben-Star 🌟 | offen |
| A159 | Sticker-Beschreibung | Erledige insgesamt 5 Aufgaben. | Finish 5 tasks in total. | Erledige insgesamt 5 Aufgaben. | offen |
| A160 | Sticker | Freund ist da 👋 | A Friend Is Here 👋 | Freund is da 👋 | offen |
| A161 | Sticker-Beschreibung | Ein Mitspieler tritt per WLAN bei. | A player joins by Wi-Fi. | A Mitspieler tritt per WLAN bei. | offen |
| A162 | Sticker | Tagesüberraschung 🎁 | Daily Surprise 🎁 | Tagesüberraschung 🎁 | offen |
| A163 | Sticker-Beschreibung | Öffne deine Tagesüberraschung. | Open your daily surprise. | Öffne deine Tagesüberraschung. | offen |
| A164 | Sticker | Erste Leckerei 🍓 | First Treat 🍓 | Erste Leckerei 🍓 | offen |
| A165 | Sticker-Beschreibung | Nasche deine erste Leckerei (Extra Naschen). | Eat your first treat (Snacking extra). | Nasch deine erste Leckerei (Extra Naschen). | offen |
| A166 | Sticker | Nasch-Profi 🍪 | Snack Pro 🍪 | Nasch-Profi 🍪 | offen |
| A167 | Sticker-Beschreibung | Nasche insgesamt 50 Leckereien. | Eat 50 treats in total. | Nasch insgesamt 50 Leckereien. | offen |
| A168 | Sticker | Gold-Nascher ✨ | Gold Snacker ✨ | Gold-Nascher ✨ | offen |
| A169 | Sticker-Beschreibung | Sammle eine Goldbeere oder Torte ein. | Pick up a Gold Berry or a Cake. | Sammel a Goldbeere oder Torte ei. | offen |
| A170 | Sticker | Item-Klauer 🦝 | Item Snatcher 🦝 | Item-Klauer 🦝 | offen |
| A171 | Sticker-Beschreibung | Klau ein gefallenes besonderes Item. | Steal a dropped special item. | Klau a gfallenes besonderes Item. | offen |
| A172 | Sticker | 100 Punkte gesammelt 🪙 | Collected 100 Points 🪙 | 100 Punkte gsammelt 🪙 | offen |
| A173 | Sticker-Beschreibung | Sammle insgesamt 100 Lifetime-Punkte. | Collect 100 lifetime points in total. | Sammel insgesamt 100 Lifetime-Punkte. | offen |
| A174 | Sticker | 1.000 Punkte gesammelt 💎 | Collected 1,000 Points 💎 | 1.000 Punkte gsammelt 💎 | offen |
| A175 | Sticker-Beschreibung | Sammle insgesamt 1.000 Lifetime-Punkte. | Collect 1,000 lifetime points in total. | Sammel insgesamt 1.000 Lifetime-Punkte. | offen |
| A176 | Sticker | 10.000 Punkte gesammelt 👑 | Collected 10,000 Points 👑 | 10.000 Punkte gsammelt 👑 | offen |
| A177 | Sticker-Beschreibung | Sammle insgesamt 10.000 Lifetime-Punkte. | Collect 10,000 lifetime points in total. | Sammel insgesamt 10.000 Lifetime-Punkte. | offen |
| A178 | Sticker-Beschreibung | Finde ein Geheimnis bei deinem Wusel. | Find a secret with your Wusel. | Find a Geheimnis bei deim Wusel. | offen |
| A179 | Sticker | Konfetti-Regen 🎊 | Confetti Rain 🎊 | Konfetti-Regen 🎊 | offen |
| A180 | Sticker-Beschreibung | Finde ein Geheimnis auf der Startseite. | Find a secret on the home screen. | Find a Geheimnis auf der Startseite. | offen |
| A181 | Sticker | Mini-Wusel gefunden 🐭 | Found the Mini Wusel 🐭 | Mini-Wusel gfundn 🐭 | offen |
| A182 | Sticker-Beschreibung | Irgendwo huscht etwas Kleines … | Something small is scurrying around … | Irgendwo huscht was Kleines … | offen |
| A183 | Runden-Titel | 🏆 Runden-Star | 🏆 Round Star | 🏆 Runden-Star | offen |
| A184 | Runden-Titel | 🎯 Fang-Profi | 🎯 Catch Pro | 🎯 Fang-Profi | offen |
| A185 | Runden-Titel | 🦸 Mutigster Retter | 🦸 Bravest Rescuer | 🦸 Mutigster Retter | offen |
| A186 | Runden-Titel | 👑 Kronen-Star | 👑 Crown Star | 👑 Kronen-Star | offen |
| A187 | Runden-Titel | ✨ Kronen-Klauer | ✨ Crown Snatcher | ✨ Kronen-Klauer | offen |
| A188 | Runden-Titel | 💣 Bomben-Held | 💣 Bomb Hero | 💣 Bomben-Held | offen |
| A189 | Runden-Titel | 🛡️ Cool geblieben | 🛡️ Stayed Cool | 🛡️ Cool geblieben | offen |
| A190 | Runden-Titel | 🍓 Nasch-Profi | 🍓 Snack Pro | 🍓 Nasch-Profi | offen |
| A191 | Runden-Titel | ✨ Gold-Nascher | ✨ Gold Snacker | ✨ Gold-Nascher | offen |
| A192 | Runden-Titel | 💨 Schnellster Flitzer | 💨 Fastest Zoomer | 💨 Schnellster Flitzer | offen |
| A193 | Runden-Titel | ⭐ Punkte-Sammler | ⭐ Point Collector | ⭐ Punkte-Sammler | offen |
| A194 | Runden-Titel | 🌈 Gute-Laune-Wusel | 🌈 Happy Wusel | 🌈 Gute-Laune-Wusel | offen |
| A195 | Runden-Titel | 🐾 Pfoten-Profi | 🐾 Paw Pro | 🐾 Pfoten-Profi | offen |
| A196 | Runden-Titel | 💛 Herzens-Wusel | 💛 Wusel with Heart | 💛 Herzens-Wusel | offen |
| A197 | Runden-Titel | 🎈 Leichtfuß | 🎈 Light Feet | 🎈 Leichtfuß | offen |
| A198 | Runden-Titel | 🍀 Glücks-Wusel | 🍀 Lucky Wusel | 🍀 Glücks-Wusel | offen |
| A199 | Runden-Titel | 🌟 Sternen-Flitzer | 🌟 Star Zoomer | 🌟 Sternen-Flitzer | offen |
| A200 | Runden-Titel | 🧸 Kuschel-Champion | 🧸 Cuddle Champion | 🧸 Kuschel-Champion | offen |
| A201 | Runden-Titel | 🚀 Raketen-Wusel | 🚀 Rocket Wusel | 🚀 Raketen-Wusel | offen |
| A202 | Begrüßungsspruch | Hi %s! Bereit zum Flitzen? 💨 | Hi %s! Ready to zoom? 💨 | Hi %s! Bereit zum Flitzen? 💨 | offen |
| A203 | Begrüßungsspruch | Hallo %s! Heute wird gefangen! 🐾 | Hello %s! Today we catch! 🐾 | Hallo %s! Heit werd gfangt! 🐾 | offen |
| A204 | Begrüßungsspruch | Hi %s! Ich hab mich schon warmgehüpft! 🎈 | Hi %s! I already warmed up by hopping! 🎈 | Hi %s! I hab mi scho warmghüpft! 🎈 | offen |
| A205 | Begrüßungsspruch | Hallo %s! Wer fängt heute wen? 👀 | Hello %s! Who will catch whom today? 👀 | Hallo %s! Wer fangt heit wen? 👀 | offen |
| A206 | Wartespruch | Psst … ich kenne ein Versteck! 🌿 | Psst … I know a hiding place! 🌿 | Psst … i kenn a Versteck! 🌿 | offen |
| A207 | Wartespruch | Hüpfen macht gute Laune! 🎈 | Hopping makes me happy! 🎈 | Hüpfen macht gute Laune! 🎈 | offen |
| A208 | Wartespruch | Wer ist wohl heute der Fänger? 👀 | Who will be the chaser today? 👀 | Wer is wohl heit der Fänger? 👀 | offen |
| A209 | Wartespruch | Psst … tipp mich mal ganz oft an! 🤫 | Psst … tap me lots of times! 🤫 | Psst … tipp mi mal ganz oft o! 🤫 | offen |
| A210 | Wartespruch | Ich träume von Goldbeeren … ✨ | I dream of gold berries … ✨ | I träum von Goldbeeren … ✨ | offen |
| A211 | Antippspruch | Du bist mein Lieblingsmensch! 💛 | You are my favourite person! 💛 | Du bist mei Lieblingsmensch! 💛 | offen |
| A212 | Antippspruch | Wheee! 🌀 | Wheee! 🌀 | Wheee! 🌀 | offen |
| A213 | Antippspruch | Ich mag dich! 🥰 | I like you! 🥰 | I mag di! 🥰 | offen |
| A214 | Jubelspruch | Juhu, %s! Stark gemacht! 🎉 | Yay, %s! Well done! 🎉 | Juhu, %s! Stark gmacht! 🎉 | offen |
| A215 | Trostspruch | Fast geschafft – noch eine Aufgabe, dann geht's weiter! 💪 | Almost done – one more task, then you can go on! 💪 | Fast gschafft – no a Aufgabe, dann geht's weida! 💪 | offen |
| A216 | Hintergrund | Sonnenuntergang 🌅 | Sunset 🌅 | Sonnenuntergang 🌅 | offen |
| A217 | Hintergrund | Berge 🏔️ | Mountains 🏔️ | Berge 🏔️ | offen |
| A218 | Hintergrund | Wüste 🏜️ | Desert 🏜️ | Wüste 🏜️ | offen |
| A219 | Hintergrund | Wiese 🌿 | Meadow 🌿 | Wiese 🌿 | offen |
| A220 | Hintergrund | Räume 🏠 | Rooms 🏠 | Räume 🏠 | offen |
| A221 | Kamera | Totale 🗺️ | Full View 🗺️ | Totale 🗺️ | offen |
| A222 | Kamera | Nah dran 🔍 | Close Up 🔍 | Nah dran 🔍 | offen |
| A223 | Kamera | Schräg 📐 | Tilted 📐 | Schräg 📐 | offen |
| A224 | Kamera | 3D 🧊 | 3D 🧊 | 3D 🧊 | offen |
| A225 | Soundpaket | 🎈 Echte Kinderstimmen | 🎈 Real Kids' Voices | 🎈 Echte Kinderstimmen | offen |
| A226 | Soundpaket | 🗣️ Hui & Wow | 🗣️ Whee & Wow | 🗣️ Hui & Wow | offen |
| A227 | Soundpaket | 🔊 Klassisch | 🔊 Classic | 🔊 Klassisch | offen |
| A228 | Soundpaket | 🐾 Tierisch | 🐾 Animal Sounds | 🐾 Tierisch | offen |
| A229 | Sound-Name | Frei! (Stimme) | Free! (Voice) | Frei! (Stimme) | offen |
| A230 | Sound-Name | Krone! (Stimme) | Crown! (Voice) | Krone! (Stimme) | offen |
| A231 | Sound-Name | Da, nimm! (Stimme) | Here, take it! (Voice) | Da, nimm! (Stimme) | offen |
| A232 | Sound-Name | Bumm! (Stimme) | Boom! (Voice) | Bumm! (Stimme) | offen |
| A233 | Sound-Name | Tick (leise) | Tick (quiet) | Tick (leise) | offen |
| A234 | Sound-Name | Hui! (Flitz) | Whee! (Zoom) | Hui! (Flitz) | offen |
| A235 | Sound-Name | Bereit? (Stimme) | Ready? (Voice) | Bereit? (Stimme) | offen |
| A236 | Sound-Name | Los! (Stimme) | Go! (Voice) | Los! (Stimme) | offen |
| A237 | Sound-Name | Gewonnen! (Stimme) | You won! (Voice) | Gwonnen! (Stimme) | offen |
| A238 | Sound-Name | Gut gespielt! (Stimme) | Well played! (Voice) | Gut gspielt! (Stimme) | offen |
| A239 | Sound-Name | Tipp (Stimme) | Tap (Voice) | Tipp (Stimme) | offen |
| A240 | Sound-Name | Huiii! (Turbo) | Wheeee! (Turbo) | Huiii! (Turbo) | offen |
| A241 | Sound-Name | Wow (Schild) | Wow (Shield) | Wow (Schild) | offen |
| A242 | Sound-Name | Juhu (Doppelpunkte) | Yay (Double Points) | Juhu (Doppelpunkte) | offen |
| A243 | Sound-Name | Nö! (Stimme) | Nope! (Voice) | Nö! (Stimme) | offen |
| A244 | Sound-Name | Puh! (Freimal) | Phew! (Safe Island) | Puh! (Freimal) | offen |
| A245 | Sound-Name | Hopp! (Stimme) | Hop! (Voice) | Hopp! (Stimme) | offen |
| A246 | Sound-Name | Oh-oh (Stimme) | Uh-oh (Voice) | Oh-oh (Stimme) | offen |
| A247 | Sound-Name | Juhu! (Jubel) | Yay! (Cheer) | Juhu! (Jubel) | offen |
| A248 | Sound-Name | Hihihi! | Hee-hee-hee! | Hihihi! | offen |
| A249 | Sound-Name | Mjam! (Stimme) | Yum! (Voice) | Mjam! (Stimme) | offen |
| A250 | Sound-Name | Wow! (Goldbeere) | Wow! (Gold Berry) | Wow! (Goldbeere) | offen |
| A251 | Sound-Name | Oh nein (Stimme) | Oh no (Voice) | Oh nein (Stimme) | offen |
| A252 | Sound-Name | Auf die Plätze … Los! (Stimme) | Ready … Go! (Voice) | Auf die Plätze … Los! (Stimme) | offen |
| A253 | Fang-Sound-Name | Hab dich! ⭐ | Got you! ⭐ | Hab di! ⭐ | offen |
| A254 | Fang-Sound-Name | Juhu! 🎉 | Yay! 🎉 | Juhu! 🎉 | offen |
| A255 | Fang-Sound-Name | Hihihi 💖 | Hee-hee-hee 💖 | Hihihi 💖 | offen |
| A256 | Fang-Sound-Name | Blubb-Hui 🫧 | Blub-Whee 🫧 | Blubb-Hui 🫧 | offen |
| A257 | Fang-Sound-Name | Wow 🍀 | Wow 🍀 | Wow 🍀 | offen |
| A258 | Fang-Sound-Name | Wusch-Hui 🔥 | Whoosh-Whee 🔥 | Wusch-Hui 🔥 | offen |
| A259 | Fang-Sound-Name | Brrr-Hihi ❄️ | Brrr-Hee-hee ❄️ | Brrr-Hihi ❄️ | offen |
| A260 | Fang-Sound-Name | Huiii 🎈 | Wheeee 🎈 | Huiii 🎈 | offen |
| A261 | Fang-Sound-Name | Wow-Juhu 🌟 | Wow-Yay 🌟 | Wow-Juhu 🌟 | offen |
| A262 | Fang-Sound-Name | Bumm-Hab-dich 💥 | Boom-Got-You 💥 | Bumm-Hab-di 💥 | offen |
| A263 | Fang-Sound-Name | Hihihi-Herz 😍 | Hee-hee-Heart 😍 | Hihihi-Herz 😍 | offen |
| A264 | Fang-Sound-Name | Bumm! 💣 | Boom! 💣 | Bumm! 💣 | offen |
| A265 | Sound-Name Tiere | Miau frei | Meow free | Miau frei | offen |
| A266 | Sound-Name Tiere | Wuff-Wuff Krone | Woof-Woof Crown | Wuff-Wuff Krone | offen |
| A267 | Sound-Name Tiere | Quak weiter | Quack pass it on | Quak weida | offen |
| A268 | Sound-Name Tiere | Bumm (Tier) | Boom (Animal) | Bumm (Tier) | offen |
| A269 | Sound-Name Tiere | Piep (leise) | Peep (quiet) | Piep (leise) | offen |
| A270 | Sound-Name Tiere | Zwitscher-Flitz | Tweet-Zoom | Zwitscher-Flitz | offen |
| A271 | Sound-Name Tiere | Piep bereit | Peep ready | Piep bereit | offen |
| A272 | Sound-Name Tiere | Wuff los! | Woof go! | Wuff los! | offen |
| A273 | Sound-Name Tiere | Tier-Jubel | Animal Cheer | Tier-Jubel | offen |
| A274 | Sound-Name Tiere | Miau vorbei | Meow over | Miau vorbei | offen |
| A275 | Sound-Name Tiere | Piep-Tipp | Peep Tap | Piep-Tipp | offen |
| A276 | Sound-Name Tiere | Zwitscher-Turbo | Tweet Turbo | Zwitscher-Turbo | offen |
| A277 | Sound-Name Tiere | Miau-Schild | Meow Shield | Miau-Schild | offen |
| A278 | Sound-Name Tiere | Quak-Quak | Quack-Quack | Quak-Quak | offen |
| A279 | Sound-Name Tiere | Wuff abprallt | Woof bounces off | Wuff abprallt | offen |
| A280 | Sound-Name Tiere | Quak Freimal | Quack Safe Island | Quak Freimal | offen |
| A281 | Sound-Name Tiere | Miau hopp | Meow hop | Miau hopp | offen |
| A282 | Sound-Name Tiere | Uhu schrumpft | Owl shrinks | Uhu schrumpft | offen |
| A283 | Sound-Name Tiere | Tier-Juhu | Animal Yay | Tier-Juhu | offen |
| A284 | Sound-Name Tiere | Zwitscher-Kichern | Tweet Giggle | Zwitscher-Kichern | offen |
| A285 | Sound-Name Tiere | Mjam-Quak | Yum-Quack | Mjam-Quak | offen |
| A286 | Sound-Name Tiere | Miau-Gold | Meow Gold | Miau-Gold | offen |
| A287 | Sound-Name Tiere | Miau-oh | Meow-oh | Miau-oh | offen |
| A288 | Sound-Name Tiere | Wuff-Wuff-Los | Woof-Woof-Go | Wuff-Wuff-Los | offen |
| A289 | Fang-Sound Tiere | Miau ⭐ | Meow ⭐ | Miau ⭐ | offen |
| A290 | Fang-Sound Tiere | Wuff-Wuff 🎉 | Woof-Woof 🎉 | Wuff-Wuff 🎉 | offen |
| A291 | Fang-Sound Tiere | Zwitscher 💖 | Tweet 💖 | Zwitscher 💖 | offen |
| A292 | Fang-Sound Tiere | Quak 🫧 | Quack 🫧 | Quak 🫧 | offen |
| A293 | Fang-Sound Tiere | Miau 🍀 | Meow 🍀 | Miau 🍀 | offen |
| A294 | Fang-Sound Tiere | Wuff 🔥 | Woof 🔥 | Wuff 🔥 | offen |
| A295 | Fang-Sound Tiere | Piep-Piep ❄️ | Peep-Peep ❄️ | Piep-Piep ❄️ | offen |
| A296 | Fang-Sound Tiere | Zwitscher 🎈 | Tweet 🎈 | Zwitscher 🎈 | offen |
| A297 | Fang-Sound Tiere | Miau-Wuff 🌟 | Meow-Woof 🌟 | Miau-Wuff 🌟 | offen |
| A298 | Fang-Sound Tiere | Wuff-Bumm 💥 | Woof-Boom 💥 | Wuff-Bumm 💥 | offen |
| A299 | Fang-Sound Tiere | Miau-Herz 😍 | Meow Heart 😍 | Miau-Herz 😍 | offen |
| A300 | Fang-Sound Tiere | Bumm-Wuff 💣 | Boom-Woof 💣 | Bumm-Wuff 💣 | offen |
| A301 | Tab | 🏠 Home | 🏠 Home | 🏠 Home | offen |
| A302 | Tab | 🎨 Wusel | 🎨 Wusel | 🎨 Wusel | offen |
| A303 | Tab | 🏆 Album | 🏆 Album | 🏆 Album | offen |
| A304 | Tab | ⚙️ Einstellungen | ⚙️ Settings | ⚙️ Einstellungen | offen |
| A305 | Leckerei | Beere 🍓 | Berry 🍓 | Beere 🍓 | offen |
| A306 | Leckerei | Apfel 🍎 | Apple 🍎 | Apfel 🍎 | offen |
| A307 | Leckerei | Keks 🍪 | Cookie 🍪 | Keks 🍪 | offen |
| A308 | Leckerei | Goldbeere ✨ | Gold Berry ✨ | Goldbeere ✨ | offen |
| A309 | Leckerei | Torte 🎂 | Cake 🎂 | Torte 🎂 | offen |
| A310 | 3D-Steuerung | Ruhig 🧭 | Calm 🧭 | Ruhig 🧭 | offen |
| A311 | 3D-Beschreibung | Kamera folgt der Laufrichtung ganz sanft | The camera follows your running direction very gently | D'Kamera folgt der Laufrichtung ganz sanft | offen |
| A312 | 3D-Steuerung | Fest 🗺️ | Fixed 🗺️ | Fest 🗺️ | offen |
| A313 | 3D-Beschreibung | Kamera bleibt fest, wie die Totale in 3D | The camera stays fixed, like Full View in 3D | D'Kamera bleibt fest, wie d'Totale in 3D | offen |
| A314 | 3D-Steuerung | Frei 🎥 | Free 🎥 | Frei 🎥 | offen |
| A315 | 3D-Beschreibung | Mit Wisch auf der Arena Kamera drehen | Swipe on the arena to turn the camera | Mit Wischen auf der Arena d'Kamera drehn | offen |
| A316 | 3D-Steuerung | Zwei Daumen 🎮 | Two Thumbs 🎮 | Zwei Daumen 🎮 | offen |
| A317 | 3D-Beschreibung | Links laufen, rechts gucken – wie PUBG | Run on the left, look on the right – like PUBG | Links laffa, rechts schaun – wie PUBG | offen |
| A318 | Bot-Stärke | Gemütlich 🐢 | Cosy 🐢 | Gemütlich 🐢 | offen |
| A319 | Bot-Beschreibung | Für kleine Wusel: Bots trödeln ein bisschen. | For little Wusels: bots dawdle a bit. | Für kleine Wusel: Bots trödeln a bissl. | offen |
| A320 | Bot-Stärke | Flott 🐾 | Speedy 🐾 | Flott 🐾 | offen |
| A321 | Bot-Beschreibung | Genau richtig zum Üben und für die Gruppe. | Just right for practising and for the group. | Genau richtig zum Üben und für d'Gruppe. | offen |
| A322 | Bot-Stärke | Turbo 🚀 | Turbo 🚀 | Turbo 🚀 | offen |
| A323 | Bot-Beschreibung | Achtung, die sind richtig gut! | Watch out, they are really good! | Aufpassn, die san richtig gut! | offen |
| A324 | Bot-Name | Mimi | Mimi | Mimi | offen |
| A325 | Bot-Name | Poldi | Poldi | Poldi | offen |
| A326 | Bot-Name | Lotti | Lotti | Lotti | offen |
| A327 | Bot-Name | Fips | Fips | Fips | offen |
| A328 | Bot-Name | Nono | Nono | Nono | offen |
| A329 | Bot-Name | Kiki | Kiki | Kiki | offen |
| A330 | Bot-Name | Bodo | Bodo | Bodo | offen |
| A331 | Bot-Name | Tilda | Tilda | Tilda | offen |
| A332 | Fang-Effekt-Wort | POW! | POW! | POW! | offen |
| A333 | Fang-Effekt-Wort | ZACK! | ZAP! | ZACK! | offen |
| A334 | Fang-Effekt-Wort | BÄM! | BAM! | BÄM! | offen |

## B – Home, Lobby, Spiel, Wusel-Editor, Einstellungen

| ID | Kontext | Deutsch | Englisch | Bayerisch | Status |
|---|---|---|---|---|---|
| B001 | Lobby Feier-Banner | %s ist da! 🎉 | %s is here! 🎉 | %s is do! 🎉 | offen |
| B002 | Ergebnis Party | Nächste Party-Runde 🎉 | Next party round 🎉 | De nächste Party-Rund 🎉 | offen |
| B003 | Ergebnis Button | Nochmal! 🐾 | Again! 🐾 | No amoi! 🐾 | offen |
| B004 | Ergebnis Button | Zur Lobby | Back to the lobby | Zruck zur Lobby | offen |
| B005 | Ergebnis/Lobby | Lobby verlassen | Leave the lobby | Lobby verlassn | offen |
| B006 | Fehler Titel | Hoppla! 🙈 | Oops! 🙈 | Hoppla! 🙈 | offen |
| B007 | Fehlertext | Das Spiel konnte nicht erstellt werden. | The game could not be made. | Des Spiel konnt ned erstellt wern. | offen |
| B008 | Button | Zum Start | Back to start | Zruck zum Start | offen |
| B009 | Titel | Wuselfang 🐾 | Wuselfang 🐾 | Wuselfang 🐾 | offen |
| B010 | Warten | Einen Moment … | One moment … | A bisserl warten … | offen |
| B011 | Spielzeit leer | Spielzeit leer ⏰ – Aufgaben warten! ⭐ | Play time is up ⏰ – jobs are waiting! ⭐ | Spielzeit is leer ⏰ – Aufgaben warten scho! ⭐ | offen |
| B012 | Host-Start | Los geht's! (%d Teilnehmer) 🐾 | Let's go! (%d players) 🐾 | Auf geht's! (%d Spieler) 🐾 | offen |
| B013 | Host-Start | Warte auf Mitspieler … | Waiting for players … | Wart no auf Mitspieler … | offen |
| B014 | Host-Lobby Titel | Spiel erstellt! 🎉 | Game made! 🎉 | Spiel is erstellt! 🎉 | offen |
| B015 | Host-Lobby Untertitel | Alle im gleichen WLAN sehen dein Spiel automatisch unter „Spiel beitreten“. Falls nicht: Raumcode oder IP eintippen. | Everyone on the same Wi-Fi can see your game under "Join a game". If not, type in the room code or IP. | Alle im gleichen WLAN sehn dei Spiel automatisch unter „Spiel beitreten“. Falls ned: Raumcode oder IP eitimpen. | offen |
| B016 | Host-Lobby | Raumcode | Room code | Raumcode | offen |
| B017 | Host-Lobby | Deine IP: %s | Your IP: %s | Dei IP: %s | offen |
| B018 | IP-Ersatztext | unbekannt – WLAN an? | unknown – is Wi-Fi on? | unbekannt – WLAN o? | offen |
| B019 | Host-Lobby Tipp | Tipp: Ohne WLAN geht auch ein Handy-Hotspot – alle verbinden sich damit. | Tip: No Wi-Fi? A phone hotspot works too – everyone joins that. | Tipp: Ohne WLAN geht aa a Handy-Hotspot – alle verbinden si damit. | offen |
| B020 | Spielerliste | Wer ist dabei? (%d) | Who is in? (%d) | Wer is dabei? (%d) | offen |
| B021 | Bots | Bot-Wusel dazunehmen 🤖 | Add bot Wusels 🤖 | Bot-Wusel dazunehma 🤖 | offen |
| B022 | Bots allein | Du bist allein? Kein Problem: Mit %d Bots kannst du direkt unten losspielen! | Are you alone? No problem: With %d bots you can start right below! | Bist alloa? Koa Problem: Mit %d Bots kannst direkt unten losspielen! | offen |
| B023 | Bots | Bots füllen die Runde auf – auch allein gegen Bots geht's unten los. | Bots fill up the round – you can play alone against bots too, just start below. | Bots füllen de Rund auf – aa alloa gegen Bots geht's unten los. | offen |
| B024 | Bot-Anzahl Singular | Bot | Bot | Bot | offen |
| B025 | Bot-Anzahl Plural | Bots | Bots | Bots | offen |
| B026 | Bot-Stärke | Wie gut sind die Bots? 🤖 | How good are the bots? 🤖 | Wia guad san de Bots? 🤖 | offen |
| B027 | Einstellungen | Spiel-Einstellungen ⚙️ | Game settings ⚙️ | Spiel-Einstellungen ⚙️ | offen |
| B028 | Einstellungs-Zusammenfassung | %s · %s · %d Bots (%s) · %s | %s · %s · %d bots (%s) · %s | %s · %s · %d Bots (%s) · %s | offen |
| B029 | Modus-Auswahl | Spielmodus 🎮 | Game 🎮 | Spielmodus 🎮 | offen |
| B030 | Extras-Auswahl | Extras 🎁 | Extras 🎁 | Extras 🎁 | offen |
| B031 | Extras-Erklärung | Einzeln schaltbar, mit jedem Modus kombinierbar. Alle sehen deine Auswahl in ihrer Lobby. | You can turn each one on by itself. It works with every game. Everyone sees your picks in their lobby. | Einzeln schaltbar, mit jedem Modus kombinierbar. Alle sehn dei Auswahl in ihrer Lobby. | offen |
| B032 | Dauer | Rundendauer | Round time | Rundendauer | offen |
| B033 | Verbinden | Verbinde … 📡 | Connecting … 📡 | I verbind mi … 📡 | offen |
| B034 | Verbinden | Ich klopfe beim Host an. | I'm knocking on the host's door. | I klopf beim Host o. | offen |
| B035 | Abbrechen | Abbrechen | Cancel | Abbrecha | offen |
| B036 | Client-Hinweis | Host ändert Einstellungen … ⏳ | Host is changing the settings … ⏳ | Host ändert grad de Einstellungen … ⏳ | offen |
| B037 | Ergebnis Client | Warte, ob der Host nochmal startet … ⏳ | Wait and see if the host starts again … ⏳ | Wart, ob der Host no amoi startet … ⏳ | offen |
| B038 | Spielzeit leer Client | Spielzeit leer ⏰ – Aufgaben warten auf dich! ⭐ | Play time is up ⏰ – jobs are waiting for you! ⭐ | Spielzeit is leer ⏰ – Aufgaben warten auf di! ⭐ | offen |
| B039 | Verbindung weg Titel | Verbindung weg 🙈 | Connection lost 🙈 | Verbindung is weg 🙈 | offen |
| B040 | Verbindung weg Text | Die Verbindung ist abgebrochen. | The connection broke. | De Verbindung is abbrocha. | offen |
| B041 | Verbindung weg Button | Nochmal suchen | Search again | No amoi suacha | offen |
| B042 | Abschied | Bis bald! | See you soon! | Bis boid! | offen |
| B043 | Beitreten zurück | ‹ Zum Start | ‹ Back to start | ‹ Zruck zum Start | offen |
| B044 | Beitreten | Spiel beitreten 🐾 | Join a game 🐾 | Spiel beitreten 🐾 | offen |
| B045 | Suche Untertitel | Ich suche offene Spiele in deinem WLAN … 📡 | I'm looking for open games on your Wi-Fi … 📡 | I suach offene Spiele in deim WLAN … 📡 | offen |
| B046 | Suche Untertitel | Suche angehalten. | Search stopped. | Suche is oghalten. | offen |
| B047 | Kein Spiel gefunden | Noch kein Spiel gefunden. Hat jemand schon „Spiel erstellen“ gedrückt? Seid ihr im gleichen WLAN (oder Hotspot)? Gäste-WLANs trennen Geräte oft – dann hilft ein Hotspot. | No game found yet. Has someone tapped "Create a game" yet? Are you on the same Wi-Fi (or hotspot)? Guest Wi-Fi often keeps phones apart – then a hotspot helps. | No koa Spiel gfunden. Hod scho jemand „Spiel erstellen“ druckt? Seids ihr im gleichen WLAN (oder Hotspot)? Gäste-WLANs trennen Geräte oft – dann hilft a Hotspot. | offen |
| B048 | Gefundenes Spiel | Spiel von %s | %s's game | Spiel vo %s | offen |
| B049 | Gefundenes Spiel | Beitreten › | Join › | Mitmachen › | offen |
| B050 | Manuell beitreten | Oder Raumcode / IP eintippen | Or type a room code / IP | Oder Raumcode / IP eitimpen | offen |
| B051 | Eingabefeld Beispiel | z. B. 042 oder 192.168.1.42 | e.g. 042 or 192.168.1.42 | z. B. 042 oder 192.168.1.42 | offen |
| B052 | Eingabefehler | Das sieht nicht nach Raumcode oder IP aus. Raumcode = 3 Ziffern vom Host-Handy. | That doesn't look like a room code or IP. Room code = 3 numbers from the host phone. | Des schaugt ned nach Raumcode oder IP aus. Raumcode = 3 Ziffern vom Host-Handy. | offen |
| B053 | Manuell verbinden | Verbinden 📡 | Connect 📡 | Verbinden 📡 | offen |
| B054 | Client-Lobby Titel | Du bist drin! 🎉 | You're in! 🎉 | Du bist dabei! 🎉 | offen |
| B055 | Client-Lobby Untertitel | Raumcode %s · Runde %s · %d Bots 🤖 (%s) | Room code %s · Round %s · %d bots 🤖 (%s) | Raumcode %s · Rund %s · %d Bots 🤖 (%s) | offen |
| B056 | Client-Lobby Modus | Spielmodus: %s · Runde %d: %s | Game: %s · Round %d: %s | Spielmodus: %s · Rund %d: %s | offen |
| B057 | Client-Lobby Warten | Warte, bis der Host auf „Los geht's!“ drückt … ⏳ | Wait until the host taps "Let's go!" … ⏳ | Wart, bis der Host auf „Auf geht's!“ druckt … ⏳ | offen |
| B058 | Spielerliste Name/Marker | %s (du) 👑 🤖 %s | %s (you) 👑 🤖 %s | %s (du) 👑 🤖 %s | offen |
| B059 | Zurück | ‹ Zurück | ‹ Back | ‹ Zruck | offen |
| B061 | Netzspiel Hinweis | Du schaust zu 👀 | You're watching 👀 | Du schaugst zua 👀 | offen |
| B062 | Netzspiel verlassen | Verlassen | Leave | Verlassn | offen |
| B063 | Modus-Pille Party | 🎉 Runde %d · %s | 🎉 Round %d · %s | 🎉 Rund %d · %s | offen |
| B064 | Hinweis | Runde vorbei! | Round over! | Rund is vorbei! | offen |
| B065 | Hinweis Freimal | Freimal! 🏝️ Du bist kurz sicher – aber ohne Punkte! | Safe spot! 🏝️ You are safe for a bit – but no points! | Freimal! 🏝️ Du bist kurz sicher – aber koane Punkte! | offen |
| B066 | Hinweis versteinert | Du bist versteinert! 🗿 Jemand kann dich durch Berührung befreien! | You turned to stone! 🗿 Someone can free you by touching you! | Du bist verstoanert! 🗿 Jemand ko di durch Berühren befreien! | offen |
| B067 | Hinweis Infektion Fänger | Du bist infiziert! 🦠 Fang die anderen an! | You are infected! 🦠 Tag the others! | Du bist infiziert! 🦠 Fang de andern o! | offen |
| B068 | Hinweis Schutz | Du bist kurz geschützt ✨ | You are safe for a bit ✨ | Du bist kurz gschützt ✨ | offen |
| B069 | Hinweis Infektion | Lauf weg vor den Infizierten! 🦠 | Run away from the infected ones! 🦠 | Renn weg vor de Infizierten! 🦠 | offen |
| B070 | Hinweis Versteinern Fänger | Du bist der Fänger! Versteinere alle! 🗿 | You are the catcher! Turn everyone to stone! 🗿 | Du bist der Fanga! Mach olle zu Stoa! 🗿 | offen |
| B071 | Hinweis Versteinern | Lauf weg – und befreie Versteinerte durch Berührung! 🗿 | Run away – and free the stone ones by touching them! 🗿 | Renn weg – und befrei de Verstoanerten durch Berühren! 🗿 | offen |
| B072 | Hinweis Krone | Du hast die Krone! 👑 Lauf weg und sammle Punkte! | You have the crown! 👑 Run away and get points! | Du host de Krone! 👑 Renn weg und sammel Punkte! | offen |
| B073 | Hinweis Klauschutz | Klauschutz! ✨ Die Krone ist kurz sicher. | Steal shield! ✨ The crown is safe for a bit. | Klauschutz! ✨ De Krone is kurz sicher. | offen |
| B074 | Hinweis Kronenklau | Klau die Krone durch Berührung! 👑 | Steal the crown by touching! 👑 | Klau de Krone durch Berühren! 👑 | offen |
| B075 | Hinweis Bombe | Du hast die Bombe! 💣 Gib sie schnell weiter! | You have the bomb! 💣 Pass it on fast! | Du host de Bombe! 💣 Gib sie schnell weiter! | offen |
| B076 | Hinweis Bombe fliehen | Lauf weg von der Bombe! 💣 | Run away from the bomb! 💣 | Renn weg vo der Bombe! 💣 | offen |
| B077 | Hinweis Klassisch Fänger | Du bist der Fänger! Fang die anderen! 🏃 | You are the catcher! Catch the others! 🏃 | Du bist der Fanga! Fang de andern! 🏃 | offen |
| B078 | Hinweis Klassisch | Lauf weg vom roten Schal! | Run away from the red scarf! | Renn weg vom roten Schal! | offen |
| B079 | Insel-Beschriftung | Freimal 🏝️ | Safe spot 🏝️ | Freimal 🏝️ | offen |
| B080 | Podium Platz 1 | Du hast gewonnen! 🎉 | You won! 🎉 | Du host gwonnen! 🎉 | offen |
| B081 | Podium Platz 2 | Knapp daneben – Platz 2! 🌟 | So close – 2nd place! 🌟 | Fast gschafft – Platz 2! 🌟 | offen |
| B082 | Podium Platz 3 | Platz 3, stark! 🌼 | 3rd place, great! 🌼 | Platz 3, guad gmacht! 🌼 | offen |
| B083 | Podium sonst | Runde vorbei! 🐾 | Round over! 🐾 | Rund is vorbei! 🐾 | offen |
| B084 | Podium Untertitel Party | Party-Mix 🎉 Runde %d · %s · %s | Party Mix 🎉 Round %d · %s · %s | Party-Mix 🎉 Rund %d · %s · %s | offen |
| B085 | Podium Sieger | %s gewinnt mit %d Punkten! 🏆 | %s wins with %d points! 🏆 | %s gwinnt mit %d Punkten! 🏆 | offen |
| B086 | Podium Sticker | 🎉 Neuer Sticker für dein Album: %s | 🎉 New sticker for your album: %s | 🎉 Neuer Sticker für dei Album: %s | offen |
| B087 | Podium Party | Rundenpunkte | Points this round | Punkte in der Rund | offen |
| B088 | Podium Party | Gesamtrangliste 🎉 | Total scores 🎉 | Alle Punkte zamm 🎉 | offen |
| B089 | Podium nächste Runde | Nächste Runde: %s | Next round: %s | Nächste Rund: %s | offen |
| B090 | Rangliste eigener Name | %s (du) | %s (you) | %s (du) | offen |
| B091 | Kronen-Detail | 👑 %d s Krone · %d× geklaut | 👑 crown for %d s · stolen %d times | 👑 %d s Krone · %d× klaut | offen |
| B092 | Naschen-Detail | 🍓 %d genascht (+%d) · ✨ %d× Item (%d geklaut 🦝) | 🍓 ate %d (+%d) · ✨ %d items (%d stolen 🦝) | 🍓 %d gnascht (+%d) · ✨ %d× Item (%d klaut 🦝) | offen |
| B093 | Punkte-Konto | 🪙 Dein Punkte-Konto | 🪙 Your points bank | 🪙 Dei Punkte-Konto | offen |
| B094 | Punkte-Konto Zuwachs | +%d Punkte aus dieser Runde 🎉 | +%d points from this round 🎉 | +%d Punkte aus der Rund 🎉 | offen |
| B095 | Punkte-Konto ohne Zuwachs | Jede Runde zählt aufs Konto 🐾 | Every round adds to your bank 🐾 | Jede Rund zählt aufs Konto 🐾 | offen |
| B096 | Sitzungs-Karte Singular | 👨‍👩‍👧‍👦 Sitzung: %d Min · %d Runde | 👨‍👩‍👧‍👦 Play time together: %d min · %d round | 👨‍👩‍👧‍👦 Sitzung: %d Min · %d Rund | offen |
| B097 | Sitzungs-Karte Plural | 👨‍👩‍👧‍👦 Sitzung: %d Min · %d Runden | 👨‍👩‍👧‍👦 Play time together: %d min · %d rounds | 👨‍👩‍👧‍👦 Sitzung: %d Min · %d Runden | offen |
| B098 | Sitzungs-Rangliste | %d. %s · %d Punkte · 🏆 %d · 🎯 %d · 🍓 %d | %d. %s · %d points · 🏆 %d · 🎯 %d · 🍓 %d | %d. %s · %d Punkte · 🏆 %d · 🎯 %d · 🍓 %d | offen |
| B099 | Mini-Wusel Spruch | Hihi, Mini-Wusel! 🐭💖 | Hee hee, mini Wusel! 🐭💖 | Hihi, Mini-Wusel! 🐭💖 | offen |
| B100 | Home Aufgaben | Meine Aufgaben ⭐ | My jobs ⭐ | Mei Aufgaben ⭐ | offen |
| B101 | Home Kind | Kind wechseln | Switch child | Kind wechseln | offen |
| B102 | Home erstellen | Spiel erstellen 🎉 | Create a game 🎉 | Spiel erstellen 🎉 | offen |
| B103 | Editor Zufall Kind | 🎲 Zufallsfigur | 🎲 Random Wusel | 🎲 Zufällige Figur | offen |
| B104 | Editor Zufall | 🎲 Zufall – neuer Name & neuer Wusel | 🎲 Random – new name and new Wusel | 🎲 Zufall – neuer Name und neuer Wusel | offen |
| B105 | Editor Name | Dein Name | Your name | Dei Name | offen |
| B106 | Editor Persönlichkeit | Persönlichkeit | Personality | Persönlichkeit | offen |
| B107 | Persönlichkeit Erklärung, %s Trickname | Die Persönlichkeit ändert nur Sprüche, Lieblingstrick und Verhalten – dein Aussehen unten bleibt genau so, wie du es gestaltet hast. Lieblingstrick: %s – lange streicheln oder hier antippen. Drehen geht mit dem Finger auf der Vorschau. | Personality only changes sayings, favourite trick and how your Wusel acts – how it looks below stays just as you made it. Favourite trick: %s – stroke for a long time or tap here. Turn it with your finger on the picture. | De Persönlichkeit ändert nur Sprüche, Lieblingstrick und Verhalten – dei Aussehen unten bleibt genau so, wia du es gmacht host. Lieblingstrick: %s – lang streicheln oder hier otippen. Drehen geht mit dem Finger auf der Vorschau. | offen |
| B108 | Editor Aussehen | Aussehen | Looks | Aussehen | offen |
| B109 | Editor Farbe | Körperfarbe | Body colour | Körperfarbe | offen |
| B110 | Editor Form | Körperform | Body shape | Körperform | offen |
| B111 | Editor Ohren | Ohren & Co. | Ears and more | Ohren & Co. | offen |
| B112 | Editor Augen | Augen | Eyes | Augen | offen |
| B113 | Editor Mund | Mund | Mouth | Mund | offen |
| B114 | Editor Fang-Effekt | Mein Fang-Effekt | My catch effect | Mei Fang-Effekt | offen |
| B115 | Fang-Effekt Untertitel | Antippen spielt Animation + Sound sofort ab | Tap to play the animation and sound right away | Otippen spielt Animation und Sound glei ab | offen |
| B116 | Fertig-Button | Fertig ✓ | Done ✓ | Fertig ✓ | offen |
| B117 | Editor Titel | Dein Wusel 🎨 | Your Wusel 🎨 | Dei Wusel 🎨 | offen |
| B118 | Spiel-Einstellungen Erklärung | Startwert für deine Lobby. Bots nimmst du dort dazu – auch allein gegen Bots kannst du losspielen. | Starting pick for your lobby. Add bots there – you can play alone against bots too. | Startwert für dei Lobby. Bots nimmst du dort dazu – aa alloa gegen Bots kannst losspielen. | offen |
| B119 | Spiel-Einstellungen Modus | Spielmodus | Game | Spielmodus | offen |
| B120 | Spiel-Einstellungen Extras | Extras | Extras | Extras | offen |
| B121 | Extras Untertitel | Keine aktiv – antippen zum Einschalten | None on – tap to turn one on | Koane aktiv – otippen zum Einschalten | offen |
| B122 | Runde und Bots Gruppe | Runde & Bots | Round and bots | Rund & Bots | offen |
| B123 | Runde und Bots Untertitel | %s · %d Bots (%s) | %s · %d bots (%s) | %s · %d Bots (%s) | offen |
| B124 | Bot-Anzahl | Wie viele Bots? 🤖 | How many bots? 🤖 | Wia vui Bots? 🤖 | offen |
| B125 | Spiel-Einstellungen Erklärung Freunde | Mit Freunden: Einer erstellt das Spiel, alle anderen treten im gleichen WLAN bei (oder per Handy-Hotspot). Allein? Spiel erstellen, Bot-Wusel wie Mimi, Poldi und Lotti dazunehmen und losspielen. | With friends: One person makes the game, everyone else joins on the same Wi-Fi (or a phone hotspot). Alone? Create a game, add bot Wusels like Mimi, Poldi and Lotti, and start playing. | Mit Freunde: Einer erstellt des Spiel, alle andern machen im gleichen WLAN mit (oder per Handy-Hotspot). Alloa? Spiel erstellen, Bot-Wusel wia Mimi, Poldi und Lotti dazunehma und losspielen. | offen |
| B126 | Einstellungen Titel | Einstellungen | Settings | Einstellungen | offen |
| B127 | Steuerung Gruppe | Steuerung | Controls | Steuerung | offen |
| B128 | Steuerung Untertitel frei | Joystick folgt dem Daumen · Wisch = Flitz 💨 | Joystick follows your thumb · swipe = zoom 💨 | Joystick folgt dem Daumen · Wisch = Flitz 💨 | offen |
| B129 | Steuerung Untertitel fest rechts | Fester Joystick rechts, Flitz!-Knopf links | Fixed joystick on the right, zoom button on the left | Fester Joystick rechts, Flitz!-Knopf links | offen |
| B130 | Steuerung Untertitel fest links | Fester Joystick links, Flitz!-Knopf rechts | Fixed joystick on the left, zoom button on the right | Fester Joystick links, Flitz!-Knopf rechts | offen |
| B131 | Steuerung Auswahl frei | Folgt dem Daumen | Follows your thumb | Folgt dem Daumen | offen |
| B132 | Steuerung Auswahl fest | Fester Joystick | Fixed joystick | Fester Joystick | offen |
| B133 | Steuerung Regler | Empfindlichkeit | Joystick speed | Wia schnell er reagiert | offen |
| B134 | Joystick-Seite | Links | Left | Links | offen |
| B135 | Joystick-Seite | Rechts (Standard) | Right (normal) | Rechts (Standard) | offen |
| B136 | Kamera Gruppe | Kamera | Camera | Kamera | offen |
| B137 | Kamera Untertitel nah | Nah dran 🔍 – Kamera fährt mit deinem Wusel mit | Close up 🔍 – camera moves with your Wusel | Nah dran 🔍 – Kamera fährt mit deim Wusel mit | offen |
| B138 | Kamera Untertitel schräg | Schräg 📐 – Arena gekippt wie eine Wiese | Tilted 📐 – arena tipped like a meadow | Schräg 📐 – Arena gekippt wia a Wiese | offen |
| B139 | Kamera Untertitel 3D | 3D 🧊 – Kamera hinter deinem Wusel | 3D 🧊 – camera behind your Wusel | 3D 🧊 – Kamera hinter deim Wusel | offen |
| B140 | Kamera Untertitel Totale | Totale 🗺️ – ganze Arena sichtbar | Whole arena 🗺️ – see everything | Totale 🗺️ – ganze Arena sichtbar | offen |
| B141 | Kamera Auswahl | 🗺️ Totale | 🗺️ Whole arena | 🗺️ Totale | offen |
| B142 | Kamera Auswahl | 🔍 Nah dran | 🔍 Close up | 🔍 Nah dran | offen |
| B143 | Kamera Auswahl | 📐 Schräg | 📐 Tilted | 📐 Schräg | offen |
| B144 | Kamera Auswahl | 🧊 3D | 🧊 3D | 🧊 3D | offen |
| B145 | 3D-Steuerung | 3D-Steuerung 🧊 | 3D controls 🧊 | 3D-Steuerung 🧊 | offen |
| B146 | 3D-Erklärung, %s Beschreibung | %s – im Spiel über den Knopf oben neben der Kamera wechselbar. | %s – in the game, change it with the button at the top next to the camera. | %s – im Spiel über den Knopf oben neben der Kamera zum Wechseln. | offen |
| B147 | Kamera Erklärung | Nah dran zoomt auf deinen Wusel wie bei slither.io – mit Minimap und Rand-Pfeilen. Schräg kippt die Arena wie eine Wiese: hinten kleiner, vorne größer. Jeder Spieler stellt es für sich ein, auch mitten im Spiel über den Kamera-Knopf unten. | Close up zooms in on your Wusel like slither.io – with a mini map and edge arrows. Tilted tips the arena like a meadow: smaller at the back, bigger at the front. Everyone picks for themselves, even in the game with the camera button below. | Nah dran zoomt auf dei Wusel wia bei slither.io – mit Minimap und Rand-Pfeilen. Schräg kippt de Arena wia a Wiese: hinten kleiner, vorne größer. Jeder Spieler stellt es für sich ein, aa mitten im Spiel über den Kamera-Knopf unten. | offen |
| B148 | Ton Gruppe | Ton & Vibration | Sound and buzzing | Ton & Vibration | offen |
| B149 | Ton Untertitel | Soundpaket: %s | Sound pack: %s | Soundpaket: %s | offen |
| B150 | Soundpaket Auswahl | Soundpaket | Sound pack | Soundpaket | offen |
| B151 | Soundpaket Erklärung | Echte Kinderstimmen: kurze echte Aufnahmen (hui, wow, hihihi) wie beim echten Fangen im Raum. Hui & Wow: synthetisierte Kinderstimmen. Klassisch: die alten Sounds. Tierisch: Miau, Wuff und Zwitschern. | Real kids' voices: short real sounds (whee, wow, hee hee) like real tag in a room. Whee and Wow: made-up kids' voices. Classic: the old sounds. Animal: meow, woof and tweet. | Echte Kinderstimmen: kurze echte Aufnahmen (hui, wow, hihihi) wia beim echten Fangen im Raum. Hui & Wow: künstliche Kinderstimmen. Klassisch: de alten Sounds. Tierisch: Miau, Wuff und Zwitschern. | offen |
| B152 | Sounds Schalter | Sounds | Sounds | Sounds | offen |
| B153 | Schalter an | An | On | An | offen |
| B154 | Schalter aus | Aus | Off | Aus | offen |
| B155 | Vibration Schalter | Vibration | Buzzing | Vibration | offen |
| B156 | Musik Gruppe | Musik | Music | Musik | offen |
| B157 | Musik Untertitel an | Leise Menü-Musik an | Quiet menu music on | Leise Menü-Musik is o | offen |
| B158 | Musik Schalter | Menü-Musik | Menu music | Menü-Musik | offen |
| B159 | Musik Untertitel | Fröhlich und leise, im Spiel aus | Happy and quiet, off in the game | Fröhlich und leise, im Spiel aus | offen |
| B160 | Hintergrund Gruppe | Hintergrund | Background | Hintergrund | offen |
| B161 | Hintergrund Untertitel animiert | %s · leicht animiert | %s · moves a little | %s · leicht animiert | offen |
| B162 | Hintergrund Untertitel still | %s · still | %s · still | %s · still | offen |
| B163 | Hintergrund Schalter | Hintergrund-Animation | Background moving | Hintergrund-Animation | offen |
| B164 | Hintergrund Untertitel an | Wolken & Vögel bewegen sich langsam | Clouds and birds move slowly | Wolken & Vögel bewegen si langsam | offen |
| B165 | Hintergrund Untertitel aus | Still – spart Akku | Still – saves battery | Still – spart Akku | offen |
| B166 | Online-Wusel Gruppe | Online-Wusel | Online Wusels | Online-Wusel | offen |
| B167 | Online-Wusel Untertitel an | Andere Wusel im WLAN auf Home sehen | See other Wusels on Wi-Fi at Home | Andere Wusel im WLAN auf Home sehn | offen |
| B168 | Online-Wusel Untertitel aus | Aus – niemand sieht deinen Wusel | Off – nobody sees your Wusel | Aus – niemand sieht dei Wusel | offen |
| B169 | Online-Wusel Schalter | Wusel im WLAN zeigen | Show Wusel on Wi-Fi | Wusel im WLAN zeigen | offen |
| B170 | Online-Wusel Erklärung | „Online“ heißt hier nur: App geöffnet im gleichen WLAN. Andere Wusel laufen dann klein auf deiner Home-Bühne herum – und deiner bei ihnen. Gesendet werden nur Name, Aussehen und ob du gerade in einer Lobby wartest oder spielst, und nur solange die App offen ist. Kein Server, kein Konto, keine Daten nach außen – nur dein WLAN. In Gäste-WLANs kann das blockiert sein, dann bleibt die Bühne leer. | "Online" here only means: app open on the same Wi-Fi. Other Wusels then run around small on your Home stage – and yours on theirs. Only name, looks and whether you are waiting in a lobby or playing are sent, and only while the app is open. No server, no account, no data going out – only your Wi-Fi. Guest Wi-Fi can block this, then the stage stays empty. | „Online“ hoaßt hier nur: App geöffnet im gleichen WLAN. Andere Wusel laufen dann klein auf deiner Home-Bühne herum – und deiner bei ihnen. Gschickt werden nur Name, Aussehen und ob du grad in einer Lobby wartest oder spielst, und nur solang de App offen is. Koa Server, koa Konto, koane Daten nach außen – nur dei WLAN. In Gäste-WLANs ko des blockiert sein, dann bleibt de Bühne leer. | offen |
| B171 | Eltern-Modus Zeile | Eltern-Modus | Grown-ups mode | Eltern-Modus | offen |
| B172 | Eltern-Modus Wert | Kinderprofile, Aufgaben, Spielzeit-Minuten | Child profiles, jobs, play-time minutes | Kinderprofile, Aufgaben, Spielzeit-Minuten | offen |
| B173 | Update Gruppe | Update | Update | Update | offen |
| B174 | Update Untertitel | Installiert: v%s | Installed: v%s | Installiert: v%s | offen |
| B175 | Update Button | Neue Version v%s – jetzt installieren ⬇️ | New version v%s – install now ⬇️ | Neue Version v%s – jetzt installieren ⬇️ | offen |
| B176 | Update Prüfung läuft | Ich schaue kurz nach … 🔍 | Let me check … 🔍 | I schaug kurz nach … 🔍 | offen |
| B177 | Update Prüfung Button | Auf neueste Version prüfen 🔄 | Check for the newest version 🔄 | Auf de neueste Version prüfen 🔄 | offen |
| B178 | Fußzeile Version | Wuselfang v%s 🐾 | Wuselfang v%s 🐾 | Wuselfang v%s 🐾 | offen |
| B179 | Bot-Anzahl Duell | Duell – nur du und ein Bot! | Duel – just you and one bot! | Duell – nur du und a Bot! | offen |
| B180 | Bot-Anzahl Maximum | Ganz schön wuselig! | Wow, so busy! | Ganz schee wuselig! | offen |
| B181 | Bot-Anzahl sonst | im Bot-Training | in bot practice | im Bot-Training | offen |
| B182 | Accessoires Auswahl | Accessoires (mehrere möglich) 🎀 | Dress-up bits (pick as many as you like) 🎀 | Sachen zum Oziehn (mehrere möglich) 🎀 | offen |
| B183 | Verlassen-Icon | Raus | Out | Raus | offen |
| B184 | Update-Karte | 🎉 Neue Version v%s ist da! | 🎉 New version v%s is here! | 🎉 Neue Version v%s is do! | offen |
| B185 | Update-Karte Hinweis | Tippen zum Herunterladen 🐾 | Tap to download 🐾 | Otippen zum Runterladen 🐾 | offen |
| B186 | Sitzungs-Karte Sieger | 👑 %s gewinnt die Sitzung! | 👑 %s wins the play time together! | 👑 %s gwinnt de Sitzung! | offen |
| B187 | Sitzungs-Karte Werte | ⏰ %d Min. · 🎮 %d Runden · 🪙 %d Punkte | ⏰ %d min · 🎮 %d rounds · 🪙 %d points | ⏰ %d Min. · 🎮 %d Runden · 🪙 %d Punkte | offen |
| B188 | Extras Zusammenfassung leer | Keine Extras | No extras | Koane Extras | offen |
| B189 | Extras Anzeige leer | Extras: keine | Extras: none | Extras: koane | offen |
| B190 | Extras Anzeige, %s Emoji-Liste | Extras: %s | Extras: %s | Extras: %s | offen |
| B191 | Platz-Pille | %s Platz %d/%d · ⭐ %d · Gesamt: %d. | %s place %d/%d · ⭐ %d · total: %d. | %s Platz %d/%d · ⭐ %d · Gesamt: %d. | offen |
| B192 | Joystick-Hinweis kompakt | 👍 Ziehen | 👍 Drag | 👍 Ziagn | offen |
| B193 | Joystick-Hinweis | 👍 Daumen hierher & ziehen | 👍 Put your thumb here and drag | 👍 Daumen hierher & ziagn | offen |
| B194 | 3D-Hinweis kompakt | 👍 links laufen · rechts gucken 👀 | 👍 left to run · right to look 👀 | 👍 links laufen · rechts schaun 👀 | offen |
| B195 | 3D-Hinweis | 👍 Links laufen · rechts wischen = gucken 👀 | 👍 Run on the left · swipe on the right to look 👀 | 👍 Links laufen · rechts wischen = schaun 👀 | offen |
| B196 | Einstellungen-Tab Kurzform | Optionen | Options | Optionen | offen |
| B197 | Barrierefreiheit Online-Wusel | %s ist im WLAN | %s is on Wi-Fi | %s is im WLAN | offen |
| B198 | Status-Pille leer | 🌿 Noch niemand sonst im WLAN | 🌿 Nobody else on Wi-Fi yet | 🌿 No niemand sonst im WLAN | offen |
| B199 | Status-Pille einer | 🐾 1 Wusel im WLAN | 🐾 1 Wusel on Wi-Fi | 🐾 1 Wusel im WLAN | offen |
| B200 | Status-Pille mehrere | 🐾 %d Wusel im WLAN | 🐾 %d Wusels on Wi-Fi | 🐾 %d Wusel im WLAN | offen |
| B201 | Dauer unter einer Minute | %d s | %d s | %d s | offen |
| B202 | Dauer ab einer Minute, %s m:ss | %s min | %s min | %s min | offen |
| B203 | Freie Rundendauer | oder frei: | or pick your own: | oder frei: | offen |

## C – Eltern-Modus (V2-Core plus noch alte V1-UI, siehe Unsicherheiten)

| ID | Kontext | Deutsch | Englisch | Bayerisch | Status |
|---|---|---|---|---|---|
| C001 | Wiederholung | Einmalig | One time | Oamoi | offen |
| C002 | Wiederholung | Täglich | Every day | Jeden Dog | offen |
| C003 | Wiederholung | Wöchentlich | Every week | Jede Woch | offen |
| C004 | Beitrags-Kategorie | Für mich 🙋 | For me 🙋 | Für mi 🙋 | offen |
| C005 | Beitrags-Kategorie | Für uns zuhause 🏠 | For us at home 🏠 | Für uns dahoam 🏠 | offen |
| C006 | Beitrags-Kategorie | Für andere 💛 | For others 💛 | Für andere 💛 | offen |
| C007 | Beitrags-Vorlage | Zimmer aufräumen 🧸 | Tidy the room 🧸 | Zimmer zammräumen 🧸 | offen |
| C008 | Beitrags-Vorlage | Zähne putzen 🪥 | Brush teeth 🪥 | Zähne putzen 🪥 | offen |
| C009 | Beitrags-Vorlage | Hausaufgaben 📚 | Homework 📚 | Hausaufgaben 📚 | offen |
| C010 | Beitrags-Vorlage | Tisch decken 🍽️ | Set the table 🍽️ | Tisch decken 🍽️ | offen |
| C011 | Beitrags-Vorlage | Müll rausbringen 🗑️ | Take out the rubbish 🗑️ | Müll rausbringen 🗑️ | offen |
| C012 | Beitrags-Vorlage | Spülmaschine ausräumen 🍶 | Empty the dishwasher 🍶 | Spülmaschine ausräumen 🍶 | offen |
| C013 | Beitrags-Vorlage | Wäsche in den Korb 🧺 | Put laundry in the basket 🧺 | Wäsche in'n Korb 🧺 | offen |
| C014 | Beitrags-Vorlage | Pflanzen gießen 🌱 | Water the plants 🌱 | Pflanzen gießen 🌱 | offen |
| C015 | Beitrags-Vorlage | Schuhe putzen 👟 | Clean shoes 👟 | Schuhe putzen 👟 | offen |
| C016 | Beitrags-Vorlage | Etwas Nettes für andere 💛 | Something kind for others 💛 | Wos Netts für andere 💛 | offen |
| C017 | Zeit zählt | Nur beim Spielen 🎮 | Only while playing 🎮 | Nur beim Spuin 🎮 | offen |
| C018 | Zeit zählt, abgeschafft | Solange die App offen ist 📱 | While the app is open 📱 | Solang d' App offen is 📱 | offen |
| C020 | Verlauf Basiszeit | 🌅 Basiszeit für heute: %d Minuten | 🌅 Base play time for today: %d minutes | 🌅 Basiszeit für heit: %d Minuten | offen |
| C021 | Ersatztitel Beitrag | Beitrag | Helping job | Beitrag | offen |
| C022 | Verlauf Danke mit Zusatzzeit | +%d Min. Zusatzzeit – danke für „%s“ ⭐ | +%d min extra time – thank you for “%s” ⭐ | +%d Min. Zusatzzeit – danke für „%s“ ⭐ | offen |
| C023 | Verlauf Danke | 💛 Danke für „%s“ | 💛 Thank you for “%s” | 💛 Danke für „%s“ | offen |
| C024 | Verlauf Schenken | 🎁 +%d Min. Zusatzzeit geschenkt | 🎁 +%d min extra time as a gift | 🎁 +%d Min. Zusatzzeit gschenkt | offen |
| C025 | Verlauf Korrektur positiv | +%d Min. Zusatzzeit-Korrektur ✏️ | +%d min extra-time correction ✏️ | +%d Min. Zusatzzeit-Korrektur ✏️ | offen |
| C026 | Verlauf Korrektur negativ | %d Min. Zusatzzeit-Korrektur ✏️ | %d min extra-time correction ✏️ | %d Min. Zusatzzeit-Korrektur ✏️ | offen |
| C027 | Absprache-Karte | %s spielt jeden Tag %d Minuten Wuselfang. Diese Zeit gehört %s und wird nie weggenommen. | %s plays Wuselfang for %d minutes every day. This time belongs to %s and is never taken away. | %s spuit jeden Dog %d Minuten Wuselfang. De Zeit gehört %s und wird nie weggenommen. | offen |
| C028 | Absprache-Karte Änderung | Ab morgen: %d Minuten Basiszeit. Heute bleibt es bei %d. | From tomorrow: %d minutes of base play time. Today it stays at %d. | Ab morgn: %d Minuten Basiszeit. Heit bleibt's bei %d. | offen |
| C029 | Absprache-Karte keine Beiträge | Welche Beiträge %s übernimmt, sprechen wir noch zusammen ab. | We still need to agree together which helping jobs %s will do. | Welche Beiträge %s übernimmt, mach ma no zamm aus. | offen |
| C030 | Absprache-Karte Beiträge | %s hilft bei: %s. | %s helps with: %s. | %s hoift bei: %s. | offen |
| C031 | Absprache-Karte Zusatzzeit | Für manche Beiträge gibt es Zusatzzeit ⭐. | Some helping jobs give extra time ⭐. | Für manche Beiträge gibt's Zusatzzeit ⭐. | offen |
| C032 | Absprache-Karte Schluss | Wenn die Zeit um ist, spielen wir die Runde zu Ende und machen morgen weiter. Abgemacht 🤝 | When the time is up, we finish the round and play again tomorrow. Deal 🤝 | Wenn d' Zeit um is, spuin ma d' Runde zu Ende und mach ma morgn weiter. Abgmacht 🤝 | offen |
| C033 | V1 Banner keine Zeit | 💪 Fast geschafft – noch eine Aufgabe, dann geht's weiter! ⭐ | 💪 Nearly there – one more task, then you can play again! ⭐ | 💪 Fast gschafft – no a Aufgabe, dann geht's weiter! ⭐ | offen |
| C034 | Banner 1 Minute | ⏰ Noch 1 Minute Spielzeit | ⏰ 1 minute of play time left | ⏰ No 1 Minute Spuizeit | offen |
| C035 | Banner Minuten | ⏰ Noch %d Minuten Spielzeit | ⏰ %d minutes of play time left | ⏰ No %d Minuten Spuizeit | offen |
| C036 | PIN Sperrzeit | 🔒 Kurz warten: noch %d Sekunden | 🔒 Wait a moment: %d seconds left | 🔒 Kurz warten: no %d Sekunden | offen |
| C037 | Eltern-Gate | Eltern-Bereich 🔐 | Parent area 🔐 | Eltern-Bereich 🔐 | offen |
| C038 | PIN setzen | Eltern-PIN festlegen | Set a parent PIN | Eltern-PIN festlegen | offen |
| C039 | PIN wiederholen | PIN nochmal eingeben | Enter the PIN again | PIN nomoi eigebn | offen |
| C040 | PIN Untertitel | 4–6 Ziffern. Bitte keine Geburtstage – die erraten Kinder am schnellsten! 🙈 | 4–6 digits. Please no birthdays – children guess those first! 🙈 | 4–6 Ziffern. Bitte koane Geburtstage – de erraten Kinder am schnellsten! 🙈 | offen |
| C041 | PIN Fehler | Die PINs waren verschieden – nochmal! | The PINs were different – try again! | De PINs waren verschieden – nomoi! | offen |
| C042 | PIN eingeben | Eltern-PIN eingeben | Enter parent PIN | Eltern-PIN eigebn | offen |
| C043 | Eltern-Gate Untertitel | Nur für Eltern – hier werden Profile, Aufgaben und Spielzeit verwaltet. | For parents only – profiles, tasks and play time are managed here. | Nur für Eltern – hier werden Profile, Aufgaben und Spuizeit verwaltet. | offen |
| C044 | Falsche PIN mit Sperre | Falsche PIN – kurze Pause 🔒 | Wrong PIN – short break 🔒 | Falsche PIN – kurze Pause 🔒 | offen |
| C045 | Falsche PIN | Falsche PIN, nochmal versuchen | Wrong PIN, try again | Falsche PIN, nomoi versuchen | offen |
| C046 | Eltern Infokarte | Ehrlich gesagt: Der Eltern-Modus steuert nur Wuselfang auf diesem Gerät. Andere Apps oder Geräte begrenzt er nicht – dafür gibt es Google Family Link. Alles bleibt lokal auf dem Handy, kein Konto, keine Cloud. 💛 | To be honest: Parent mode only controls Wuselfang on this device. It does not limit other apps or devices – Google Family Link does that. Everything stays on this phone, no account, no cloud. 💛 | Ehrlich gsagt: Der Eltern-Modus steuert nur Wuselfang auf dem Gerät. Andere Apps oder Geräte begrenzt er ned – dafür gibt's Google Family Link. Ois bleibt lokal auf'm Handy, koa Konto, koa Cloud. 💛 | offen |
| C047 | Profilauswahl | Kind wechseln 🐾 | Switch child 🐾 | Kind wechseln 🐾 | offen |
| C048 | Profilauswahl | Wer spielt? 🐾 | Who is playing? 🐾 | Wer spuit? 🐾 | offen |
| C049 | Profilwechsel/Kind-Ansicht | Hallo %s! 👋 | Hello %s! 👋 | Hallo %s! 👋 | offen |
| C050 | Profilwechsel PIN | PIN von %s – oder Eltern-PIN: | PIN for %s – or parent PIN: | PIN von %s – oder Eltern-PIN: | offen |
| C051 | Profilwechsel PIN | Eltern-PIN eingeben, um %s zu wählen: | Enter the parent PIN to choose %s: | Eltern-PIN eigebn, um %s auszuwähln: | offen |
| C052 | Profilauswahl Abbrechen | Abbrechen – bei %s bleiben | Cancel – stay with %s | Abbrechen – bei %s bleibn | offen |
| C053 | Profilwechsel zurück | ‹ Anderes Kind | ‹ Another child | ‹ A anders Kind | offen |
| C054 | Profilauswahl leer | Noch kein Kinderprofil da. Eltern legen im Eltern-Bereich das erste Profil an. 👨‍👩‍👧 | No child profile yet. Parents can add the first profile in the parent area. 👨‍👩‍👧 | No koa Kinderprofil da. Eltern legen im Eltern-Bereich des erste Profil an. 👨‍👩‍👧 | offen |
| C055 | Aktives Kind Format | %s ✓ | %s ✓ | %s ✓ | offen |
| C056 | Aktives Kind | Gerade aktiv | Active now | Grad aktiv | offen |
| C057 | Profilauswahl Restzeit | ⏰ %d Minuten Spielzeit | ⏰ %d minutes of play time | ⏰ %d Minuten Spuizeit | offen |
| C058 | Profilauswahl keine Zeit | ⭐ Aufgaben warten auf dich! | ⭐ Tasks are waiting for you! | ⭐ Aufgaben warten auf di! | offen |
| C060 | V1 Kind Infokarte | Fast geschafft! Mach „%s“ und verdiene %d Minuten. 💪 | Nearly there! Do “%s” and earn %d minutes. 💪 | Fast gschafft! Mach „%s“ und verdien %d Minuten. 💪 | offen |
| C061 | V1 Kind keine Aufgabe | Gerade gibt es keine offene Aufgabe. Frag deine Eltern, ob sie dir eine geben oder Zeit schenken. 💛 | There is no open task right now. Ask your parents if they can give you one or gift you some time. 💛 | Grad gibt's koa offene Aufgabe. Frag deine Eltern, ob sie dir oane geben oder Zeit schenken. 💛 | offen |
| C062 | V1 Kind leer | Noch keine Aufgaben. Deine Eltern können im Eltern-Bereich welche anlegen. | No tasks yet. Your parents can add some in the parent area. | No koane Aufgaben. Deine Eltern können im Eltern-Bereich welche anlegen. | offen |
| C063 | V1 Aufgabe Zeile | %s · +%d Minuten ⏰ | %s · +%d minutes ⏰ | %s · +%d Minuten ⏰ | offen |
| C064 | V1 Button Auto | Erledigt! +%d Min. 🎉 | Done! +%d min 🎉 | Gmocht! +%d Min. 🎉 | offen |
| C065 | V1 Button | Erledigt! ✔ | Done! ✔ | Gmocht! ✔ | offen |
| C066 | V1 Wartet | Wartet auf Mama/Papa … ⏳ | Waiting for Mum/Dad … ⏳ | Wartet auf Mama/Papa … ⏳ | offen |
| C067 | Täglich erledigt | Geschafft! Morgen wieder. 🌅 | Done! Again tomorrow. 🌅 | Gschafft! Morgn wieder. 🌅 | offen |
| C068 | Wöchentlich erledigt | Geschafft! Nächste Woche wieder. 📅 | Done! Again next week. 📅 | Gschafft! Nächste Woch wieder. 📅 | offen |
| C069 | Einmalig erledigt | Geschafft! 🎉 | Done! 🎉 | Gschafft! 🎉 | offen |
| C071 | Eltern-Bereich Kopfzeile | Eltern-Bereich 👨‍👩‍👧 | Parent area 👨‍👩‍👧 | Eltern-Bereich 👨‍👩‍👧 | offen |
| C073 | Eltern-Modus Untertitel | Nur Wuselfang auf diesem Gerät, alles lokal | Only Wuselfang on this device, everything local | Nur Wuselfang auf dem Gerät, ois lokal | offen |
| C076 | V1 Schalter Untertitel an | Kinder wählen ihr Profil (PIN) und spielen mit verdienter Zeit | Children choose their profile (PIN) and play with earned time | Kinder wählen ihr Profil (PIN) und spuin mit verdienter Zeit | offen |
| C077 | Schalter Untertitel aus | Wuselfang spielt sich wie immer, ohne Timer | Wuselfang works as always, without a timer | Wuselfang spuit sich wie immer, ohne Timer | offen |
| C078 | V1 Hinweistext | Kein Konto, keine Cloud, keine Werbung. Andere Apps/Geräte begrenzt Google Family Link. Guthaben wird nie als Strafe gestrichen. 💛 | No account, no cloud, no ads. Google Family Link limits other apps/devices. Balance is never removed as a punishment. 💛 | Koa Konto, koa Cloud, koa Werbung. Andere Apps/Geräte begrenzt Google Family Link. Guthaben wird nie als Strafe gestrichen. 💛 | offen |
| C079 | Gruppe | Zeit läuft | Time counts | Zeit lauft | offen |
| C080 | Zeit-läuft Untertitel | %s · gilt für alle Kinder, wirkt sofort | %s · for all children, starts right away | %s · gilt für alle Kinder, wirkt glei | offen |
| C081 | Zeit-läuft Erklärung | Nur Spiel-Screens (Lobby, Arena, Podium). Menüs kosten nichts. | Only game screens (lobby, arena, podium). Menus cost nothing. | Nur Spiel-Screens (Lobby, Arena, Podium). Menüs kosten nix. | offen |
| C082 | Zeit-läuft Erklärung abgeschafft | Ganze App-Zeit mit aktivem Kind, auch Menüs und Aufgaben. Profilauswahl/Eltern-Bereich zählen nicht. | All app time with an active child, including menus and tasks. Profile picker/parent area do not count. | Ganze App-Zeit mit aktivem Kind, auch Menüs und Aufgaben. Profilauswahl/Eltern-Bereich zählen ned. | offen |
| C083 | V1 Abschnitt | Genehmigungen ⏳ | Approvals ⏳ | Genehmigungen ⏳ | offen |
| C084 | V1 keine Genehmigungen | Nichts zu genehmigen – alles erledigt! 🎉 | Nothing to approve – all done! 🎉 | Nix zu genehmigen – ois erledigt! 🎉 | offen |
| C085 | V1 Button | Alle genehmigen (%d) ✅ | Approve all (%d) ✅ | Alle genehmigen (%d) ✅ | offen |
| C086 | Ersatzname | Kind | Child | Kind | offen |
| C087 | Genehmigungsliste | %s: %s | %s: %s | %s: %s | offen |
| C088 | Genehmigungsliste | +%d Minuten bei Genehmigung | +%d minutes when approved | +%d Minuten bei Genehmigung | offen |
| C089 | V1 Button | Genehmigen ✅ | Approve ✅ | Genehmigen ✅ | offen |
| C090 | V1 Button | Noch nicht | Not yet | No ned | offen |
| C091 | Abschnitt | Kinder 🐾 | Children 🐾 | Kinder 🐾 | offen |
| C092 | Namensfeld | Name | Name | Name | offen |
| C093 | Farbauswahl | Wusel-Farbe | Wusel colour | Wusel-Farb | offen |
| C094 | V1 Kind-Info | Guthaben: %d Min. · heute gespielt: %d Min. | Balance: %d min · played today: %d min | Guthaben: %d Min. · heit gspuit: %d Min. | offen |
| C095 | Button | +15 Min. schenken 🎁 | Gift +15 min 🎁 | +15 Min. schenken 🎁 | offen |
| C096 | Stepper Basiszeit | Basiszeit pro Tag 🌅 | Base play time per day 🌅 | Basiszeit pro Dog 🌅 | offen |
| C097 | Stepper-Wert | %d Min. | %d min | %d Min. | offen |
| C098 | Stepper Tagesmaximum | Tagesmaximum (0 = unbegrenzt) | Daily maximum (0 = unlimited) | Tagesmaximum (0 = unbegrenzt) | offen |
| C099 | Abschnitt | Kind-PIN 🔐 | Child PIN 🔐 | Kind-PIN 🔐 | offen |
| C100 | Kind-PIN gesetzt | Kind-PIN ist gesetzt: Profilwechsel zu diesem Kind geht mit Kind-PIN oder Eltern-PIN. | A child PIN is set: switching to this child works with the child PIN or parent PIN. | Kind-PIN is gesetzt: Profilwechsel zu dem Kind geht mit Kind-PIN oder Eltern-PIN. | offen |
| C101 | Kind-PIN nicht gesetzt | Optional: Ohne Kind-PIN ist für den Profilwechsel zu diesem Kind die Eltern-PIN nötig. | Optional: Without a child PIN, the parent PIN is needed to switch to this child. | Optional: Ohne Kind-PIN is für den Profilwechsel zu dem Kind die Eltern-PIN nötig. | offen |
| C102 | Kind-PIN Feld | Neue Kind-PIN (4–6 Ziffern) | New child PIN (4–6 digits) | Neue Kind-PIN (4–6 Ziffern) | offen |
| C103 | Button | Setzen | Set | Setzen | offen |
| C104 | Button | Kind-PIN entfernen | Remove child PIN | Kind-PIN entfernen | offen |
| C105 | V1 Abschnitt Aufgaben | Aufgaben für %s ⭐ | Tasks for %s ⭐ | Aufgaben für %s ⭐ | offen |
| C106 | V1 Vorlagen Hinweis | Vorlage antippen = Aufgabe anlegen: | Tap a template = create a task: | Vorlage antippen = Aufgabe anlegen: | offen |
| C107 | Vorlagen-Chip | %s +%d | %s +%d | %s +%d | offen |
| C108 | Aufgabenfeld | Eigene Aufgabe | Your own task | Eigene Aufgabe | offen |
| C109 | Stepper Wert | Wert | Value | Wert | offen |
| C110 | V1 Schalter | Auto-Genehmigung (Minuten sofort) | Auto-approve (minutes right away) | Auto-Genehmigung (Minuten sofort) | offen |
| C111 | Ersatztitel Aufgabe | Aufgabe | Task | Aufgabe | offen |
| C112 | V1 Button | Aufgabe anlegen ⭐ | Add task ⭐ | Aufgabe anlegen ⭐ | offen |
| C113 | Aufgabenliste | %s · +%d Min. · %s | %s · +%d min · %s | %s · +%d Min. · %s | offen |
| C114 | Aufgabenliste Auto | %s · +%d Min. · %s · Auto ✅ | %s · +%d min · %s · Auto ✅ | %s · +%d Min. · %s · Auto ✅ | offen |
| C115 | Aufgabenstatus | offen | open | offen | offen |
| C116 | Aufgabenstatus | wartet auf Genehmigung | waiting for approval | wartet auf Genehmigung | offen |
| C117 | Aufgabenstatus | erledigt | done | erledigt | offen |
| C118 | Button | Löschen | Delete | Löschen | offen |
| C119 | V1 Schalter | Auto-Genehmigung | Auto-approve | Auto-Genehmigung | offen |
| C120 | Abschnitt | Verlauf 🧾 | History 🧾 | Verlauf 🧾 | offen |
| C121 | Verlaufseintrag | • %s | • %s | • %s | offen |
| C122 | Profil löschen Rückfrage | Profil von %s mit Guthaben und Aufgaben wirklich löschen? | Really delete %s's profile with its balance and tasks? | Profil von %s mit Guthaben und Aufgaben wirklich löschen? | offen |
| C123 | Button | Ja, löschen | Yes, delete | Ja, löschen | offen |
| C125 | Button | Profil löschen | Delete profile | Profil löschen | offen |
| C126 | Abschnitt | Neues Kind anlegen 🐣 | Add a new child 🐣 | Neis Kind anlegen 🐣 | offen |
| C127 | Namensfeld | Name des Kindes | Child's name | Name vom Kind | offen |
| C128 | Button | Kind anlegen 🐣 | Add child 🐣 | Kind anlegen 🐣 | offen |
| C129 | Hinweis neues Kind | Neue Kinder starten mit %d Minuten Basiszeit für heute. | New children start with %d minutes of base play time for today. | Neue Kinder starten mit %d Minuten Basiszeit für heit. | offen |
| C130 | Abschnitt | Sicherheit 🔐 | Security 🔐 | Sicherheit 🔐 | offen |
| C131 | Button | Eltern-PIN ändern | Change parent PIN | Eltern-PIN ändern | offen |
| C132 | PIN-ändern Kopfzeile | Eltern-PIN ändern 🔐 | Change parent PIN 🔐 | Eltern-PIN ändern 🔐 | offen |
| C133 | PIN-ändern Titel | Neue Eltern-PIN | New parent PIN | Neue Eltern-PIN | offen |
| C134 | PIN-ändern Untertitel | 4–6 Ziffern, keine Geburtstage 🙈 | 4–6 digits, no birthdays 🙈 | 4–6 Ziffern, koane Geburtstage 🙈 | offen |

## D – Album, Tagesüberraschung, Zufall, Update, Online-Status, Fehler/Meldungen

| ID | Kontext | Deutsch | Englisch | Bayerisch | Status |
|---|---|---|---|---|---|
| D001 | Jubel-Banner, %s Jubelspruch | 🎉 %s Aufgabe geschafft! ⭐ | 🎉 %s You did your task! ⭐ | 🎉 %s Aufgabe gschafft! ⭐ | offen |
| D003 | Zeit-Warnbanner | ⏰ Noch 5 Minuten Spielzeit! | ⏰ 5 minutes of play time left! | ⏰ No 5 Minuten Spielzeit! | offen |
| D004 | Zeit-Warnbanner | ⏰ Noch 1 Minute – letzte Runde! | ⏰ 1 minute left – last round! | ⏰ No 1 Minute – letzte Rund! | offen |
| D005 | V1 Spielzeit leer Menü | ⏰ Spielzeit leer – verdiene dir neue Minuten! ⭐ | ⏰ No play time left – earn some new minutes! ⭐ | ⏰ Spielzeit leer – verdien da neue Minuten! ⭐ | offen |
| D006 | Spielzeit leer Runde | ⏰ Spielzeit leer – diese Runde noch zu Ende! ⭐ | ⏰ No play time left – finish this round! ⭐ | ⏰ Spielzeit leer – die Rund no fertig spuin! ⭐ | offen |
| D010 | Stickeralbum Titel | Stickeralbum ⭐ | Sticker album ⭐ | Stickeralbum ⭐ | offen |
| D011 | Album Untertitel | 🪙 %s Punkte-Konto · %d von %d Stickern | 🪙 %s points saved · %d of %d stickers | 🪙 %s Punkte-Konto · %d von %d Sticker | offen |
| D012 | Album Untertitel Goldsterne | 🪙 %s Punkte-Konto · %d von %d Stickern · 🌟 %d Goldsterne | 🪙 %s points saved · %d of %d stickers · 🌟 %d gold stars | 🪙 %s Punkte-Konto · %d von %d Sticker · 🌟 %d Goldstern | offen |
| D013 | Tagesüberraschung Titel | 🎁 Tagesüberraschung | 🎁 Daily surprise | 🎁 Tagesüberraschung | offen |
| D014 | Tagesüberraschung erhalten | Du hast bekommen: %s %s! 🎉 | You got: %s %s! 🎉 | Du hast kriagt: %s %s! 🎉 | offen |
| D015 | Tagesüberraschung Album voll | Ein Goldstern für dich! 🌟 Dein Album ist schon voll! | A gold star for you! 🌟 Your album is already full! | A Goldstern für di! 🌟 Dei Album is scho voll! | offen |
| D016 | Tagesüberraschung verfügbar | Heute wartet ein kleines Geschenk auf dich! | A little gift is waiting for you today! | Heut wart a kloans Gschenk auf di! | offen |
| D017 | Tagesüberraschung Button | Geschenk öffnen 🎁 | Open gift 🎁 | Gschenk aufmacha 🎁 | offen |
| D018 | Tagesüberraschung geöffnet | Heute schon geöffnet – morgen wartet die nächste! 🌈 | Already opened today – the next one waits tomorrow! 🌈 | Heut scho aufgmacht – morgn wart die nächste! 🌈 | offen |
| D020 | Gesammelter Sticker | Geschafft! 🎉 | Got it! 🎉 | Gschafft! 🎉 | offen |
| D022 | Familien-Woche Titel | Unsere Woche | Our week | Unsere Woch | offen |
| D023 | Familien-Woche Untertitel | Was wir diese Woche zusammen geschafft haben | What we did together this week | Was ma diese Woch zamm gschafft ham | offen |
| D026 | Familien-Woche Schluss | Jede Runde und jede Aufgabe zählt – ihr seid ein tolles Team! 💛 | Every round and every task counts – you are a great team! 💛 | Jede Rund und jede Aufgabe zählt – ihr seids a tolles Team! 💛 | offen |
| D027 | Wochenzeile Singular | %d Runde | %d round | %d Rund | offen |
| D028 | Wochenzeile Plural | %d Runden | %d rounds | %d Rundn | offen |
| D029 | Wochenzeile Singular | %d Fang | %d catch | %d Fang | offen |
| D030 | Wochenzeile Plural | %d Fänge | %d catches | %d Fäng | offen |
| D031 | Wochenzeile Singular | %d Aufgabe geschafft | %d task done | %d Aufgabe gschafft | offen |
| D032 | Wochenzeile Plural | %d Aufgaben geschafft | %d tasks done | %d Aufgaben gschafft | offen |
| D033 | Wochenzeile leer | Bereit für die erste Runde der Woche! 🎈 | Ready for the first round of the week! 🎈 | Bereit für die erste Rund von der Woch! 🎈 | offen |
| D035 | Zufall-Dialog Titel | Wusel wirklich zufällig ändern? 🎲 | Really change your Wusel by chance? 🎲 | Wusel wirklich zufällig ändern? 🎲 | offen |
| D036 | Zufall-Dialog Nachricht | Dein gestalteter Wusel geht dann verloren. Keine Sorge: Danach kannst du sie mit „Rückgängig“ wieder zurückholen. 💖 | Your Wusel you made will be gone. Do not worry: After that, you can bring it back with “Undo”. 💖 | Dei selber gmachter Wusel geht dann verloren. Koa Sorg: Danach kannst ihn mit „Rückgängig“ wieder zruckholn. 💖 | offen |
| D037 | Zufall-Dialog Bestätigen | Ändern 🎲 | Change 🎲 | Ändern 🎲 | offen |
| D039 | Zufall rückgängig | ↩️ Rückgängig – alter Wusel zurück | ↩️ Undo – bring back my old Wusel | ↩️ Rückgängig – alter Wusel zruck | offen |
| D040 | Zufallsname | Wuschel | Wuschel | Wuschel | offen |
| D041 | Zufallsname | Knuffel | Knuffel | Knuffel | offen |
| D042 | Zufallsname | Pummel | Pummel | Pummel | offen |
| D043 | Zufallsname | Flocke | Flocke | Flocke | offen |
| D044 | Zufallsname | Krümel | Krümel | Krümel | offen |
| D045 | Zufallsname | Schnuffi | Schnuffi | Schnuffi | offen |
| D046 | Zufallsname | Wölkchen | Wölkchen | Wölkchen | offen |
| D047 | Zufallsname | Puschel | Puschel | Puschel | offen |
| D048 | Zufallsname | Knuddel | Knuddel | Knuddel | offen |
| D049 | Zufallsname | Muffin | Muffin | Muffin | offen |
| D050 | Zufallsname | Keks | Keks | Keks | offen |
| D051 | Zufallsname | Pudding | Pudding | Pudding | offen |
| D052 | Zufallsname | Waffel | Waffel | Waffel | offen |
| D053 | Zufallsname | Zimt | Zimt | Zimt | offen |
| D054 | Zufallsname | Honig | Honig | Honig | offen |
| D055 | Zufallsname | Nudel | Nudel | Nudel | offen |
| D056 | Zufallsname | Bommel | Bommel | Bommel | offen |
| D057 | Zufallsname | Flauschi | Flauschi | Flauschi | offen |
| D058 | Zufallsname | Kuller | Kuller | Kuller | offen |
| D059 | Zufallsname | Murmel | Murmel | Murmel | offen |
| D060 | Zufallsname | Pieps | Pieps | Pieps | offen |
| D061 | Zufallsname | Quietsch | Quietsch | Quietsch | offen |
| D062 | Zufallsname | Rübe | Rübe | Rübe | offen |
| D063 | Zufallsname | Schnurzel | Schnurzel | Schnurzel | offen |
| D064 | Zufallsname | Stups | Stups | Stups | offen |
| D065 | Zufallsname | Taps | Taps | Taps | offen |
| D066 | Zufallsname | Wackel | Wackel | Wackel | offen |
| D067 | Zufallsname | Zottel | Zottel | Zottel | offen |
| D068 | Zufallsname | Brummel | Brummel | Brummel | offen |
| D069 | Zufallsname | Hoppel | Hoppel | Hoppel | offen |
| D070 | Zufallsname | Kringel | Kringel | Kringel | offen |
| D071 | Zufallsname | Mops | Mops | Mops | offen |
| D072 | Zufallsname | Püppi | Püppi | Püppi | offen |
| D073 | Zufallsname | Schluffi | Schluffi | Schluffi | offen |
| D074 | Zufallsname | Töffel | Töffel | Töffel | offen |
| D075 | Zufallsname | Wirbel | Wirbel | Wirbel | offen |
| D076 | Zufallsname | Zausel | Zausel | Zausel | offen |
| D077 | Zufallsname | Knirps | Knirps | Knirps | offen |
| D078 | Zufallsname | Pfötchen | Pfötchen | Pfötchen | offen |
| D079 | Zufallsname | Schnuffel | Schnuffel | Schnuffel | offen |
| D081 | Update aktuell | Du hast die neueste Version 🎉 | You have the newest version 🎉 | Du hast die neueste Version 🎉 | offen |
| D083 | Update Fehler | Gerade keine Verbindung – versuch es später nochmal 📡 | No connection right now – try again later 📡 | Grad koa Verbindung – probier's später nomal 📡 | offen |
| D087 | Online-Status Home | ist auf dem Startbildschirm 🏠 | is on the home screen 🏠 | is aufm Startbildschirm 🏠 | offen |
| D088 | Online-Status Lobby | wartet in einer Lobby 🎉 | is waiting in a lobby 🎉 | wart in einer Lobby 🎉 | offen |
| D089 | Online-Status Spiel | spielt gerade 🏃 | is playing right now 🏃 | spuit grad 🏃 | offen |
| D090 | Host zu wenige | Mindestens 2 Teilnehmer nötig – lade jemanden ein oder stelle Bots dazu. | You need at least 2 players – invite someone or add bots. | Mindestens 2 Spieler braucht's – lad wen ein oder stell Bots dazu. | offen |
| D091 | Host Port belegt | Port %d ist belegt. Läuft Wuselfang schon als Host? | Port %d is already in use. Is Wuselfang already running as host? | Port %d is scho belegt. Laft Wuselfang scho als Host? | offen |
| D092 | Spiel voll | Das Spiel ist schon voll (12 Spieler). | The game is already full (12 players). | Des Spiel is scho voll (12 Spieler). | offen |
| D093 | Spieler dazu | %s ist dazugekommen! 👋 | %s joined! 👋 | %s is dazukemma! 👋 | offen |
| D094 | Spieler gegangen | %s ist gegangen. 👋 | %s left. 👋 | %s is ganga. 👋 | offen |
| D095 | Keine Verbindung, %s IP | Keine Verbindung zu %s. Gleiches WLAN? Ist das Spiel beim Host noch offen? | No connection to %s. Same Wi-Fi? Is the game still open at the host? | Koa Verbindung zu %s. Gleiches WLAN? Is des Spiel beim Host no offen? | offen |
| D096 | Wiederverbinden | Verbindung wackelt – ich komme zurück … 📡 | The connection is shaky – I will be back … 📡 | Verbindung wackelt – i kimm zruck … 📡 | offen |
| D097 | Verbindung verloren | Verbindung zum Host verloren. Ist das WLAN noch da? | Lost the connection to the host. Is the Wi-Fi still there? | Verbindung zum Host verlorn. Is des WLAN no da? | offen |
| D098 | Host beendet | Der Host hat das Spiel beendet. 👋 | The host ended the game. 👋 | Der Host hat des Spiel beendet. 👋 | offen |
| D099 | Gefundenes Spiel Dienstname | Wuselfang von %s | Wuselfang by %s | Wuselfang von %s | offen |
| D100 | Spielstart-Prüfung | Mindestens 2 Spieler nötig | At least 2 players are needed | Mindestens 2 Spieler braucht's | offen |
| D101 | Raumcode-Platzhalter | ??? | ??? | ??? | offen |

## E – Aussehen-Labels, Rundenende, Countdown

| ID | Kontext | Deutsch | Englisch | Bayerisch | Status |
|---|---|---|---|---|---|
| E001 | Körperform | Kugelrund | Round as a ball | Kugelrund | offen |
| E002 | Körperform | Ei | Egg | Ei | offen |
| E003 | Körperform | Würfelchen | Little cube | Würfelchen | offen |
| E004 | Körperform | Birne | Pear | Birne | offen |
| E005 | Ohren | Keine | None | Keine | offen |
| E006 | Ohren | Spitzohren | Pointy ears | Spitzohren | offen |
| E007 | Ohren | Rundohren | Round ears | Rundohren | offen |
| E008 | Ohren | Hörnchen | Little horns | Hörnchen | offen |
| E009 | Ohren | Fühler | Feelers | Fühler | offen |
| E010 | Augen | Knopfaugen | Button eyes | Knopfaugen | offen |
| E011 | Augen | Frohe Augen | Happy eyes | Frohe Augen | offen |
| E012 | Augen | Schlafaugen | Sleepy eyes | Schlafaugen | offen |
| E013 | Augen | Sternaugen | Star eyes | Sternaugen | offen |
| E014 | Mund | Lächeln | Smile | Lächeln | offen |
| E015 | Mund | Staunen | Wow mouth | Staunen | offen |
| E016 | Mund | Grinsen | Grin | Grinsen | offen |
| E017 | Mund | Katzenmund | Cat mouth | Katzenmund | offen |
| E018 | Accessoire | Keins | None | Keins | offen |
| E019 | Accessoire | Schleife | Bow | Schleife | offen |
| E020 | Accessoire | Käppi | Cap | Käppi | offen |
| E021 | Accessoire | Blume | Flower | Blume | offen |
| E022 | Accessoire | Brille | Glasses | Brille | offen |
| E023 | Accessoire | Partyhut | Party hat | Partyhut | offen |
| E024 | Rundenende Podium | Zeit um! ⏰ | Time up! ⏰ | Zeit um! ⏰ | offen |
| E025 | Rundenende Podium | Alle infiziert! 🦠 | Everyone infected! 🦠 | Alle infiziert! 🦠 | offen |
| E026 | Rundenende Podium | Alle versteinert! 🗿 | Everyone turned to stone! 🗿 | Alle verstoanert! 🗿 | offen |
| E027 | Rundenende Podium | Zu wenige Wusel übrig! 👋 | Too few Wusels left! 👋 | Zu wenige Wusel übrig! 👋 | offen |
| E028 | Countdown | Bereit machen … | Get ready … | Bereit machen … | offen |
| E029 | Countdown | Los! | Go! | Los! | offen |
| E030 | App-Name | Wuselfang | Wuselfang | Wuselfang | offen |

## Unsichere Stellen / Entscheidungen

- **Eltern-Modus im Umbau:** Core ist schon V2 (Beitrag/Danke/Basiszeit/Zusatzzeit, C001–C032), UI beim Extrahieren noch V1 (Aufgabe/Genehmigung/Guthaben/verdienen). V1-Zeilen sind mit „V1“ markiert; nach v0.17.0 dieses Blatt gegen den fertigen Stand abgleichen und verschwundene Zeilen streichen, neue V2-UI-Texte ergänzen.
- **Beitrag/Basiszeit:** Englisch „helping job“ / „base play time“ gewählt; Bayerisch Begriffe stehen gelassen. Alternative kindlich „wos zum Mithoifa“ / „feste Spuizeit jeden Dog“ – Glossar entscheidet.
- **Plural:** Viele `%d Minuten/Bots/Runden`-Vorlagen ohne Einzahl-Form; Pluralregeln in der Umsetzung entscheiden.
- **Zufalls-/Bot-Namen** (D040–D079, A324–A331) als Eigennamen unverändert; englische Namen wären möglich, aber dann geht der Klang verloren.
- **Sound-Def-Namen** (A229–A300) aufgenommen, falls in Vorschau/Editor sichtbar; falls rein intern, streichen.
- **D099** ist zugleich Netzwerk-Dienstname und wird beim Finden zerlegt – Übersetzung nur zusammen mit der Zerlegung ändern.
- **Hausaufgaben-Erkennung** im Code sucht das Wort „Hausaufgaben“ in Titeln; pro Sprache mitlokalisieren, sonst greift „nie Zusatzzeit“ bei englischen Titeln nicht.
- **Englisch:** britische Schreibweise (colour, favourite, Mum) gewählt – US-Englisch wäre Alternative.
- **Bayerisch:** leichte, gut lesbare Formen (heit, Dog, Spuin, koa, ned, nomoi), Elterntexte bewusst nah am Standard. Keine normierte Schreibung – Familien-Ohr entscheidet.
- **Nicht aufgenommen:** reine Emoji-/Symbol-/Zahl-Anzeigen, PIN-Tastatur, Protokoll-/Log-/Code-Strings, Farb-Kommentare im Code.
