package sprout.spi;

/**
 * Intern: Figuren, die vor jedem Zeichnen ihren Inhalt aktualisieren, z. B. die Ansichten von
 * Datenstrukturen in sprout.viz. refresh() wird unter der Sperre der Bibliothek aufgerufen.
 */
public interface Refreshable {

    void refresh();
}
