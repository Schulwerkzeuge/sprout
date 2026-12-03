package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Eine Strecke zwischen zwei Punkten. Ihr Mittelpunkt liegt in der Mitte der Strecke;
 * moveBy(), moveTo() und turnRight() beziehen sich wie bei allen Figuren auf diesen Mittelpunkt.
 * Die Farbe ist die Farbe der Linie.
 */
public class Line extends Shape {

    private double halfX;
    private double halfY;
    private double lineWidth = 3;

    /** Der Konstruktor erzeugt eine waagerechte Linie mit 200 Pixeln Länge in der Mitte der Welt. */
    public Line() {
        this(centerX() - 100, centerY(), centerX() + 100, centerY());
    }

    /** Der Konstruktor erzeugt eine Linie von (x1|y1) nach (x2|y2). */
    public Line(double x1, double y1, double x2, double y2) {
        super((x1 + x2) / 2, (y1 + y2) / 2, "black");
        synchronized (World.LOCK) {
            halfX = (x2 - x1) / 2;
            halfY = (y2 - y1) / 2;
        }
        ready();
    }

    /** Der Auftrag legt die Endpunkte neu fest; der Drehwinkel wird dabei auf 0 gesetzt. */
    public void setPoints(double x1, double y1, double x2, double y2) {
        synchronized (World.LOCK) {
            moveTo((x1 + x2) / 2, (y1 + y2) / 2);
            rotateTo(0);
            halfX = (x2 - x1) / 2;
            halfY = (y2 - y1) / 2;
        }
    }

    /** Der Auftrag setzt die Linienstärke in Pixeln (Standard 3). */
    public void setWidth(double width) {
        checkPositive("Die Linienstärke", width);
        synchronized (World.LOCK) {
            lineWidth = width;
        }
    }

    /** Die Anfrage liefert die Linienstärke in Pixeln. */
    public double getWidth() {
        synchronized (World.LOCK) {
            return lineWidth;
        }
    }

    /** Die Anfrage liefert die Länge der Linie. */
    public double getLength() {
        synchronized (World.LOCK) {
            return 2 * Math.hypot(halfX, halfY);
        }
    }

    /** Die Anfrage liefert die x-Koordinate des Anfangspunkts. */
    public double getX1() {
        return end(-1)[0];
    }

    /** Die Anfrage liefert die y-Koordinate des Anfangspunkts. */
    public double getY1() {
        return end(-1)[1];
    }

    /** Die Anfrage liefert die x-Koordinate des Endpunkts. */
    public double getX2() {
        return end(1)[0];
    }

    /** Die Anfrage liefert die y-Koordinate des Endpunkts. */
    public double getY2() {
        return end(1)[1];
    }

    private double[] end(int sign) {
        synchronized (World.LOCK) {
            Transform transform = Transform.of(getX(), getY(), getRotation(), 1);
            return new double[] {transform.x(sign * halfX, sign * halfY), transform.y(sign * halfX, sign * halfY)};
        }
    }

    @Override
    void paintShape(Painter painter) {
        if (Colors.isVisible(color())) {
            painter.line(-halfX, -halfY, halfX, halfY, lineWidth, color());
        }
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Länge = " + Inspector.number(2 * Math.hypot(halfX, halfY)) + "   Stärke = " + Inspector.number(lineWidth));
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        double len = Math.hypot(halfX, halfY);
        if (len == 0) {
            out.add(Part.circle(toWorld, lineWidth / 2));
            return;
        }
        // Rechteck um die Strecke mit der Linienstärke
        double nx = -halfY / len * lineWidth / 2;
        double ny = halfX / len * lineWidth / 2;
        out.add(Part.polygon(toWorld,
            new double[] {-halfX + nx, halfX + nx, halfX - nx, -halfX - nx},
            new double[] {-halfY + ny, halfY + ny, halfY - ny, -halfY - ny}));
    }
}
