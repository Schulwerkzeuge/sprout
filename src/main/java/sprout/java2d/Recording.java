package sprout.java2d;

import java.util.Arrays;

import sprout.spi.ImageHandle;
import sprout.spi.Painter;
import sprout.spi.Scene;

/**
 * Die Zeichenbefehle eines Bildes, aufgezeichnet statt sofort gezeichnet.
 *
 * <p>Wozu: Das Aufzeichnen ist billig, das eigentliche Zeichnen (Kantenglättung) teuer. Das Fenster zeichnet
 * deshalb in jedem Takt nur auf und vergleicht mit dem letzten Bild. Sind die Befehle gleich, sieht auch das
 * Bild gleich aus, und das Zeichnen entfällt. Ein ruhendes Bild wie in Stufe 1 kostet so fast keine Rechenzeit
 * mehr. Außerdem ist die Sperre der Welt nur während des Aufzeichnens belegt, nicht während des Zeichnens.</p>
 *
 * <p>Gespeichert wird in drei wachsenden Feldern: die Art jedes Befehls, seine Zahlen und seine Objekte
 * (Texte, Bilder). So entstehen beim Aufzeichnen kaum neue Objekte, und der Vergleich ist schnell.</p>
 */
final class Recording implements Painter {

    // Arten der Befehle; die Zahlen dahinter stehen der Reihe nach in numbers
    private static final int PUSH = 0;
    private static final int POP = 1;
    private static final int TRANSFORM = 2;      // x, y, Drehung, Maßstab
    private static final int FILL_ELLIPSE = 3;   // Radius x, Radius y, Farbe
    private static final int STROKE_ELLIPSE = 4; // Radius x, Radius y, Linienbreite, Farbe
    private static final int FILL_POLYGON = 5;   // Farbe, Eckenzahl n, n x-Werte, n y-Werte
    private static final int STROKE_POLYGON = 6; // Linienbreite, Farbe, Eckenzahl n, n x-Werte, n y-Werte
    private static final int LINE = 7;           // x1, y1, x2, y2, Linienbreite, Farbe
    private static final int TEXT = 8;           // Größe, Farbe; der Text steht in objects
    private static final int IMAGE = 9;          // das Bild steht in objects

    private static final int INITIAL_CAPACITY = 256;
    /** So viele Zahlen gehören zu einem LINE-Befehl. */
    private static final int NUMBERS_PER_LINE = 6;

    private int background;
    private int[] ops = new int[INITIAL_CAPACITY];
    private int opCount;
    private double[] numbers = new double[INITIAL_CAPACITY * 4];
    private int numberCount;
    private Object[] objects = new Object[INITIAL_CAPACITY / 4];
    private int objectCount;
    /** Die ersten Befehle sind die Linien der Stifte (nur LINE); so viele sind es. */
    private int traceLines;

    /** Zeichnet die Szene auf; die Sperre der Welt ist nur währenddessen belegt. */
    void record(Scene scene) {
        opCount = 0;
        numberCount = 0;
        Arrays.fill(objects, 0, objectCount, null); // alte Texte und Bilder nicht festhalten
        objectCount = 0;
        traceLines = 0;
        synchronized (scene.lock()) {
            background = scene.background();
            scene.paint(this);
        }
    }

    int background() {
        return background;
    }

    /** Ob beide Aufzeichnungen genau dasselbe Bild ergeben. */
    boolean sameAs(Recording other) {
        return other != null
            && background == other.background
            && Arrays.equals(ops, 0, opCount, other.ops, 0, other.opCount)
            && Arrays.equals(numbers, 0, numberCount, other.numbers, 0, other.numberCount)
            && Arrays.equals(objects, 0, objectCount, other.objects, 0, other.objectCount);
    }

    /** Führt die aufgezeichneten Befehle der Reihe nach aus. */
    void replay(Painter target) {
        replay(target, 0, opCount);
    }

    /** Wie replay, aber ohne die Linien der Stifte (siehe {@link TraceLayer}). */
    void replayWithoutTrace(Painter target) {
        replay(target, traceLines, opCount);
    }

    /** Zeichnet nur die Linien der Stifte, ab der Linie mit der Nummer firstLine. */
    void replayTrace(Painter target, int firstLine) {
        replay(target, firstLine, traceLines);
    }

    /** Führt die Befehle first bis vor end aus; first darf höchstens traceLines sein. */
    private void replay(Painter target, int first, int end) {
        int number = first * NUMBERS_PER_LINE; // bis dahin gibt es nur Linien
        int object = 0;
        for (int i = first; i < end; i++) {
            switch (ops[i]) {
                case PUSH -> target.push();
                case POP -> target.pop();
                case TRANSFORM -> {
                    target.transform(numbers[number], numbers[number + 1], numbers[number + 2], numbers[number + 3]);
                    number += 4;
                }
                case FILL_ELLIPSE -> {
                    target.fillEllipse(numbers[number], numbers[number + 1], (int) numbers[number + 2]);
                    number += 3;
                }
                case STROKE_ELLIPSE -> {
                    target.strokeEllipse(numbers[number], numbers[number + 1], numbers[number + 2], (int) numbers[number + 3]);
                    number += 4;
                }
                case FILL_POLYGON -> {
                    int argb = (int) numbers[number];
                    int corners = (int) numbers[number + 1];
                    number += 2;
                    target.fillPolygon(copy(number, corners), copy(number + corners, corners), argb);
                    number += 2 * corners;
                }
                case STROKE_POLYGON -> {
                    double width = numbers[number];
                    int argb = (int) numbers[number + 1];
                    int corners = (int) numbers[number + 2];
                    number += 3;
                    target.strokePolygon(copy(number, corners), copy(number + corners, corners), width, argb);
                    number += 2 * corners;
                }
                case LINE -> {
                    target.line(numbers[number], numbers[number + 1], numbers[number + 2], numbers[number + 3],
                        numbers[number + 4], (int) numbers[number + 5]);
                    number += NUMBERS_PER_LINE;
                }
                case TEXT -> {
                    target.text((String) objects[object++], numbers[number], (int) numbers[number + 1]);
                    number += 2;
                }
                case IMAGE -> target.image((ImageHandle) objects[object++]);
                default -> throw new IllegalStateException("unbekannter Zeichenbefehl " + ops[i]);
            }
        }
    }

    int traceLines() {
        return traceLines;
    }

    /** Ob die Spur mit den ersten count Linien aus lines beginnt. */
    boolean traceBeginsWith(double[] lines, int count) {
        int length = count * NUMBERS_PER_LINE;
        return count <= traceLines && Arrays.equals(numbers, 0, length, lines, 0, length);
    }

    /** Ergänzt target, das schon known Linien enthält, um die übrigen Linien der Spur (bei Bedarf in einem neuen Feld). */
    double[] copyTrace(double[] target, int known) {
        int from = known * NUMBERS_PER_LINE;
        int length = traceLines * NUMBERS_PER_LINE;
        double[] result = target.length >= length ? target : Arrays.copyOf(target, Math.max(length, 2 * target.length));
        System.arraycopy(numbers, from, result, from, length - from);
        return result;
    }

    private double[] copy(int from, int length) {
        return Arrays.copyOfRange(numbers, from, from + length);
    }

    // ------------------------------------------------------------------ Aufzeichnen

    @Override
    public void push() {
        op(PUSH);
    }

    @Override
    public void pop() {
        op(POP);
    }

    @Override
    public void transform(double x, double y, double rotationDegrees, double scale) {
        op(TRANSFORM);
        add(x, y, rotationDegrees, scale);
    }

    @Override
    public void fillEllipse(double radiusX, double radiusY, int argb) {
        op(FILL_ELLIPSE);
        add(radiusX, radiusY, argb);
    }

    @Override
    public void strokeEllipse(double radiusX, double radiusY, double width, int argb) {
        op(STROKE_ELLIPSE);
        add(radiusX, radiusY, width, argb);
    }

    @Override
    public void fillPolygon(double[] xs, double[] ys, int argb) {
        op(FILL_POLYGON);
        add(argb, xs.length);
        add(xs);
        add(ys);
    }

    @Override
    public void strokePolygon(double[] xs, double[] ys, double width, int argb) {
        op(STROKE_POLYGON);
        add(width, argb, xs.length);
        add(xs);
        add(ys);
    }

    @Override
    public void line(double x1, double y1, double x2, double y2, double width, int argb) {
        op(LINE);
        add(x1, y1, x2, y2, width, argb);
    }

    @Override
    public void traceEnd() {
        traceLines = opCount;
    }

    @Override
    public void text(String text, double size, int argb) {
        op(TEXT);
        add(size, argb);
        object(text);
    }

    @Override
    public void image(ImageHandle image) {
        op(IMAGE);
        object(image);
    }

    private void op(int op) {
        if (opCount == ops.length) {
            ops = Arrays.copyOf(ops, ops.length * 2);
        }
        ops[opCount++] = op;
    }

    /** Hängt Zahlen an; Farben (int) passen ohne Verlust in ein double. */
    private void add(double... values) {
        if (numberCount + values.length > numbers.length) {
            numbers = Arrays.copyOf(numbers, Math.max(numbers.length * 2, numberCount + values.length));
        }
        System.arraycopy(values, 0, numbers, numberCount, values.length);
        numberCount += values.length;
    }

    private void object(Object value) {
        if (objectCount == objects.length) {
            objects = Arrays.copyOf(objects, objects.length * 2);
        }
        objects[objectCount++] = value;
    }
}
