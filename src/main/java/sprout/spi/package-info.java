/**
 * Intern: die Schnittstelle zwischen Sprout und einer Zeichentechnik.
 *
 * <p>Sprout zeichnet nie direkt, sondern über {@link sprout.spi.Painter}, das nur einfache Datentypen
 * kennt (Zahlen, Zeichenketten, ARGB-Farben). Eine neue Zeichentechnik – etwa für den Browser – setzt
 * {@link sprout.spi.Backend} um; an den Klassen für Lernende ändert sich dann nichts. Dieses Paket gehört
 * nicht zur Schnittstelle für Lernende und kann sich ändern.</p>
 */
package sprout.spi;
