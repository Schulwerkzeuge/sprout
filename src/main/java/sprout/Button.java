package sprout;

import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Ein Knopf mit Beschriftung. Was beim Klicken passiert, legt eine eigene Unterklasse fest, indem sie
 * {@code onClick()} überschreibt – wie bei jeder anderen Figur:
 *
 * <pre>
 * class SendenKnopf extends Button {
 *     SendenKnopf() { super(400, 300, "Senden"); }
 *     public void onClick() { ... }
 * }
 * </pre>
 *
 * Liegt der Knopf in einer Gruppe, die selbst onClick() überschreibt, kann auch die Gruppe den Klick
 * bearbeiten und mit {@code knopf.contains(Mouse.getX(), Mouse.getY())} prüfen, welcher Knopf gemeint war.
 * Klicks werden auch ohne laufenden Takt gemeldet.
 */
public class Button extends Shape {

    private static final double TEXT_SIZE = 15;
    private static final double MIN_WIDTH = 90;
    /** Platz links und rechts neben der Beschriftung zusammen. */
    private static final double TEXT_PADDING = 32;
    private static final double DEFAULT_HEIGHT = 36;
    private static final double BORDER_WIDTH = 1.5;
    private static final double PRESSED_BORDER_WIDTH = 2.5;
    private static final int TEXT_COLOR = 0xff263238;
    private static final int DISABLED_TEXT_COLOR = 0xff9e9e9e;
    /** Gedrückt wird der Knopf um diesen Faktor dunkler. */
    private static final double PRESSED_BRIGHTNESS = 0.8;
    private String text;
    private double width;
    private double height;
    private boolean enabled;

    /** Der Konstruktor erzeugt einen Knopf mit Mittelpunkt (x|y); die Breite richtet sich nach der Beschriftung. */
    public Button(double x, double y, String text) {
        this(x, y, Math.max(MIN_WIDTH, measure(text) + TEXT_PADDING), DEFAULT_HEIGHT, text);
    }

    /** Der Konstruktor erzeugt einen Knopf mit Mittelpunkt (x|y), Breite, Höhe und Beschriftung. */
    public Button(double x, double y, double width, double height, String text) {
        super(x, y, "#eceff1");
        checkPositive("Die Breite", width);
        checkPositive("Die Höhe", height);
        synchronized (World.LOCK) {
            this.width = width;
            this.height = height;
            this.text = text == null ? "" : text;
            this.enabled = true;
            setBorderColorRaw("#78909C");
        }
        ready();
    }

    private static double measure(String text) {
        return World.backend().measureText(text == null ? "" : text, TEXT_SIZE)[0];
    }

    /** Der Auftrag setzt die Beschriftung. */
    public void setText(String text) {
        synchronized (World.LOCK) {
            this.text = text == null ? "" : text;
        }
    }

    /** Die Anfrage liefert die Beschriftung. */
    public String getText() {
        synchronized (World.LOCK) {
            return text;
        }
    }

    /** Der Auftrag schaltet den Knopf ein (true) oder aus (false). Ein ausgeschalteter Knopf ist grau und meldet keine Klicks. */
    public void setEnabled(boolean enabled) {
        synchronized (World.LOCK) {
            this.enabled = enabled;
        }
    }

    /** Die Anfrage liefert, ob der Knopf eingeschaltet ist. */
    public boolean isEnabled() {
        synchronized (World.LOCK) {
            return enabled;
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
        boolean pressed = enabled && Mouse.isPressed() && contains(Mouse.getX(), Mouse.getY());
        int fill = color();
        if (pressed) {
            fill = darker(fill);
        }
        if (Colors.isVisible(fill)) {
            painter.fillPolygon(xs(), ys(), fill);
        }
        if (Colors.isVisible(borderColor())) {
            painter.strokePolygon(xs(), ys(), pressed ? PRESSED_BORDER_WIDTH : BORDER_WIDTH, borderColor());
        }
        painter.text(text, TEXT_SIZE, enabled ? TEXT_COLOR : DISABLED_TEXT_COLOR);
    }

    /** Dieselbe Farbe etwas dunkler: Rot, Grün und Blau (je 8 Bit) werden verkleinert, Alpha bleibt. */
    private static int darker(int argb) {
        int red = (int) (((argb >> 16) & 0xff) * PRESSED_BRIGHTNESS);
        int green = (int) (((argb >> 8) & 0xff) * PRESSED_BRIGHTNESS);
        int blue = (int) ((argb & 0xff) * PRESSED_BRIGHTNESS);
        return (argb & Colors.OPAQUE) | (red << 16) | (green << 8) | blue;
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        out.add(Part.polygon(toWorld, xs(), ys()));
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Text = \"" + text + "\"   Breite = " + Inspector.number(width) + "   Höhe = "
            + Inspector.number(height) + (enabled ? "" : "   ausgeschaltet"));
    }
}
