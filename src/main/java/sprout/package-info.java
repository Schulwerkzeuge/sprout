/**
 * Figuren, Welt und Eingabe: alles, womit Lernende in Stufe 1 und 2 arbeiten.
 *
 * <p>Einstieg: {@link sprout.Circle}, {@link sprout.Rectangle} und die anderen Figuren lassen sich sofort
 * erzeugen; die {@link sprout.World} öffnet sich dabei von selbst. Alle Figuren erben von
 * {@link sprout.Shape} und haben deshalb dieselben Aufträge (moveBy, setColor, touches …). Eigene Klassen
 * erben von einer Figur oder einer {@link sprout.Group} und überschreiben {@code update()},
 * {@code onClick()} oder {@code onKey(String)}.</p>
 *
 * <p>Koordinaten sind Pixel, der Ursprung liegt oben links, y zeigt nach unten.</p>
 */
package sprout;
