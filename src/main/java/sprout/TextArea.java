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
    private static final int MAX_LINES = 1000;
    private List<String> lines;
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
            setBorderColorRaw("#90A4AE");
        }
        ready();
    }

    /** Der Auftrag hängt eine Zeile an (enthält der Text Zeilenumbrüche, entsprechend mehrere). */
    public void append(String text) {
        synchronized (World.LOCK) {
            for (String line : String.valueOf(text).split("\n", -1)) {
                lines.add(line);
            }
            while (lines.size() > MAX_LINES) {
                lines.remove(0);
            }
        }
    }

    /** Der Auftrag ersetzt den ganzen Inhalt. */
    public void setText(String text) {
        synchronized (World.LOCK) {
            lines.clear();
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
            int cut = rest.length();
            while (cut > 1 && textWidth(rest.substring(0, cut)) > inner) {
                cut--;
            }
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
            painter.strokePolygon(xs(), ys(), 1.5, borderColor());
        }
        double inner = width - 2 * PAD;
        double lineH = TEXT_SIZE * 1.45;
        int fit = Math.max(1, (int) ((height - 2 * PAD) / lineH));
        // von unten nach oben füllen, bis der Bereich voll ist
        List<String> shown = new ArrayList<>();
        for (int i = lines.size() - 1; i >= 0 && shown.size() < fit; i--) {
            List<String> w = wrap(lines.get(i), inner);
            for (int j = w.size() - 1; j >= 0 && shown.size() < fit; j--) {
                shown.add(0, w.get(j));
            }
        }
        double top = -height / 2 + PAD + lineH / 2;
        for (int i = 0; i < shown.size(); i++) {
            String line = shown.get(i);
            if (line.isEmpty()) {
                continue;
            }
            double w = textWidth(line);
            painter.push();
            painter.transform(-width / 2 + PAD + w / 2, top + i * lineH, 0, 1);
            painter.text(line, TEXT_SIZE, 0xff212121);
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
