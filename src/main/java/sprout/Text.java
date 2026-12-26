package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Ein Text, positioniert über seinen Mittelpunkt. Die Farbe ist die Schriftfarbe.
 * Mit {@code \n} im Text beginnt eine neue Zeile; jede Zeile steht mittig.
 */
public class Text extends Shape {

    private String content;
    private double size = 24;
    private double lineHeight;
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

    /** Der Auftrag ändert den angezeigten Text in ein einzelnes Zeichen. */
    public void setText(char character) {
        setText(String.valueOf(character));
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
        String[] lines = lines();
        measuredWidth = 0;
        for (String line : lines) {
            double[] widthAndHeight = World.backend().measureText(line, size);
            measuredWidth = Math.max(measuredWidth, widthAndHeight[0]);
            lineHeight = widthAndHeight[1];
        }
        measuredHeight = lines.length * lineHeight;
    }

    private String[] lines() {
        return content.split("\\R", -1);
    }

    @Override
    void paintShape(Painter painter) {
        if (!Colors.isVisible(color())) {
            return;
        }
        String[] lines = lines();
        if (lines.length == 1 && !content.isEmpty()) {
            painter.text(content, size, color()); // der häufigste Fall, ohne Verschieben
            return;
        }
        for (int i = 0; i < lines.length; i++) {
            if (!lines[i].isEmpty()) {
                painter.push();
                painter.transform(0, (i - (lines.length - 1) / 2.0) * lineHeight, 0, 1);
                painter.text(lines[i], size, color());
                painter.pop();
            }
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
