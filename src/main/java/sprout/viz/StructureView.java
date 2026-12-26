package sprout.viz;

import java.util.ArrayList;
import java.util.List;

import sprout.Group;
import sprout.Line;
import sprout.Mouse;
import sprout.Rectangle;
import sprout.Shape;
import sprout.Text;
import sprout.Triangle;
import sprout.World;
import sprout.spi.PointerState;
import sprout.spi.Refreshable;

/**
 * Gemeinsame Oberklasse der Ansichten für Datenstrukturen (Stapel, Schlange, Liste, Baum, Graph, Datenbank).
 *
 * <p>Eine Ansicht schaut in die Datenstruktur hinein und zeigt vor jedem Zeichnen den aktuellen Zustand. Sie
 * verändert nichts und ruft keine Methoden der Datenstruktur auf, denn manche davon (etwa toFirst() oder
 * getVertices()) würden ihren Zustand verschieben. Beschriftet werden die Inhalte mit ihrem {@code toString()},
 * bei Objekten ohne eigenes toString() über {@code getID()} bzw. {@code getName()}; Sammlungen aus
 * {@code java.util} werden über ihre öffentliche Schnittstelle gelesen. Der Code, der mit der Datenstruktur
 * arbeitet, braucht dafür keine Zeile Sprout: Die Ansicht wird von außen angeschlossen, z. B. in BlueJ oder in
 * einer eigenen Vorführklasse.</p>
 *
 * <p>Es gibt zwei Darstellungen, umzuschalten per Klick oder mit {@link #showDetails(boolean)}: den Inhalt und
 * die Einzelheiten des Aufbaus.</p>
 */
public abstract class StructureView extends Group implements Refreshable {

    static final double BOX_W = 64;
    static final double BOX_H = 34;
    static final double CELL_W = 16;

    // Farben, die alle Ansichten gemeinsam verwenden
    static final String BOX = "#e3f2fd";
    static final String BOX_BORDER = "#1565c0";
    /** Kopfzeilen von Tabellen und das Zeigerfeld eines Knotens. */
    static final String HEADER = "#bbdefb";
    static final String CURRENT = "#ffb74d";
    static final String POINTER = "#d81b60";
    /** Für Hinweise und Nebensachen; noch dunkel genug für gut lesbaren Text (Kontrast 5,4 : 1 auf Weiß). */
    static final String MUTED = "#546e7a";
    static final String TITLE_COLOR = "#263238";
    static final String LABEL_COLOR = "#0d2a4a";

    // Schriftgrößen
    static final double TITLE_SIZE = 16;
    static final double HINT_SIZE = 14;
    static final double LABEL_SIZE = 13;
    static final double NOTE_SIZE = 12;
    /** Geschätzte Breite eines Zeichens in der Schriftgröße LABEL_SIZE; daraus ergeben sich Kastenbreiten. */
    static final double CHAR_WIDTH = 7.6;

    private static final double PROBLEM_SIZE = 15;
    private static final double ARROW_HEAD = 10;
    /** Die Linie eines Pfeils endet so weit vor dem Ziel, damit sie nicht aus der Spitze herausragt. */
    private static final double ARROW_LINE_GAP = 7;
    private static final double ARROW_WIDTH = 2;
    private static final double POINTER_DOT_RADIUS = 3;

    private final Object target;
    private final java.lang.reflect.Field attribute;
    private boolean nodes;
    private String lastSignature;
    private final List<Shape> drawn = new ArrayList<>();
    /**
     * Erst wahr, wenn der Konstruktor der konkreten Ansicht fertig ist (ohne Initialisierer, damit er nicht
     * zurückgesetzt wird). Vorher könnte das Zeichnen eine halb gebaute Ansicht auffrischen.
     */
    private volatile boolean constructed;
    private long seenPresses = PointerState.presses();
    private boolean pressInside;

    StructureView(Object target, double x, double y) {
        this(target, null, x, y);
    }

    /**
     * Mit Attributname zeigt die Ansicht das Attribut eines Objekts, z. B. die Schlange "wartende" eines
     * Wartezimmers. Das Attribut darf privat sein und wird vor jedem Zeichnen neu gelesen.
     */
    StructureView(Object target, String attributeName, double x, double y) {
        super(x, y);
        if (target == null) {
            throw new IllegalArgumentException("Es wurde kein Objekt übergeben (null).");
        }
        this.target = target;
        this.attribute = attributeName == null ? null : findAttribute(target, attributeName);
    }

    private static java.lang.reflect.Field findAttribute(Object owner, String name) {
        List<String> names = new ArrayList<>();
        for (java.lang.reflect.Field f : StructureReader.fields(owner.getClass())) {
            if (f.getName().equals(name)) {
                return f;
            }
            names.add(f.getName());
        }
        throw new IllegalArgumentException("Die Klasse " + owner.getClass().getSimpleName() + " hat kein Attribut \""
            + name + "\". Vorhanden sind: " + String.join(", ", names) + ".");
    }

    private Object current() {
        return attribute == null ? target : StructureReader.get(attribute, target);
    }

    static double cx() {
        return World.getActive().getWidth() / 2.0;
    }

    static double cy() {
        return World.getActive().getHeight() / 2.0;
    }

    /**
     * Der Auftrag schaltet zwischen den Darstellungen um: false zeigt den Inhalt, true die Einzelheiten des
     * Aufbaus – bei Stapel, Schlange, Liste und Baum die Knoten und Zeiger, beim Graphen die Adjazenzmatrix,
     * bei der Datenbank die Indizes für getData()[zeile][spalte]. Ein Klick auf die Ansicht schaltet ebenfalls um.
     */
    public void showDetails(boolean nodes) {
        this.nodes = nodes;
    }

    /** Die Anfrage liefert, ob gerade die Einzelheiten gezeigt werden (siehe {@link #showDetails(boolean)}). */
    public boolean isShowingDetails() {
        return nodes;
    }

    /**
     * Ein Klick auf die Ansicht schaltet die Darstellung um – auch ohne laufenden Takt (in BlueJ der Normalfall).
     * Deshalb wird das Drücken der Maus beim Zeichnen abgefragt, mit dem Ort aus dem Mausereignis selbst.
     */
    private void pollClick() {
        long presses = PointerState.presses();
        if (presses != seenPresses) {
            seenPresses = presses;
            double[] at = PointerState.lastPress();
            pressInside = contains(at[0], at[1]);
        }
        if (pressInside && !Mouse.isPressed()) {
            pressInside = false;
            if (!clickWasDrag()) {
                nodes = !nodes;
            }
        }
    }

    /** Unterklassen, in denen man etwas ziehen kann, melden hier, dass das letzte Drücken kein Klick war. */
    boolean clickWasDrag() {
        return false;
    }

    /** Intern: wird vor jedem Zeichnen aufgerufen und baut die Ansicht neu auf, wenn sich etwas geändert hat. */
    @Override
    public void refresh() {
        if (!constructed || getWorld() == null) {
            return;
        }
        pollClick();
        Object t = current();
        String sig = (nodes ? "K" : "I") + (t == null ? "null" : System.identityHashCode(t) + signature(t));
        if (sig.equals(lastSignature)) {
            return;
        }
        lastSignature = sig;
        for (Shape s : drawn) {
            remove(s);
        }
        drawn.clear();
        if (t == null) {
            problem("Das Attribut " + attribute.getName() + " ist null.");
            return;
        }
        build(t, nodes);
    }

    /** Am Ende jedes Konstruktors der konkreten Ansichten aufrufen. */
    final void done() {
        constructed = true;
    }

    final boolean isConstructed() {
        return constructed;
    }

    abstract String signature(Object target);

    abstract void build(Object target, boolean nodes);

    // ------------------------------------------------------------------
    // Bausteine für die Unterklassen

    final <T extends Shape> T keep(T shape) {
        add(shape);
        drawn.add(shape);
        return shape;
    }

    final Rectangle box(double x, double y, double w, double h, String fill) {
        Rectangle r = keep(new Rectangle(x, y, w, h));
        r.setColor(fill);
        r.setBorderColor(BOX_BORDER);
        return r;
    }

    final Text text(double x, double y, String content, double size, String color) {
        Text t = keep(new Text(x, y, content));
        t.setSize(size);
        t.setColor(color);
        return t;
    }

    /** Ein Pfeil von (x1|y1) nach (x2|y2) mit Spitze am Ende. */
    final void arrow(double x1, double y1, double x2, double y2, String color) {
        arrow(x1, y1, x2, y2, color, ARROW_WIDTH);
    }

    final void arrow(double x1, double y1, double x2, double y2, String color, double width) {
        double length = Math.hypot(x2 - x1, y2 - y1);
        if (length < 1) {
            return;
        }
        double directionX = (x2 - x1) / length;
        double directionY = (y2 - y1) / length;
        Line line = keep(new Line(x1, y1, x2 - directionX * ARROW_LINE_GAP, y2 - directionY * ARROW_LINE_GAP));
        line.setWidth(width);
        line.setColor(color);
        Triangle head = keep(new Triangle(x2 - directionX * ARROW_HEAD / 2, y2 - directionY * ARROW_HEAD / 2,
            ARROW_HEAD, ARROW_HEAD));
        head.setColor(color);
        double upIsZeroDegrees = 90; // ein Dreieck zeigt ohne Drehung nach oben, atan2 misst von rechts
        head.rotateTo(Math.toDegrees(Math.atan2(directionY, directionX)) + upIsZeroDegrees);
    }

    /** Ein Knoten als Kasten mit Inhaltsfeld und Zeigerfeld; liefert die Mitte des Zeigerfelds. */
    final double[] node(double x, double y, String label, String fill, double contentWidth) {
        double left = x - (contentWidth + CELL_W) / 2;
        double pointerFieldX = left + contentWidth + CELL_W / 2;
        box(left + contentWidth / 2, y, contentWidth, BOX_H, fill);
        box(pointerFieldX, y, CELL_W, BOX_H, HEADER);
        text(left + contentWidth / 2, y, label, LABEL_SIZE, LABEL_COLOR);
        Shape dot = keep(new sprout.Circle(pointerFieldX, y, POINTER_DOT_RADIUS));
        dot.setColor(BOX_BORDER);
        return new double[] {pointerFieldX, y};
    }

    final void problem(String message) {
        text(0, 0, message, PROBLEM_SIZE, "crimson");
    }
}
