package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/** Ein Text, positioniert über seinen Mittelpunkt. Die Farbe ist die Schriftfarbe. */
public class Text extends Shape {

    private String content;
    private double size = 24;
    private double measuredWidth;
    private double measuredHeight;

    /** Der Konstruktor erzeugt den Text "Hallo" in der Mitte der Welt. */
    public Text() {
        this(centerX(), centerY(), "Hallo");
    }

    /** Der Konstruktor erzeugt einen Text mit Mittelpunkt (x|y). */
    public Text(double x, double y, String content) {
        super(x, y, "black");
        assignText(content);
        ready();
    }

    /** Der Auftrag ändert den angezeigten Text. */
    public void setText(String content) {
        assignText(content);
    }

    private void assignText(String content) {
        String safeContent = content == null ? "" : content;
        synchronized (World.LOCK) {
            this.content = safeContent;
            measure();
        }
    }

    /** Der Auftrag ändert den angezeigten Text in eine Zahl. */
    public void setText(int number) {
        setText(String.valueOf(number));
    }

    /** Die Anfrage liefert den angezeigten Text. */
    public String getText() {
        synchronized (World.LOCK) {
            return content;
        }
    }

    /** Der Auftrag setzt die Schriftgröße in Pixeln (Standard 24). */
    public void setSize(double size) {
        checkPositive("Die Schriftgröße", size);
        synchronized (World.LOCK) {
            this.size = size;
            measure();
        }
    }

    /** Die Anfrage liefert die Schriftgröße in Pixeln. */
    public double getSize() {
        synchronized (World.LOCK) {
            return size;
        }
    }

    private void measure() {
        double[] wh = World.backend().measureText(content, size);
        measuredWidth = wh[0];
        measuredHeight = wh[1];
    }

    @Override
    void paintShape(Painter painter) {
        if (Colors.isVisible(color()) && !content.isEmpty()) {
            painter.text(content, size, color());
        }
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Text = \"" + content + "\"   Größe = " + Inspector.number(size));
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        double halfWidth = Math.max(1, measuredWidth) / 2;
        double halfHeight = Math.max(1, measuredHeight) / 2;
        out.add(Part.polygon(toWorld, new double[] {-halfWidth, halfWidth, halfWidth, -halfWidth}, new double[] {-halfHeight, -halfHeight, halfHeight, halfHeight}));
    }
}
