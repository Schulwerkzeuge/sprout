package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/** Ein Rechteck, positioniert über seinen Mittelpunkt. */
public class Rectangle extends Shape {

    private double width;
    private double height;

    /** Der Konstruktor erzeugt ein Rechteck mit 100 × 60 Pixeln in der Mitte der Welt. */
    public Rectangle() {
        this(centerX(), centerY(), 100, 60);
    }

    /** Der Konstruktor erzeugt ein Rechteck mit Mittelpunkt (x|y), Breite und Höhe. */
    public Rectangle(double x, double y, double width, double height) {
        super(x, y, "orange");
        assignSize(width, height);
        ready();
    }

    /** Der Auftrag setzt Breite und Höhe. Beide müssen größer als 0 sein. */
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

    /** Die Anfrage liefert die Breite. */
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
        return new double[] {-width / 2, width / 2, width / 2, -width / 2};
    }

    private double[] ys() {
        return new double[] {-height / 2, -height / 2, height / 2, height / 2};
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
