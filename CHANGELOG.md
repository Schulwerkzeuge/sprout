# Änderungen

Was sich zwischen den Fassungen von Sprout geändert hat. Die Nummern folgen dem Muster
Hauptversion.Nebenversion.Korrektur: Solange die Hauptversion 0 ist, kann sich noch etwas ändern;
bisher laufen alle Programme der Lernenden mit jeder neuen Fassung unverändert weiter.

Wie man eine neue Fassung ins eigene BlueJ-Projekt holt, steht in der README unter
„Neue Sprout-Fassung ins eigene Projekt holen“.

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
