package sprout.viz;

/**
 * Zeigt eine Stapel (z. B. die Abiturklasse Stack) und aktualisiert sich vor jedem Zeichnen selbst.
 * Der Stapel wird dabei nur gelesen, nie verändert; der Code, der sie benutzt, braucht keine Zeile Sprout.
 *
 * <pre>
 * StackView ansicht = new StackView(meineStapel);   // z. B. in einer Vorführklasse oder in BlueJ
 * ansicht.showDetails(true);                      // Knoten und Zeiger statt nur des Inhalts
 * </pre>
 */
public class StackView extends StructureView {

    /** Der Konstruktor zeigt die Stapel in der Mitte der aktiven Welt. */
    public StackView(Object stack) {
        this(stack, cx(), cy());
    }

    /** Der Konstruktor zeigt die Stapel mit Mittelpunkt (x|y). */
    public StackView(Object stack, double x, double y) {
        super(stack, x, y);
        done();
    }

    /**
     * Der Konstruktor zeigt die Stapel, die im Attribut attributName des Objekts steht, z. B.
     * {@code new StackView(praxis, "wartende")}. Das Attribut darf privat sein und wird laufend neu gelesen.
     */
    public StackView(Object objekt, String attributName) {
        this(objekt, attributName, cx(), cy());
    }

    /** Wie oben, mit Mittelpunkt (x|y). */
    public StackView(Object objekt, String attributName, double x, double y) {
        super(objekt, attributName, x, y);
        done();
    }

    @Override
    String signature(Object target) {
        return StructureReader.readLinear(target).signature();
    }

    @Override
    void build(Object target, boolean nodes) {
        LinearDrawer.draw(this, StructureReader.readLinear(target), nodes, LinearDrawer.Kind.STACK,
            target.getClass().getSimpleName());
    }
}
