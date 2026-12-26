# Sprout

Eine didaktische Java-Bibliothek für den Informatikunterricht in der Sekundarstufe II (NRW),
von den ersten Objekten in der EF bis zu den Abiturklassen in der Q-Phase.

**Stand:** Version 0.3, erste Erprobung im Unterricht. Was sich geändert hat, steht in [CHANGELOG.md](CHANGELOG.md). Fertig sind Stufe 1 und 2 (Objekte benutzen,
eigene Klassen, Takt, Ereignisse, Bedienelemente) und die Ansichten für die Abiturklassen der Q-Phase
(Stapel, Schlange, Liste, Binärbaum, Graph, Datenbank, Netzwerk). 3D folgt.

**Herunterladen:** Das Schulpaket mit zwei fertigen BlueJ-Projekten liegt bei jeder Version unter
„Releases“. Ordner ins Home-Verzeichnis kopieren, in BlueJ öffnen, `Start` → `systempruefung()`.

## Schnellstart mit Java 25

```java
import sprout.*;

void main() {
    Circle ball = new Circle(50, 100, 20);
    Rectangle wand = new Rectangle(300, 100, 20, 200);
    ball.setColor("red");
    while (!ball.touches(wand)) {
        ball.moveBy(10, 0);
        World.pause(50);
    }
    ball.setColor("blue");
}
```

Speichern als `ErsteSchritte.java`, dann im selben Ordner wie `sprout.jar`:

```
java -cp sprout.jar ErsteSchritte.java
```

Die Bibliothek selbst läuft ab Java 17 (BlueJ ab Version 5.1 bringt es mit); die Beispiele nutzen die kompakte Schreibweise
`void main()` aus Java 25.

## Mit BlueJ

Das Schulpaket (unter „Releases“ oder mit `./gradlew schulpaket`) enthält zwei fertige BlueJ-Projekte;
die Bibliothek liegt dort jeweils in `+libs/` und wird automatisch eingebunden. Im Quelltext liegen
dieselben Projekte in `bluej-projekt/` und `bluej-abitur/`, aber ohne die gebaute Bibliothek.

Rechtsklick auf `Start` und eine der Methoden wählen, oder im
Direkteingabe-Fenster (Code Pad) z. B. `import sprout.*;` und `Circle c = new Circle();` eingeben, dann
`c` (ohne Semikolon) eingeben und das kleine Objektsymbol auf die Objektleiste ziehen. Ohne Direkteingabe
geht es über Werkzeuge → Klasse aus Bibliothek verwenden mit dem vollständigen Namen, z. B. `sprout.Circle`
(Enter drücken, dann den Konstruktor wählen). Für eigene Projekte `sprout.jar` in einen Unterordner `+libs`
legen.

Im Rechtsklick-Menü stehen nur Aufträge, die man selbst aufrufen soll: `update()`, `onClick()` und
`onKey()` sind in `Shape` `protected`, weil die Welt sie aufruft. Eigene Klassen überschreiben sie mit
`public void update()` usw.; dann erscheinen sie im Menü der eigenen Klasse. Farben stehen im Inspektor als
Text, so wie sie angegeben wurden (`color = "orange"`, nach `setColor(255, 140, 0)` `"rgb(255, 140, 0)"`).

### Neue Sprout-Fassung ins eigene Projekt holen

Die Bibliothek steckt in jedem Projekt als Datei `+libs/sprout.jar`. Für eine neue Fassung:

1. BlueJ schließen (BlueJ lädt `+libs` nur beim Start).
2. Die neue `sprout.jar` aus dem Schulpaket über die alte kopieren, in jedem Projekt, das sie nutzt.
3. BlueJ öffnen, links auf „Übersetzen“ klicken, dann `Start` → `systempruefung()`.
   Im Fenster steht die Fassung, z. B. „Java 25 · Sprout 0.3.0 läuft“.

Eigene Klassen und Projekte bleiben dabei unverändert. Was sich zwischen den Fassungen geändert hat,
steht in [CHANGELOG.md](CHANGELOG.md); alte Programme funktionieren mit
jeder neuen Fassung. Einzige Ausnahme: Seit 0.3.0 hält ein Programm mit einer Erklärung an, wenn es eine Figur
nach `NaN` oder „unendlich“ bewegt; bisher verschwand sie nur.

## Die Klassen

| Stufe | Klassen |
|---|---|
| 1 – Objekte benutzen | `Pen`, `Circle`, `Rectangle`, `Triangle`, `Line`, `Text`, `Picture`, `World.pause()`, `Keyboard`, `Mouse` |
| 2 – eigene Klassen | `World` (eigene Größe, `start()`, `stop()`, `setSpeed()`), `update()`, `onClick()` und `onKey(key)` in jeder Figur, `Group`, Bedienelemente `Button`, `TextField`, `TextArea`, `sprout.viz.ArrayView` |

Alle Figuren haben dieselben Methoden: `moveBy`, `moveTo`, `forward`, `turnLeft`, `turnRight`,
`rotateTo`, `setColor`, `setBorderColor`, `setVisible`, `scale`, `getX`, `getY`, `getRotation`,
`isVisible`, `getWorld`, `touches`, `contains`, `update`, `onClick`, `onKey`, `remove`.
Die vollständige Beschreibung steht in `doku/index.html`.

Der Stift ist selbst eine Figur: Er bewegt sich wie jede Figur mit `forward`, `turnLeft` und
`turnRight` und zieht dabei eine Spur (`up()`, `down()`, `setWidth()`). Umgekehrt können sich
alle Figuren in ihre Blickrichtung bewegen; die Blickrichtung ist der Drehwinkel.

## Ereignisse

Klicks und Tasten meldet die Welt immer, auch ohne `start()` – in BlueJ läuft meist kein Takt.

- **Klick:** geht an die innerste Figur unter der Maus, die `onClick()` überschreibt; tut sie das nicht,
  an ihre Gruppe usw. Eine Ampel aus drei einfachen Kreisen bekommt den Klick also als Ganzes, ein eigener
  Knopf in einer Gruppe seinen eigenen.
- **Taste:** geht mit `onKey(key)` an alle Figuren – außer ein Textfeld hat die Tastatur, dann nur an das
  Textfeld (und seine eigene `onKey`-Methode); auch `Keyboard.isPressed()` sieht die Taste dann nicht.
- **Angehalten:** Hält man den Takt mit der Bedienleiste an, warten auch Klicks und Tasten bis „Weiter“
  oder „Einzelschritt“. `stop()` im Programm hält nur den Takt an; Klicks werden weiter gemeldet, etwa für
  einen Knopf „Neues Spiel“.
- Code der Lernenden läuft nie gleichzeitig in zwei Threads: Ereignisse und `update()` wechseln sich ab.
  `World.pause()` ist in `update()`, `onClick()` und `onKey()` nicht erlaubt.

## Bedienelemente

`Button`, `TextField` (einzeilig) und `TextArea` (mehrzeilige Ausgabe) sind gewöhnliche Figuren: Sie
lassen sich verschieben, in Gruppen stecken und im Inspektor ansehen. Was ein Knopf tut, legt eine eigene
Unterklasse mit `onClick()` fest:

```java
class RechneKnopf extends Button {
    ...
    public void onClick() {
        ausgabe.setText(eingabe.getNumber() * 9 / 5 + 32 + " °F");
    }
}
```

Alternativ bearbeitet eine Gruppe die Klicks ihrer Knöpfe selbst und prüft mit
`senden.contains(Mouse.getX(), Mouse.getY())`, welcher gemeint war (siehe `beispiele/abitur/ChatFenster.java`).
Das Textfeld kann Tippen (auch Umlaute), Pfeiltasten, Pos1, Ende, Rücktaste, Entf und Einfügen mit Strg+V;
`getText()`, `getNumber()` (Komma oder Punkt), `getInt()`, `isNumber()`, `setText()`, `clear()`, `focus()`.
Bewusst nicht: Markieren, Rückgängig, Bildschirmleser. Ein Klick hinein gibt dem Feld die Tastatur, ein Klick
daneben nimmt sie ihm wieder.

## Bedienleiste und Inspektor

Unter jeder Welt liegt eine Leiste: **Anhalten/Weiter** und **Einzelschritt** steuern den Takt,
**Zeitlupe** verlangsamt ihn, der **Inspektor** blendet die Umrisse aller Figuren ein und zeigt
nach einem Klick auf eine Figur ihre Klasse, Lage und alle eigenen Attribute – auch während das
Programm läuft. Rechts stehen die Größe der Welt und die Lage der Maus in der Welt, z. B. „Maus (312|145)“,
so wie `Mouse.getX()` und `Mouse.getY()` sie liefern; damit lassen sich Koordinaten für das eigene
Programm einfach ablesen. Mit `-Dsprout.tools=false` lässt sich die Leiste ausblenden.

Die Knöpfe gehen auch über die Tastatur: **F5** Anhalten/Weiter, **F6** Einzelschritt, **F7** Zeitlupe,
**F8** Inspektor. Die Funktionstasten kommen nie bei `onKey` oder `Keyboard` an; Programme der Lernenden
merken davon also nichts. (Mit Tab erreicht man die Knöpfe nicht, weil die Welt Tab als Taste meldet.)

Das Fenster lässt sich beliebig groß ziehen und unter Windows neben BlueJ kacheln. Die Welt wird dann
passend vergrößert oder verkleinert, ohne verzerrt zu werden; die Leiste zeigt den Maßstab, z. B.
„Welt 1200 × 720 · 85 %“. Für das Programm ändert sich nichts: Koordinaten, `Mouse.getX()` und Klicks
beziehen sich immer auf die Welt. Ist die Welt größer als der Bildschirm, startet das Fenster verkleinert.

Feste Regeln: Koordinaten in Pixeln, Ursprung oben links, y nach unten. Figuren werden über
ihren Mittelpunkt positioniert und erscheinen automatisch in der aktiven Welt. Positive Winkel
drehen im Uhrzeigersinn. Farben als englische Namen (`"red"`), Hexwerte (`"#FF8800"`) oder drei
Zahlen; bei deutschen Namen oder Tippfehlern schlägt die Fehlermeldung den richtigen Namen vor.

## Datenstrukturen sichtbar machen (Q-Phase)

`sprout.viz` zeigt Stapel, Schlangen, Listen, Binärbäume und Graphen live an: `StackView`, `QueueView`,
`ListView`, `TreeView`, `GraphView`. Die Ansichten schauen in die Datenstruktur hinein, ohne sie zu verändern –
der Code der Lernenden bleibt im Abiturstil und braucht keine Zeile Sprout. Angeschlossen wird von
außen, in BlueJ per Objektleiste oder in einer Vorführklasse:

```java
new QueueView(praxis, "wartende");   // zeigt das (private) Attribut wartende des Objekts praxis
new ListView(meineListe).showDetails(true);   // Knoten und Zeiger statt nur des Inhalts
```

Die Erkennung arbeitet nach der Struktur, nicht nach Namen: Sie liest die Abiturklassen aus NRW,
Eigenbauten mit deutschen Namen, Listen mit Abschlussknoten (Kompositum) und Suchbäume mit
Wurzel und Knoten; `java.util`-Sammlungen werden über ihre öffentliche Schnittstelle gelesen.
Getestet mit den Originalklassen des Ministeriums (Paket vom 11.03.2020), einschließlich
`BinarySearchTree`. Objekte ohne eigenes `toString()` (z. B. `Vertex`) werden über `getID()` bzw.
`getName()` beschriftet. Grenze: Lokale Variablen innerhalb einer Methode sind von außen nicht
erreichbar – beobachten lassen sich Datenstrukturen in Attributen.

### Graphen (LK)

`GraphView` zeigt Knoten, Kanten, Gewichte und Markierungen (orange). Erkannt werden die Abiturklasse
`Graph` (Knoten- und Kantenliste), eine Adjazenzmatrix (`int[][]`, `double[][]` oder `boolean[][]`,
Namen aus einem Feld oder einer Liste, Markierung aus einem `boolean[]`), Nachbarlisten in den Knoten
und eine `Map` von Knoten auf Nachbarn. Unsymmetrische Verbindungen werden als gerichtete Kanten mit
Pfeil gezeigt. Die Methoden des Graphen ruft die Ansicht nie auf – `getVertices()` würde z. B. das
aktuelle Element der inneren Liste verschieben und einen laufenden Algorithmus stören.

```java
GraphView ansicht = new GraphView(nrw, "netz");   // das private Attribut netz
ansicht.place("Köln", 120, 300);                  // Lage vorgeben, z. B. passend zu einer Karte
ansicht.showDetails(true);                          // Adjazenzmatrix statt Zeichnung
```

Die Knoten ordnen sich selbst an (Federmodell). Neu angeordnet wird nur, wenn Knoten oder Kanten
dazukommen oder wegfallen; ändern sich nur Markierungen, etwa während einer Tiefensuche, bleibt das Bild
ruhig. Mit der Maus verschobene oder mit `place()` gesetzte Knoten bleiben liegen, `arrange()` ordnet
neu an. Ein Klick schaltet zwischen Zeichnung und Adjazenzmatrix um; die Überschrift der Matrix sagt,
ob der Graph so gespeichert ist oder ob sie aus der Kantenliste berechnet wurde.

Grenze: Sichtbar ist, was in Attributen steht – Markierungen und Gewichte. Welcher Knoten gerade
bearbeitet wird oder was in einer lokalen Schlange liegt, sieht die Ansicht nicht.

### Schritt für Schritt mit dem BlueJ-Debugger

BlueJ hält an Haltepunkten und beim schrittweisen Ausführen nur den Thread des Programms an, nicht die
ganze Java-Maschine. Die Ansichten zeichnen deshalb weiter: Setzt man in BlueJ einen Haltepunkt in die
Tiefensuche (z. B. hinter `setMark(true)`) und klickt jeweils „Fortsetzen“, färbt sich bei jedem Halt
ein weiterer Knoten. Die lokalen Variablen zeigt dabei BlueJ selbst im Debugger-Fenster an – Graph und
Variablen ergänzen sich. Dasselbe gilt in Stufe 2 für `update()`: Jedes `moveBy` ist beim Durchschreiten
sofort im Fenster zu sehen. Die Aufruffolge im Debugger bleibt kurz, z. B.
`Ball.update ← World.deliver ← World.step ← World$Ticker.run` oder `Ampel.onClick ← World.deliver ←
World$EventThread.run`. (Haltepunkte am 02.11.2026 in BlueJ unter Windows 11 mit Java 21 geprüft; die
kurze Aufruffolge ist bisher nur automatisch getestet, nicht in BlueJ selbst.)

### Datenbanken

`DatabaseView` zeigt das aktuelle Abfrageergebnis eines `DatabaseConnector` als Tabelle mit Spaltennamen
und -typen, darunter die Fehlermeldung (`getErrorMessage()`), falls es eine gibt. In der zweiten
Darstellung stehen die Indizes an Zeilen und Spalten, dazu ein Beispiel wie
`getData()[1][2] liefert "Otfried Preußler"`. Den SQL-Befehl selbst speichert der `DatabaseConnector`
nicht; die Ansicht kann ihn deshalb nicht zeigen.

```java
new DatabaseView(mediathek, "db");   // das private Attribut db
```

Für SQLite braucht Java den Treiber `sqlite-jdbc-….jar` (https://github.com/xerial/sqlite-jdbc), in BlueJ
im Ordner `+libs`. Hinweis zu den Originalklassen: `DatabaseConnector` (mit `import java.sql.*`) und die
Netzklasse `Connection` lassen sich nicht im selben Projekt übersetzen, weil die Abiturklasse `Connection`
dort `java.sql.Connection` verdeckt. Abhilfe: getrennte Projekte oder in `DatabaseConnector` zusätzlich
`import java.sql.Connection;`.

### Netzwerke (LK)

`NetworkView` ist ein Mithörer zwischen Clients und Server. Er lauscht auf einem eigenen Port, reicht jede
Zeile unverändert weiter und zeichnet ein Ablaufdiagramm. Am Programm ändert sich nur die Portnummer, mit
der sich die Clients verbinden:

```java
ChatServer server = new ChatServer(5000);
NetworkView mithoerer = new NetworkView(5001, 5000);    // lauscht auf 5001, reicht an 5000 weiter
ChatClient ada = new ChatClient("localhost", 5001);     // 5001 statt 5000
```

Weil nur mitgehört wird, funktioniert das mit den Netzklassen aus NRW ebenso wie mit Eigenbauten, anderen
Sprachen oder `telnet`. Über jedem Client steht, unter welchem Port ihn der Server sieht (so heißt er in
`processMessage(ip, port, …)`). Mit `setHolding(true)` warten Nachrichten, bis man auf ihren Pfeil klickt
(oder `release(n)` aufruft); so lässt sich die Reihenfolge vertauschen und zeigen, was ein Protokoll dann
tut. Das Diagramm zeigt die Nachrichten in der Reihenfolge ihrer Zustellung.

Wie jeder Server nimmt der Mithörer Verbindungen aus dem ganzen Netz an, nicht nur vom eigenen Rechner. So
können sich im Unterricht auch Clients auf anderen Schülerrechnern verbinden. Umgekehrt heißt das: Wer im
Schulnetz die Portnummer kennt, kann mitmachen, und alles läuft unverschlüsselt. Also keine echten
Passwörter oder persönlichen Daten durch Übungsprotokolle schicken.

### Beispiele im Abiturstil

`beispiele/abitur/` und das BlueJ-Projekt `bluej-abitur/` enthalten Lösungsklassen im
Abiturstil (Browser mit Stapel, Wartezimmer mit Schlange, Playlist mit Liste, Zahlenbaum,
Streckennetz mit Graph und Tiefensuche, Mediathek mit Datenbank `mediathek.db`, ChatServer und
ChatClient mit kleinem Protokoll) und vier Vorführklassen. Die Abiturklassen dort sind ein Nachbau der
dokumentierten Schnittstelle; im Unterricht durch die Originalklassen des Ministeriums ersetzen.

## Beispiele

| Datei | Zeigt |
|---|---|
| `beispiele/stufe1/ErsteSchritte.java` | Schleife mit `touches` und `World.pause` |
| `beispiele/stufe1/Stift.java` | Stift: Quadrat und Blüte, Farben aus Zahlen |
| `beispiele/stufe1/Fangen.java` | Spiel mit den Pfeiltasten |
| `beispiele/stufe2/Kreuzung.java` | Ampel erst mit drei Kreisen (Assoziation), dann als `Group` mit `onClick()` (Vererbung, Ereignis) |
| `beispiele/stufe2/Verkehr.java` | Stau aus dem Nichts: Autos auf einer Ringstraße mit `update()` und `onKey()` |
| `beispiele/stufe2/Baelle.java` | `Ball extends Circle` mit `update()` zum Aufwärmen |
| `beispiele/stufe2/Winterlandschaft.java` | Schneemann mit drei Kreisen und als `Group` (weiteres Beispiel) |
| `beispiele/stufe2/Sortieren.java` | Bubblesort mit `ArrayView` |
| `beispiele/stufe2/Umrechner.java` | Bedienelemente: eigener Knopf mit `onClick()`, Textfeld, Zahl lesen |
| `beispiele/abitur/VorfuehrungChatFenster.java` | Chat-Oberfläche als Gruppe; `ChatClient` bleibt unverändert |

Start z. B. mit `java -cp sprout.jar beispiele/stufe2/Verkehr.java` (ab Java 25; Java findet
`Auto.java` und `Ringstrasse.java` im selben Ordner selbst).

## Bauen und testen

```
./gradlew check jar javadoc
./gradlew klassendoku         build/klassendoku/Sprout-Klassen.html (Übersicht für Lernende)
./gradlew schulpaket          build/distributions/sprout-schulpaket.zip
```

Die Tests laufen ohne Fenster und brauchen keine weiteren Bibliotheken. Dazu kommen Tests mit echtem Fenster:
Tastatur und Maus, Klicks im vergrößerten und verkleinerten Fenster, Fensterwechsel bei gedrückter Taste, Verschieben
von Knoten und Umschalten der Ansichten. Sie übernehmen kurz Maus und Tastatur und starten mit
`./gradlew fensterTests`, ohne Bildschirm mit `xvfb-run -a -s "-screen 0 1024x768x24" ./gradlew fensterTests`.

## Aufbau

Lernende sehen nur die Pakete `sprout` und `sprout.viz`; gezeichnet wird über eine interne Schnittstelle,
damit Sprout später auch im Browser zeichnen kann. Wie Threads, Sperren und Ansichten zusammenspielen und
in welcher Reihenfolge man den Quelltext am besten liest, steht in [ARCHITEKTUR.md](ARCHITEKTUR.md).

## Mitmachen

Rückmeldungen, Fehlerberichte und Beispiele aus dem Unterricht sind willkommen; wie das geht und welche
Grundsätze für den Code gelten, steht in [CONTRIBUTING.md](CONTRIBUTING.md).

## Lizenz

Apache-Lizenz 2.0, siehe [LICENSE](LICENSE) und [NOTICE](NOTICE). Die Abiturklassen in `beispiele/abitur`
sind ein eigener Nachbau der dokumentierten Schnittstellen; im Unterricht bitte die Originalklassen des
Schulministeriums NRW verwenden.

Entstanden mit KI-Unterstützung.
