package sprout;

import java.util.ArrayList;
import java.util.List;

import sprout.Geometry.Part;
import sprout.Geometry.Transform;
import sprout.spi.Painter;

/**
 * Ein mehrzeiliger Ausgabebereich, z. B. für die Nachrichten eines Chats. Lange Zeilen werden umbrochen;
 * passt nicht alles hinein, sind die neuesten Zeilen zu sehen.
 */
public class TextArea extends Shape {

    private static final double TEXT_SIZE = 14;
    private static final double PAD = 8;
    private static final double BORDER_WIDTH = 1.5;
    private static final int TEXT_COLOR = 0xff212121;
    private static final double LINE_HEIGHT = TEXT_SIZE * 1.45;
    private static final int MAX_LINES = 1000;
    private List<String> lines;
    /** Zu jeder Zeile ihre umbrochene Fassung oder null; Umbrechen ist zu langsam, um es in jedem Bild zu tun. */
    private List<List<String>> wrapped;
    private double width;
    private double height;

    /** Der Konstruktor erzeugt einen leeren Ausgabebereich mit Mittelpunkt (x|y), Breite und Höhe. */
    public TextArea(double x, double y, double width, double height) {
        super(x, y, "white");
        checkPositive("Die Breite", width);
        checkPositive("Die Höhe", height);
        synchronized (World.LOCK) {
            this.width = width;
            this.height = height;
            this.lines = new ArrayList<>();
            this.wrapped = new ArrayList<>();
            setBorderColorRaw("#90A4AE");
        }
        ready();
    }

    /** Der Auftrag hängt eine Zeile an (enthält der Text Zeilenumbrüche, entsprechend mehrere). */
    public void append(String text) {
        synchronized (World.LOCK) {
            for (String line : String.valueOf(text).split("\\R", -1)) {
                lines.add(line);
                wrapped.add(null);
            }
            while (lines.size() > MAX_LINES) {
                lines.remove(0);
                wrapped.remove(0);
            }
        }
    }

    /** Der Auftrag ersetzt den ganzen Inhalt. */
    public void setText(String text) {
        synchronized (World.LOCK) {
            lines.clear();
            wrapped.clear();
            if (text != null && !text.isEmpty()) {
                append(text);
            }
        }
    }

    /** Die Anfrage liefert den ganzen Inhalt, Zeilen durch Zeilenumbrüche getrennt. */
    public String getText() {
        synchronized (World.LOCK) {
            return String.join("\n", lines);
        }
    }

    /** Der Auftrag leert den Bereich. */
    public void clear() {
        setText("");
    }

    /** Die Anfrage liefert die Anzahl der Zeilen (ohne Umbrüche durch die Breite). */
    public int getLineCount() {
        synchronized (World.LOCK) {
            return lines.size();
        }
    }

    private static double textWidth(String text) {
        return text.isEmpty() ? 0 : World.backend().measureText(text, TEXT_SIZE)[0];
    }

    /** Bricht eine Zeile an Leerzeichen (notfalls mitten im Wort) so um, dass sie in die Breite passt. */
    private List<String> wrap(String line, double inner) {
        List<String> out = new ArrayList<>();
        String rest = line;
        while (textWidth(rest) > inner && rest.length() > 1) {
            int cut = fittingLength(rest, inner);
            int space = rest.lastIndexOf(' ', cut);
            if (space > 0) {
                cut = space;
            }
            out.add(rest.substring(0, cut));
            rest = rest.substring(cut).stripLeading();
        }
        out.add(rest);
        return out;
    }

    /** Wie viele Zeichen vom Anfang des Textes in die Breite passen (mindestens 1), durch Halbieren gesucht. */
    private static int fittingLength(String text, double inner) {
        int fits = 1;
        int tooLong = text.length() + 1;
        while (tooLong - fits > 1) {
            int middle = (fits + tooLong) / 2;
            if (textWidth(text.substring(0, middle)) <= inner) {
                fits = middle;
            } else {
                tooLong = middle;
            }
        }
        return fits;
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
            painter.strokePolygon(xs(), ys(), BORDER_WIDTH, borderColor());
        }
        double inner = width - 2 * PAD;
        int fit = Math.max(1, (int) ((height - 2 * PAD) / LINE_HEIGHT));
        // von unten nach oben füllen, bis der Bereich voll ist
        List<String> shown = new ArrayList<>();
        for (int i = lines.size() - 1; i >= 0 && shown.size() < fit; i--) {
            if (wrapped.get(i) == null) {
                wrapped.set(i, wrap(lines.get(i), inner));
            }
            List<String> parts = wrapped.get(i);
            for (int j = parts.size() - 1; j >= 0 && shown.size() < fit; j--) {
                shown.add(0, parts.get(j));
            }
        }
        double top = -height / 2 + PAD + LINE_HEIGHT / 2;
        for (int i = 0; i < shown.size(); i++) {
            String line = shown.get(i);
            if (line.isEmpty()) {
                continue;
            }
            double lineWidth = textWidth(line);
            painter.push();
            painter.transform(-width / 2 + PAD + lineWidth / 2, top + i * LINE_HEIGHT, 0, 1);
            painter.text(line, TEXT_SIZE, TEXT_COLOR);
            painter.pop();
        }
    }

    @Override
    void addOutline(Transform toWorld, List<Part> out) {
        out.add(Part.polygon(toWorld, xs(), ys()));
    }

    @Override
    void describeSize(List<String> lines) {
        lines.add("Zeilen = " + this.lines.size() + "   Breite = " + Inspector.number(width) + "   Höhe = " + Inspector.number(height));
    }
}
