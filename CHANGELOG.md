# Änderungen

Was sich zwischen den Fassungen von Sprout geändert hat. Die Nummern folgen dem Muster
Hauptversion.Nebenversion.Korrektur: Solange die Hauptversion 0 ist, kann sich noch etwas ändern;
Änderungen, die alte Programme betreffen, sind ausdrücklich genannt.

Wie man eine neue Fassung ins eigene BlueJ-Projekt holt, steht in der README unter
„Neue Sprout-Fassung ins eigene Projekt holen“.

## 0.3.0

### Für den Unterricht

- **Fehler sichtbar:** Stürzt `update()`, `onClick()` oder `onKey()` ab, steht das jetzt in Rot in der
  Bedienleiste, z. B. „Fehler in Ball – siehe Terminal“, statt nur „Takt angehalten“.
- **NaN und unendlich:** `moveTo`, `moveBy`, `scale` usw. melden ungültige Werte (etwa nach `0.0/0`) mit einer
  Erklärung. Bisher verschwand die Figur ohne Meldung. Programme, in denen das unbemerkt vorkam, halten jetzt an.
- **Text:** `"eins\nzwei"` steht in zwei Zeilen; `setText('a')` zeigt den Buchstaben statt der Zahl 97.
- **Markierungen nicht nur über die Farbe:** Markierte Knoten haben einen zweiten Ring, markierte gerichtete Kanten
  sind dicker (ungerichtete waren es schon), markierte Matrixfelder haben einen inneren Rahmen, hervorgehobene
  Balken einen schwarzen Rand. Das hilft bei Rot-Grün-Schwäche und im Schwarz-Weiß-Druck.
- **Stift:** Lange Spuren bremsen nicht mehr. 30 000 Linien: etwa 55 statt 11 Bilder pro Sekunde.
- **Ausgabebereich:** Sehr lange Zeilen bremsen nicht mehr.

### Im Quelltext

- Tests mit echtem Fenster laufen mit `./gradlew fensterTests` und bei GitHub mit virtuellem Bildschirm.
- Neue Klasse `TraceLayer` (die Spur der Stifte als Bild).

## 0.2.1

Behobene Fehler:

- **Takt:** Nach `stop()` und gleich darauf `start()` (z. B. im Knopf „Neues Spiel“) lief der alte Takt weiter,
  und das Programm wurde mit jedem Klick schneller.
- **Tastatur:** Wechselte man bei gedrückter Taste das Fenster oder öffnete sich der Debugger, galt die Taste
  danach für immer als gedrückt. Dasselbe gilt für die Maustaste.
- **Textfeld:** Ein unsichtbares Feld (auch in einer unsichtbaren Gruppe) nimmt dem Programm keine Tasten mehr
  weg. Eingefügter Text kommt vollständig an (bis 500 Zeichen). `isNumber()` hält `5d`, `NaN` oder `0x1p3`
  nicht mehr für Zahlen.
- **`update()`** wird erst aufgerufen, wenn der Konstruktor der Figur fertig ist, auch wenn er lange dauert oder
  im Debugger angehalten ist.
- **Ansichten** bauen ihre Figuren in ihrer eigenen Welt, auch wenn inzwischen eine zweite geöffnet wurde. Ein
  fehlerhaftes `toString()` friert das Fenster nicht mehr ein. Bei langen Listen steht „… weitere“ unter dem
  letzten Element statt darüber.
- **Tasten:** `Keyboard.isPressed` kennt auch `"delete"`, `"home"` und `"end"`; für „entf“ wird `"delete"`
  vorgeschlagen.
- **`getRotation()`** liefert nie 360, sondern 0.

## 0.2.0

### Für den Unterricht

- **Neues Fenster nach dem Übersetzen in BlueJ:** BlueJ schließt beim Übersetzen alle Fenster. Bisher
  erschien danach keine Zeichenfläche mehr, bis BlueJ neu gestartet wurde; jetzt öffnet die nächste Figur
  einfach ein neues Fenster.
- **Fenster in der Größe änderbar:** Das Fenster lässt sich ziehen und unter Windows neben BlueJ kacheln.
  Die Welt wird passend vergrößert oder verkleinert; Koordinaten und Klicks beziehen sich weiter auf die
  Welt. Ist die Welt größer als der Bildschirm, startet das Fenster verkleinert.
- **Bedienleiste:** zeigt die Größe der Welt (mit Maßstab, falls verkleinert) und die Lage der Maus in der
  Welt, z. B. „Maus (312|145)“, zum Ablesen von Koordinaten.
- **Tastatur:** Die Knöpfe der Bedienleiste gehen auch mit F5 bis F8 (Anhalten/Weiter, Einzelschritt,
  Zeitlupe, Inspektor). Programme der Lernenden bekommen diese Tasten nicht zu sehen.
- **Besser lesbar:** Hinweistexte in den Ansichten (z. B. „isEmpty() liefert true“, die Nullen der
  Adjazenzmatrix) sind dunkler und erfüllen jetzt die übliche Kontrastempfehlung (4,5 : 1).
- **Klassenübersicht:** Das Schulpaket enthält `Sprout-Klassen.html` mit allen Klassen, getrennt nach
  Konstruktoren, Aufträgen, Anfragen und Methoden zum Überschreiben, dazu die vollständige Javadoc.
- **Weniger Rechenzeit:** Das Fenster zeichnet nur noch neu, wenn sich etwas geändert hat. Ein ruhendes
  Bild wie in Stufe 1 braucht etwa ein Drittel der bisherigen Rechenzeit, schont also Akku und Lüfter
  der Schulgeräte. Programme mit Takt warten kaum noch auf das Zeichnen.
- **Fassung sichtbar:** `Start.systempruefung()` zeigt, welche Sprout-Fassung im Projekt steckt.

### Im Quelltext

- Lesbarkeit überarbeitet: Abkürzungen ausgeschrieben, Zahlen als benannte Konstanten, die schwierigen
  Stellen (Berührungsprüfung, Farbvorschläge bei Tippfehlern) ausführlich kommentiert.
- Große Klassen aufgeteilt: Die Zeichentechnik besteht jetzt aus Klassen mit je einer Aufgabe (Fenster,
  Zeichenfläche, Bedienleiste, Tasten, Zeichenbefehle); aus `World` sind die Zustellung von Klicks und
  Tasten (`Delivery`, `Input`) und die Sicht des Fensters (`WorldScene`) ausgelagert. Die Aufruffolge im
  BlueJ-Debugger bleibt gleich kurz.
- `touches` ist schneller: Liegen die umgebenden Rechtecke zweier Figuren getrennt, entfällt die genaue
  Rechnung (500 Figuren jeder gegen jeden: etwa 14 statt 21 ms). Die Ergebnisse sind dieselben.
- Hinweis in Dokumentation und README: Der Netzwerk-Mithörer nimmt Verbindungen aus dem ganzen Netz an.

## 0.1.0

Erste öffentliche Fassung: Stufe 1 und 2 (Objekte benutzen, eigene Klassen, Takt, Ereignisse,
Bedienelemente) und die Ansichten für die Abiturklassen der Q-Phase (Stapel, Schlange, Liste, Binärbaum,
Graph, Datenbank, Netzwerk).
