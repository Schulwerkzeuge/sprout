# Wie Sprout gebaut ist

Diese Seite ist ein Lesepfad durch den Quelltext: für Mitwirkende und für Lernende, die wissen wollen, was
hinter `new Circle()` steckt. Jede Station nennt die Datei und die Stelle, mit der man anfangen sollte.

## Die drei Grundsätze

1. **Lernende sehen nur `sprout` und `sprout.viz`.** Alles andere ist intern und darf sich ändern.
2. **Sprout zeichnet nie direkt.** Die Figuren beschreiben sich über die Schnittstelle `sprout.spi.Painter`,
   die nur Zahlen, Zeichenketten und Farben als Zahlen kennt. Die einzige Umsetzung ist bisher
   `sprout.java2d`; eine für den Browser könnte dazukommen, ohne dass sich für Lernende etwas ändert.
3. **Die Ansichten lesen nur.** Sie rufen keine Methoden der Datenstrukturen auf, sondern lesen deren
   Attribute. So stört eine Ansicht nie einen laufenden Algorithmus.

## Lesepfad

### 1. Eine Figur: `Shape.java`, dann `Circle.java`

`Shape` ist die Oberklasse aller Figuren: Lage, Drehung, Farbe, Sichtbarkeit und die Aufträge, die alle
Figuren gemeinsam haben. Am Anfang stehen die öffentlichen Aufträge (`moveBy`, `setColor` …), weiter unten
die internen Methoden, mit denen die Welt eine Figur zeichnet und trifft. `Circle` zeigt, wie wenig eine
einzelne Figur selbst tun muss: ihren Umriss beschreiben (`addOutline`) und sich zeichnen (`paintShape`).

Auf zwei Dinge achten:

- Jede Änderung sperrt `World.LOCK`. So wird nie eine halb geänderte Figur gezeichnet.
- Eine Figur ist erst „fertig“, wenn der Konstruktor der Bibliotheksklasse am Ende `ready()` aufruft.
  Vorher wird sie weder gezeichnet noch getroffen noch vom Takt erfasst.

### 2. Die Welt: `World.java`, `Delivery.java`, `Input.java`, `WorldScene.java`

Die Welt verwaltet die Figuren, den Takt und die Ereignisse. Lesenswert in dieser Reihenfolge:

| Stelle | Was dort passiert |
|---|---|
| `start()`, `stop()` | Takt an und aus |
| `step()` | ein Takt: zuerst die Ereignisse, dann `update()` bei allen Figuren |
| `deliver(...)` | die einzige Stelle, an der die Welt Methoden der Lernenden aufruft |
| `Delivery.collect(...)` | wer einen Klick oder eine Taste bekommt (Eingaben warten als `Input` in einer Liste) |
| `Ticker`, `EventThread`, `SingleStep` | die drei Threads, in denen Code der Lernenden läuft |
| `WorldScene` | was das Fenster von der Welt sieht: Figuren zum Zeichnen, Maus, Tasten, Bedienleiste |

### 3. Threads und Sperren

Hier liegen die schwierigsten Entscheidungen. Kurz zusammengefasst:

- **Zeichnen** läuft im Swing-Thread. Etwa 60-mal pro Sekunde werden die Zeichenbefehle aufgezeichnet
  (`Recording`); nur dabei ist `World.LOCK` gesperrt, und zwar kurz (bei 5000 Figuren etwa 0,2 ms).
  Gezeichnet wird danach ohne Sperre und nur, wenn sich die Befehle gegenüber dem letzten Bild geändert haben.
- **Code der Lernenden** (`update`, `onClick`, `onKey`) läuft im Takt-Thread, im Ereignis-Thread (wenn kein
  Takt läuft) oder im Einzelschritt-Thread, aber nie gleichzeitig: Dafür sorgt die Sperre `World.STUDENT`.
- Code der Lernenden läuft **ohne** `World.LOCK` und nie im Swing-Thread. Hält ein Debugger dort an,
  zeichnet das Fenster weiter.
- Die Threads sind benannte Klassen, und `deliver` ruft die Methoden der Lernenden direkt auf, nicht über
  Lambdas. So bleibt die Aufruffolge im BlueJ-Debugger kurz:
  `Ball.update ← World.deliver ← World.step ← World$Ticker.run`.

Die Tests in `src/test/java/sprout/Tests.java` halten diese Regeln fest, etwa „keine Ereignisse, solange
der Konstruktor einer eigenen Figur noch läuft“.

### 4. Zeichnen: `spi/Painter.java`, `spi/Scene.java`, `java2d/`

`Painter` ist alles, was eine Zeichentechnik können muss. Das Paket `java2d` setzt sie mit Swing um, eine
Klasse je Aufgabe:

| Klasse | Aufgabe |
|---|---|
| `Java2DBackend` | Fenster öffnen, Text messen, Bilder laden, Bildschirmfotos |
| `SceneWindow` | das Fenster mit Zeichenfläche und Bedienleiste, Lage auf dem Bildschirm |
| `WorldView` | die Zeichenfläche: vergrößert oder verkleinert die Welt passend zum Fenster und rechnet Mauskoordinaten in Weltkoordinaten um; die Welt selbst weiß davon nichts |
| `Toolbar` | die Bedienleiste (Takt, Einzelschritt, Zeitlupe, Inspektor, Größe, Maus) |
| `Keys` | Tastennamen wie `"left"` und Einfügen aus der Zwischenablage |
| `Recording` | zeichnet die Befehle eines Bildes auf; gleiche Befehle heißt gleiches Bild, dann wird nicht neu gezeichnet |
| `TraceLayer` | bewahrt lange Spuren der Stifte als Bild auf und malt nur neue Linien dazu |
| `Java2DPainter` | die Zeichenbefehle der Figuren in Java2D |

Wer eine andere Zeichentechnik anbinden will, fängt bei `spi/Backend.java` an.

### 5. Gruppen und Bedienelemente: `Group.java`, `Button.java`, `TextField.java`

Eine Gruppe ist selbst eine Figur und enthält Figuren. Knopf und Textfeld sind gewöhnliche, selbst
gezeichnete Figuren, keine Swing-Bauteile; deshalb lassen sie sich verschieben, drehen und in Gruppen stecken.

### 6. Ansichten: `viz/`

Alle Ansichten folgen demselben Muster:

1. Ein **Leser** macht aus dem Objekt ein einfaches Zwischenergebnis, z. B. `StructureReader.readLinear`
   für Stapel, Schlange und Liste oder `GraphReader.read` für Graphen.
2. Aus dem Zwischenergebnis wird eine **Signatur** berechnet. Nur wenn sie sich ändert, zeichnet die Ansicht neu.
3. Die Ansicht **zeichnet** mit gewöhnlichen Figuren (`box`, `text`, `arrow` in `StructureView`).

Empfohlene Reihenfolge: `StructureView` (gemeinsame Oberklasse) → `StackView` und `LinearDrawer` →
`StructureReader` → `TreeView` → `GraphView` mit `GraphReader` und `GraphLayout` → `DatabaseView`.
`NetworkView` ist anders gebaut: Sie liest keine Objekte, sondern reicht als „Mithörer“ die Zeilen zwischen
Clients und Server weiter und zeichnet sie als Ablaufdiagramm.

Erkannt wird der Aufbau, nicht der Name: Ein Knoten ist ein Objekt mit einem Verweis auf ein Objekt
derselben Klasse, eine Kante ein Objekt mit zwei Verweisen auf Knoten. Deshalb funktionieren die Ansichten
mit den Abiturklassen ebenso wie mit Eigenbauten.

## Tests

| Datei | Was sie prüft |
|---|---|
| `src/test/java/sprout/Tests.java` | Figuren, Farben, Takt, Ereignisse, Threads |
| `src/test/java/sprout/viz/VizTests.java` | Erkennen von Datenstrukturen, Graphen, Datenbank, Netzwerk |
| `src/test/java/sprout/Ansichtsvergleich.java` | Werkzeug für Umbauten an den Ansichten (siehe CONTRIBUTING.md) |
| `src/doku/java/sprout/doku/Klassendoku.java` | erzeugt aus den Javadoc-Kommentaren die Übersicht für Lernende |
| `InputTest`, `GraphDragTest`, `ViewClickTest`, `ScaleTest` | Maus und Tastatur im echten Fenster, auch vergrößert und verkleinert; brauchen einen Bildschirm |

Die Testklassen im Standardpaket liegen in `src/test/varianten` (Eigenbauten in verschiedenen Stilen) und
`beispiele/abitur` (Nachbau der Abiturklassen).
