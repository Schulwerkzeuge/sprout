package sprout;

import java.util.List;
import java.util.regex.Pattern;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Ein einzeiliges Eingabefeld. Ein Klick hinein gibt ihm die Tastatur; solange es sie hat, bekommen nur
 * das Feld (und seine eigene onKey-Methode) die Tasten, der Rest des Programms sieht sie nicht.
 *
 * <p>Bedienung: Tippen (auch Umlaute), Pfeiltasten links/rechts, Pos1, Ende, Rücktaste, Entf und Einfügen mit
 * Strg+V. Wer auf die Eingabetaste reagieren möchte, überschreibt {@code onKey(String key)} in einer
 * Unterklasse und prüft {@code key.equals("enter")}.</p>
 */
public class TextField extends Shape {

    private static final double TEXT_SIZE = 16;
    private static final double PAD = 8;
    private static final double DEFAULT_HEIGHT = 34;
    private static final double BORDER_WIDTH = 1.5;
    private static final double FOCUSED_BORDER_WIDTH = 2.5;
    private static final int FOCUS_COLOR = 0xff1565c0;
    private static final int TEXT_COLOR = 0xff212121;
    /** Der Cursor blinkt: so lange sichtbar, dann ebenso lange unsichtbar. */
    private static final long CURSOR_BLINK_MILLIS = 530;
    /** Abstand des Cursors zum oberen und unteren Rand. */
    private static final double CURSOR_INSET = 7;
    /** So viele Zeichen passen höchstens hinein; was darüber hinaus getippt oder eingefügt wird, entfällt. */
    private static final int MAX_LENGTH = 500;
    /** Ganze Zahl oder Kommazahl mit Komma oder Punkt, z. B. 12, -3,5 oder .5; keine Java-Sonderformen wie 5d. */
    private static final Pattern NUMBER = Pattern.compile("[+-]?(\\d+([.,]\\d*)?|[.,]\\d+)([eE][+-]?\\d+)?");
    private StringBuilder content;
    private int cursor;
    /** Erstes sichtbares Zeichen, falls der Text breiter ist als das Feld. */
    private int scroll;
    private double width;
    private double height;
    private boolean focused;

    /** Der Konstruktor erzeugt ein leeres Eingabefeld mit Mittelpunkt (x|y) und der angegebenen Breite. */
    public TextField(double x, double y, double width) {
        super(x, y, "white");
        checkPositive("Die Breite", width);
        synchronized (World.LOCK) {
            this.width = width;
            this.height = DEFAULT_HEIGHT;
            this.content = new StringBuilder();
            setBorderColorRaw("#90A4AE");
        }
        ready();
    }

    /** Die Anfrage liefert den eingegebenen Text. */
    public String getText() {
        synchronized (World.LOCK) {
            return content.toString();
        }
    }

    /** Der Auftrag ersetzt den Text; der Cursor steht danach am Ende. */
    public void setText(String text) {
        synchronized (World.LOCK) {
            content.setLength(0);
            content.append(text == null ? "" : text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text);
            cursor = content.length();
            scroll = 0;
        }
    }

    /** Der Auftrag leert das Feld. */
    public void clear() {
        setText("");
    }

    /** Die Anfrage liefert, ob das Feld leer ist (Leerzeichen zählen nicht). */
    public boolean isEmpty() {
        return getText().isBlank();
    }

    /**
     * Die Anfrage liefert die eingegebene Zahl. Komma und Punkt sind erlaubt. Steht keine Zahl im Feld, gibt es
     * eine verständliche Fehlermeldung; vorher prüfen lässt sich das mit {@link #isNumber()}.
     */
    public double getNumber() {
        if (!isNumber()) {
            throw new IllegalStateException("Im Textfeld steht \"" + getText().trim() + "\" – das ist keine Zahl. "
                + "Mit isNumber() lässt sich das vorher prüfen.");
        }
        return Double.parseDouble(getText().trim().replace(',', '.'));
    }

    /** Die Anfrage liefert die eingegebene ganze Zahl (siehe {@link #getNumber()}). */
    public int getInt() {
        String trimmed = getText().trim();
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Im Textfeld steht \"" + trimmed + "\" – das ist keine ganze Zahl. "
                + "Mit isNumber() lässt sich vorher prüfen, ob überhaupt eine Zahl darin steht.");
        }
    }

    /** Die Anfrage liefert, ob im Feld eine Zahl steht. */
    public boolean isNumber() {
        return NUMBER.matcher(getText().trim()).matches();
    }

    /** Der Auftrag gibt dem Feld die Tastatur, z. B. damit man sofort lostippen kann. */
    public void focus() {
        synchronized (World.LOCK) {
            World world = getWorldRaw();
            if (world != null) {
                world.setFocus(this);
            }
        }
    }

    /** Die Anfrage liefert, ob das Feld gerade die Tastatur hat. Ein unsichtbares Feld hat sie nicht. */
    public boolean hasFocus() {
        synchronized (World.LOCK) {
            return focused && present();
        }
    }

    // ------------------------------------------------------------------
    // Intern: Bedienung

    void focusChanged(boolean gained) {
        focused = gained;
    }

    /** Setzt den getippten oder eingefügten Text an der Stelle des Cursors ein. */
    void typed(String text) {
        synchronized (World.LOCK) {
            int free = MAX_LENGTH - content.length();
            String fitting = text.length() > free ? text.substring(0, free) : text;
            content.insert(cursor, fitting);
            cursor += fitting.length();
        }
    }

    void keyPressed(String key) {
        synchronized (World.LOCK) {
            switch (key) {
                case "left" -> cursor = Math.max(0, cursor - 1);
                case "right" -> cursor = Math.min(content.length(), cursor + 1);
                case "home" -> cursor = 0;
                case "end" -> cursor = content.length();
                case "backspace" -> {
                    if (cursor > 0) {
                        content.deleteCharAt(cursor - 1);
                        cursor--;
                    }
                }
                case "delete" -> {
                    if (cursor < content.length()) {
                        content.deleteCharAt(cursor);
                    }
                }
                default -> {
                    // andere Tasten ändern den Text nicht
                }
            }
        }
    }

    /** Ein Klick setzt den Cursor an die nächstliegende Stelle (Weltkoordinaten; das Feld ist meist nicht gedreht). */
    void clickedAt(double worldX, double worldY) {
        synchronized (World.LOCK) {
            double local = worldX - toWorldX() + width / 2 - PAD;
            String visible = content.substring(Math.min(scroll, content.length()));
            int best = 0;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i <= visible.length(); i++) {
                double distance = Math.abs(textWidth(visible.substring(0, i)) - local);
                if (distance < bestDist) {
                    bestDist = distance;
                    best = i;
                }
            }
            cursor = Math.min(content.length(), scroll + best);
        }
    }

    private double toWorldX() {
        return toWorld().x(0, 0);
    }

    private static double textWidth(String text) {
        return text.isEmpty() ? 0 : World.backend().measureText(text, TEXT_SIZE)[0];
    }

    // ------------------------------------------------------------------
    // Zeichnen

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
        painter.strokePolygon(xs(), ys(), focused ? FOCUSED_BORDER_WIDTH : BORDER_WIDTH, focused ? FOCUS_COLOR : borderColor());
        double inner = width - 2 * PAD;
        // so weit nach rechts schieben, dass der Cursor sichtbar bleibt
        if (cursor < scroll) {
            scroll = cursor;
        }
        while (scroll < cursor && textWidth(content.substring(scroll, cursor)) > inner) {
            scroll++;
        }
        String visible = content.substring(scroll);
        while (!visible.isEmpty() && textWidth(visible) > inner) {
            visible = visible.substring(0, visible.length() - 1);
        }
        if (!visible.isEmpty()) {
            double visibleWidth = textWidth(visible);
            painter.push();
            painter.transform(-width / 2 + PAD + visibleWidth / 2, 0, 0, 1);
            painter.text(visible, TEXT_SIZE, TEXT_COLOR);
            painter.pop();
        }
        boolean cursorPhase = (System.currentTimeMillis() / CURSOR_BLINK_MILLIS) % 2 == 0;
        if (focused && cursorPhase) {
            double cursorX = -width / 2 + PAD + textWidth(content.substring(scroll, cursor));
            painter.line(cursorX, -height / 2 + CURSOR_INSET, cursorX, height / 2 - CURSOR_INSET, BORDER_WIDTH, FOCUS_COLOR);
        }
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        out.add(Part.polygon(toWorld, xs(), ys()));
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Text = \"" + content + "\"   Breite = " + Inspector.number(width) + (focused ? "   hat die Tastatur" : ""));
    }
}
