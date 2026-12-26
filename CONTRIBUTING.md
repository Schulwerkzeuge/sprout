# Mitmachen

Sprout soll von mehreren Lehrkräften getragen werden. Jede Rückmeldung hilft: ein Fehler, eine
unverständliche Meldung, ein Beispiel, das im Unterricht nicht funktioniert hat.

## Fehler melden und Ideen vorschlagen

Am einfachsten über ein Issue. Hilfreich sind:

- was genau gemacht wurde (Klasse, Methode, Eingaben),
- was passiert ist, am besten mit dem vollständigen Fehlertext aus dem BlueJ-Terminal,
- Betriebssystem, BlueJ- und Java-Version (in BlueJ unter Hilfe → Über BlueJ).

## Bauen und prüfen

Gebraucht wird nur ein JDK ab Version 17.

```
./gradlew check        Tests und Abgleich der doppelt vorhandenen Beispielklassen
./gradlew fensterTests Tests mit echtem Fenster, Maus und Tastatur
./gradlew schulpaket   build/distributions/sprout-schulpaket.zip
./gradlew javadoc      Javadoc mit allen Einzelheiten
./gradlew klassendoku  Übersicht für Lernende im Stil der Abiturklassen (aus denselben Kommentaren)
```

Wie der Code aufgebaut ist und wo man mit dem Lesen anfängt, steht in [ARCHITEKTUR.md](ARCHITEKTUR.md).

## Grundsätze für die Schnittstelle der Lernenden

- **Englische Bezeichner**, wie in den Abiturklassen; Parameter ohne `p`-Präfix.
- **Deutsche Kommentare und Meldungen.** Eine Fehlermeldung sagt, was falsch ist und was man stattdessen
  schreiben kann, z. B. „Die Farbe "rot" ist unbekannt. Meintest du "red"?“.
- **Ohne Lambdas und Generics benutzbar.** Was Lernende schreiben, soll mit dem Stoff der EF auskommen.
- **Alle Figuren haben dieselben Aufträge.** Eine neue Methode gehört in `Shape`, nicht in eine einzelne Figur.
- **Nichts Unnötiges im BlueJ-Menü.** Was nur die Welt aufruft, ist `protected`.
- **Die Ansichten lesen nur Attribute** und rufen keine Methoden der Datenstruktur auf.

## Grundsätze für den Code

Der Code soll für stärkere Lernende der Q-Phase lesbar sein.

- Eine Methode tut eine Sache und passt auf einen Bildschirm; über 50 Zeilen ist ein Anlass zum Zerlegen.
- Zahlen im Code haben einen Namen (`ROW_HEIGHT` statt `30`). Ausnahmen: 0, 1, 2 und Hälften.
- Namen sind ausgeschrieben; Ein-Buchstaben-Namen nur für Zähler und Koordinaten (`i`, `x`, `y`).
- Kommentare erklären, **warum** etwas so ist, nicht was die Zeile tut.
- Keine Abhängigkeiten außer dem JDK.

## Umbauten an den Ansichten

Wer an `sprout.viz` etwas umbaut, ohne das Aussehen ändern zu wollen, kann das prüfen:

```
./gradlew ansichtenZeichnen -Pziel=build/vorher      vor dem Umbau
./gradlew ansichtenZeichnen -Pziel=build/nachher     nach dem Umbau
./gradlew ansichtenVergleichen -Pa=build/vorher -Pb=build/nachher
```

Verglichen werden 56 Bilder pixelgenau und die Beschreibung aller gezeichneten Figuren. Beide Läufe auf
demselben Rechner machen, weil sich Schriften zwischen Rechnern unterscheiden.

## Doppelte Beispielklassen

Einige Klassen liegen zweimal vor: in `beispiele/` und in den BlueJ-Projekten `bluej-projekt/` und
`bluej-abitur/`. Das Original ist die Datei in `beispiele/`. Wer sie ändert, kopiert sie in das
BlueJ-Projekt; `./gradlew check` schlägt fehl, solange die Kopien abweichen.

## Lizenz

Beiträge stehen wie das ganze Projekt unter der Apache-Lizenz 2.0 (siehe [LICENSE](LICENSE)).
