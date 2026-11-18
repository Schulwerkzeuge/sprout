package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/** Ein Kreis, positioniert über seinen Mittelpunkt. */
public class Circle extends Shape {

    private double radius;

    /** Der Konstruktor erzeugt einen Kreis mit Radius 40 in der Mitte der Welt. */
    public Circle() {
        this(centerX(), centerY(), 40);
    }

    /** Der Konstruktor erzeugt einen Kreis mit Mittelpunkt (x|y) und dem angegebenen Radius. */
    public Circle(double x, double y, double radius) {
        super(x, y, "royalblue");
        assignRadius(radius);
        ready();
    }

    /** Der Auftrag setzt den Radius. Er muss größer als 0 sein. */
    public void setRadius(double radius) {
        assignRadius(radius);
    }

    private void assignRadius(double radius) {
        checkPositive("Der Radius", radius);
        synchronized (World.LOCK) {
            this.radius = radius;
        }
    }

    /** Die Anfrage liefert den Radius. */
    public double getRadius() {
        synchronized (World.LOCK) {
            return radius;
        }
    }

    @Override
    void paintShape(Painter p) {
        if ((color() >>> 24) != 0) {
            p.fillEllipse(radius, radius, color());
        }
        if ((borderColor() >>> 24) != 0) {
            p.strokeEllipse(radius, radius, 2, borderColor());
        }
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        out.add(Part.circle(toWorld, radius));
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Radius = " + Inspector.number(radius));
    }
}
