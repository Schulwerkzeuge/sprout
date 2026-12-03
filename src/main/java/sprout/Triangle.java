package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Ein gleichschenkliges Dreieck mit der Spitze nach oben. Positioniert wird es über den
 * Mittelpunkt des umgebenden Rechtecks; mit turnRight() oder rotateTo() lässt es sich in jede Richtung drehen.
 */
public class Triangle extends Shape {

    private double width;
    private double height;

    /** Der Konstruktor erzeugt ein Dreieck mit 80 × 70 Pixeln in der Mitte der Welt. */
    public Triangle() {
        this(centerX(), centerY(), 80, 70);
    }

    /** Der Konstruktor erzeugt ein Dreieck mit Mittelpunkt (x|y), Breite der Grundseite und Höhe. */
    public Triangle(double x, double y, double width, double height) {
        super(x, y, "seagreen");
        assignSize(width, height);
        ready();
    }

    /** Der Auftrag setzt Breite der Grundseite und Höhe. Beide müssen größer als 0 sein. */
    public void setSize(double width, double height) {
        assignSize(width, height);
    }

    private void assignSize(double width, double height) {
        checkPositive("Die Breite", width);
        checkPositive("Die Höhe", height);
        synchronized (World.LOCK) {
            this.width = width;
            this.height = height;
        }
    }

    /** Die Anfrage liefert die Breite der Grundseite. */
    public double getWidth() {
        synchronized (World.LOCK) {
            return width;
        }
    }

    /** Die Anfrage liefert die Höhe. */
    public double getHeight() {
        synchronized (World.LOCK) {
            return height;
        }
    }

    private double[] xs() {
        return new double[] {0, width / 2, -width / 2};
    }

    private double[] ys() {
        return new double[] {-height / 2, height / 2, height / 2};
    }

    @Override
    void paintShape(Painter painter) {
        if (Colors.isVisible(color())) {
            painter.fillPolygon(xs(), ys(), color());
        }
        if (Colors.isVisible(borderColor())) {
            painter.strokePolygon(xs(), ys(), 2, borderColor());
        }
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        out.add(Part.polygon(toWorld, xs(), ys()));
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Breite = " + Inspector.number(width) + "   Höhe = " + Inspector.number(height));
    }
}
