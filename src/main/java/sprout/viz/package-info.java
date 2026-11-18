/**
 * Ansichten, die Datenstrukturen sichtbar machen, ohne dass der Code der Lernenden davon etwas weiß.
 *
 * <p>Jede Ansicht bekommt ein Objekt (oder ein Objekt und den Namen eines Attributs) und liest vor jedem
 * Bild dessen Attribute. Methoden der Datenstruktur werden nicht aufgerufen, damit ein laufender
 * Algorithmus nicht gestört wird – {@code getVertices()} der Abiturklasse Graph verschiebt zum Beispiel das
 * aktuelle Element. Erkannt wird der Aufbau, nicht der Name; deshalb funktionieren die Ansichten mit den
 * Abiturklassen ebenso wie mit Eigenbauten.</p>
 *
 * <p>Aufbau: {@link sprout.viz.StructureView} ist die gemeinsame Oberklasse. Die Klassen ...Reader lesen
 * eine Struktur in ein einfaches Zwischenergebnis, die Ansichten zeichnen daraus gewöhnliche Figuren.
 * {@link sprout.viz.NetworkView} ist anders gebaut: Sie liest keine Objekte, sondern hört zwischen
 * Clients und Server mit.</p>
 */
package sprout.viz;
