package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Ein Stift ist eine Figur, die beim Bewegen eine Spur zeichnet. Zu sehen ist seine Spitze, ein kleiner Pfeil.
 * Er startet in der Mitte der Welt und schaut nach rechts. Wie jede Figur bewegt er sich mit forward(),
 * turnLeft() und turnRight(); zusätzlich kann er angehoben (up) und abgesetzt (down) werden.
 *
 * <p>Alle Methoden der Figuren wirken auf die Spitze: setColor() färbt Spitze und neue Linien,
 * scale() vergrößert Spitze und Linienstärke, touches() prüft, ob die Spitze etwas berührt.
 * Die gezeichneten Linien selbst sind keine Figuren: Sie lassen sich nicht bewegen und berühren nichts.</p>
 */
public class Pen extends Shape {

    private static final double[] TIP_X = {12, -8, -4, -8};
    private static final double[] TIP_Y = {0, -8, 0, 8};

    private boolean down = true;
    private double width = 2;

    /** Der Konstruktor erzeugt einen Stift in der Mitte der Welt, der nach rechts schaut. */
    public Pen() {
        this(centerX(), centerY());
    }

    /** Der Konstruktor erzeugt einen Stift an der Stelle (x|y), der nach rechts schaut. */
    public Pen(double x, double y) {
        super(x, y, "black");
        synchronized (World.LOCK) {
            setBorderColorRaw("white");
        }
        ready();
    }

    /** Der Auftrag hebt den Stift an: Bewegungen zeichnen nun nicht mehr. */
    public void up() {
        synchronized (World.LOCK) {
            down = false;
        }
    }

    /** Der Auftrag setzt den Stift ab: Bewegungen zeichnen wieder. */
    public void down() {
        synchronized (World.LOCK) {
            down = true;
        }
    }

    /** Die Anfrage liefert, ob der Stift abgesetzt ist und zeichnet. */
    public boolean isDown() {
        synchronized (World.LOCK) {
            return down;
        }
    }

    /** Der Auftrag setzt die Stärke der folgenden Linien in Pixeln (Standard 2). */
    public void setWidth(double width) {
        checkPositive("Die Linienstärke", width);
        synchronized (World.LOCK) {
            this.width = width;
        }
    }

    /** Die Anfrage liefert die Linienstärke in Pixeln (ohne Vergrößerung durch scale). */
    public double getWidth() {
        synchronized (World.LOCK) {
            return width;
        }
    }

    @Override
    void moved(double oldX, double oldY) {
        World world = getWorldRaw();
        if (!down || world == null) {
            return;
        }
        Transform transform = parent() == null ? Transform.IDENTITY : parent().toWorld();
        world.addTrace(transform.x(oldX, oldY), transform.y(oldX, oldY), transform.x(xRaw(), yRaw()), transform.y(xRaw(), yRaw()),
            width * scaleRaw() * transform.scale(), color());
    }

    @Override
    void paintShape(Painter painter) {
        painter.fillPolygon(TIP_X, TIP_Y, color());
        if (Colors.isVisible(borderColor())) {
            painter.strokePolygon(TIP_X, TIP_Y, 1.5, borderColor());
        }
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        out.add(Part.polygon(toWorld, TIP_X, TIP_Y));
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("abgesetzt = " + (down ? "ja" : "nein") + "   Linienstärke = " + Inspector.number(width));
    }
}
