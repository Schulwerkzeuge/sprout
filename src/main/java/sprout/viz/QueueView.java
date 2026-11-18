package sprout.viz;

/**
 * Zeigt eine Schlange (z. B. die Abiturklasse Queue) und aktualisiert sich vor jedem Zeichnen selbst.
 * Die Schlange wird dabei nur gelesen, nie verändert; der Code, der sie benutzt, braucht keine Zeile Sprout.
 *
 * <pre>
 * QueueView ansicht = new QueueView(meineSchlange);   // z. B. in einer Vorführklasse oder in BlueJ
 * ansicht.showDetails(true);                      // Knoten und Zeiger statt nur des Inhalts
 * </pre>
 */
public class QueueView extends StructureView {

    /** Der Konstruktor zeigt die Schlange in der Mitte der aktiven Welt. */
    public QueueView(Object queue) {
        this(queue, cx(), cy());
    }

    /** Der Konstruktor zeigt die Schlange mit Mittelpunkt (x|y). */
    public QueueView(Object queue, double x, double y) {
        super(queue, x, y);
        done();
    }

    /**
     * Der Konstruktor zeigt die Schlange, die im Attribut attributName des Objekts steht, z. B.
     * {@code new QueueView(praxis, "wartende")}. Das Attribut darf privat sein und wird laufend neu gelesen.
     */
    public QueueView(Object objekt, String attributName) {
        this(objekt, attributName, cx(), cy());
    }

    /** Wie oben, mit Mittelpunkt (x|y). */
    public QueueView(Object objekt, String attributName, double x, double y) {
        super(objekt, attributName, x, y);
        done();
    }

    @Override
    String signature(Object target) {
        return StructureReader.readLinear(target).signature();
    }

    @Override
    void build(Object target, boolean nodes) {
        LinearDrawer.draw(this, StructureReader.readLinear(target), nodes, LinearDrawer.Kind.QUEUE,
            target.getClass().getSimpleName());
    }
}
