package sprout.viz;

/**
 * Zeigt eine Liste (z. B. die Abiturklasse List) und aktualisiert sich vor jedem Zeichnen selbst.
 * Die Liste wird dabei nur gelesen, nie verändert; der Code, der sie benutzt, braucht keine Zeile Sprout.
 *
 * <pre>
 * ListView ansicht = new ListView(meineListe);   // z. B. in einer Vorführklasse oder in BlueJ
 * ansicht.showDetails(true);                      // Knoten und Zeiger statt nur des Inhalts
 * </pre>
 */
public class ListView extends StructureView {

    /** Der Konstruktor zeigt die Liste in der Mitte der aktiven Welt. */
    public ListView(Object list) {
        this(list, cx(), cy());
    }

    /** Der Konstruktor zeigt die Liste mit Mittelpunkt (x|y). */
    public ListView(Object list, double x, double y) {
        super(list, x, y);
        done();
    }

    /**
     * Der Konstruktor zeigt die Liste, die im Attribut attributName des Objekts steht, z. B.
     * {@code new ListView(praxis, "wartende")}. Das Attribut darf privat sein und wird laufend neu gelesen.
     */
    public ListView(Object objekt, String attributName) {
        this(objekt, attributName, cx(), cy());
    }

    /** Wie oben, mit Mittelpunkt (x|y). */
    public ListView(Object objekt, String attributName, double x, double y) {
        super(objekt, attributName, x, y);
        done();
    }

    @Override
    String signature(Object target) {
        return StructureReader.readLinear(target).signature();
    }

    @Override
    void build(Object target, boolean nodes) {
        LinearDrawer.draw(this, StructureReader.readLinear(target), nodes, LinearDrawer.Kind.LIST,
            target.getClass().getSimpleName());
    }
}
