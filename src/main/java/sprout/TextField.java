package sprout;

import java.util.List;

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
    private static final int MAX = 500;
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
            this.height = 34;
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
            content.append(text == null ? "" : text.length() > MAX ? text.substring(0, MAX) : text);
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
        String t = getText().trim();
        try {
            return Double.parseDouble(t.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Im Textfeld steht \"" + t + "\" – das ist keine Zahl. "
                + "Mit isNumber() lässt sich das vorher prüfen.");
        }
    }

    /** Die Anfrage liefert die eingegebene ganze Zahl (siehe {@link #getNumber()}). */
    public int getInt() {
        String t = getText().trim();
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Im Textfeld steht \"" + t + "\" – das ist keine ganze Zahl. "
                + "Mit isNumber() lässt sich vorher prüfen, ob überhaupt eine Zahl darin steht.");
        }
    }

    /** Die Anfrage liefert, ob im Feld eine Zahl steht. */
    public boolean isNumber() {
        try {
            Double.parseDouble(getText().trim().replace(',', '.'));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Der Auftrag gibt dem Feld die Tastatur, z. B. damit man sofort lostippen kann. */
    public void focus() {
        synchronized (World.LOCK) {
            World w = getWorldRaw();
            if (w != null) {
                w.setFocus(this);
            }
        }
    }

    /** Die Anfrage liefert, ob das Feld gerade die Tastatur hat. */
    public boolean hasFocus() {
        synchronized (World.LOCK) {
            return focused;
        }
    }

    // ------------------------------------------------------------------
    // Intern: Bedienung

    void focusChanged(boolean on) {
        focused = on;
    }

    void typed(char c) {
        synchronized (World.LOCK) {
            if (content.length() < MAX) {
                content.insert(cursor, c);
                cursor++;
            }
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
    void clickedAt(double wx, double wy) {
        synchronized (World.LOCK) {
            double local = wx - toWorldX() + width / 2 - PAD;
            String visible = content.substring(Math.min(scroll, content.length()));
            int best = 0;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i <= visible.length(); i++) {
                double d = Math.abs(textWidth(visible.substring(0, i)) - local);
                if (d < bestDist) {
                    bestDist = d;
                    best = i;
                }
            }
            cursor = Math.min(content.length(), scroll + best);
        }
    }

    private double toWorldX() {
        return toWorld().x(0, 0);
    }

    private static double textWidth(String s) {
        return s.isEmpty() ? 0 : World.backend().measureText(s, TEXT_SIZE)[0];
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
    void paintShape(Painter p) {
        if ((color() >>> 24) != 0) {
            p.fillPolygon(xs(), ys(), color());
        }
        p.strokePolygon(xs(), ys(), focused ? 2.5 : 1.5, focused ? 0xff1565c0 : borderColor());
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
            double w = textWidth(visible);
            p.push();
            p.transform(-width / 2 + PAD + w / 2, 0, 0, 1);
            p.text(visible, TEXT_SIZE, 0xff212121);
            p.pop();
        }
        if (focused && (System.currentTimeMillis() / 530) % 2 == 0) {
            double cx = -width / 2 + PAD + textWidth(content.substring(scroll, cursor));
            p.line(cx, -height / 2 + 7, cx, height / 2 - 7, 1.5, 0xff1565c0);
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
