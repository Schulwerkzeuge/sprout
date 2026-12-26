package sprout.viz;

import sprout.Group;
import sprout.Rectangle;
import sprout.Text;
import sprout.World;

/**
 * Zeigt ein int-Feld als Balkendiagramm, z. B. um Such- und Sortierverfahren sichtbar zu machen.
 * Die Ansicht merkt sich das Feld: Nach Änderungen am Feld zeigt refresh() den neuen Stand.
 *
 * <pre>
 * int[] zahlen = {5, 2, 8, 1, 9};
 * ArrayView ansicht = new ArrayView(zahlen);
 * // ... zwei Elemente vertauschen ...
 * ansicht.refresh();
 * </pre>
 */
public class ArrayView extends Group {

    private static final String BAR = "steelblue";
    private static final String HIGHLIGHT = "orange";
    private static final String MARK = "crimson";
    /** Hervorgehobene Balken bekommen zusätzlich einen Rand, damit man sie nicht nur an der Farbe erkennt. */
    private static final String EMPHASIS_BORDER = "black";

    private static final int MAX_ELEMENTS = 200;
    /** Bis zu so vielen Elementen steht unter jedem Balken sein Wert; bei mehr wäre die Schrift zu klein. */
    private static final int MAX_LABELED_ELEMENTS = 30;
    /** So viel Platz bleibt links und rechts bzw. oben und unten zusammen frei. */
    private static final double FREE_WIDTH = 60;
    private static final double FREE_HEIGHT = 100;
    /** Anteil der Balkenbreite am Platz je Element; der Rest ist Lücke. */
    private static final double BAR_SHARE = 0.8;
    private static final double LABEL_BELOW_BASELINE = 22;
    private static final double MAX_LABEL_SIZE = 18;

    private final int[] array;
    private final Rectangle[] bars;
    private final Text[] labels;
    private final double barWidth;
    private final double maxBarHeight;
    private final double baseline;

    /** Der Konstruktor zeigt das Feld als Balkendiagramm über die ganze Breite der aktiven Welt. */
    public ArrayView(int[] array) {
        super(World.getActive().getWidth() / 2.0, World.getActive().getHeight() / 2.0);
        if (array == null) {
            throw new IllegalArgumentException("Es wurde kein Feld übergeben (null).");
        }
        if (array.length == 0 || array.length > MAX_ELEMENTS) {
            throw new IllegalArgumentException("Das Feld muss 1 bis " + MAX_ELEMENTS + " Elemente haben, hat aber "
                + array.length + ".");
        }
        this.array = array;
        double availableWidth = World.getActive().getWidth() - FREE_WIDTH;
        double availableHeight = World.getActive().getHeight() - FREE_HEIGHT;
        barWidth = availableWidth / array.length;
        maxBarHeight = availableHeight;
        baseline = availableHeight / 2; // positive Werte darüber, negative darunter
        bars = new Rectangle[array.length];
        labels = array.length <= MAX_LABELED_ELEMENTS ? new Text[array.length] : null;
        for (int i = 0; i < array.length; i++) {
            bars[i] = new Rectangle(barX(i), 0, Math.max(1, barWidth * BAR_SHARE), 1);
            add(bars[i]);
            if (labels != null) {
                labels[i] = new Text(barX(i), baseline + LABEL_BELOW_BASELINE, "");
                // Schrift wächst mit der Balkenbreite, aber nicht über MAX_LABEL_SIZE
                labels[i].setSize(Math.min(MAX_LABEL_SIZE, barWidth * 0.5 + 6));
                add(labels[i]);
            }
        }
        refresh();
    }

    /** Mitte des Balkens i, gemessen von der Mitte der Ansicht. */
    private double barX(int i) {
        return -(barWidth * array.length) / 2 + barWidth * (i + 0.5);
    }

    /** Der Auftrag zeigt den aktuellen Inhalt des Feldes an und nimmt alle Markierungen zurück. */
    public void refresh() {
        int max = 1;
        for (int value : array) {
            max = Math.max(max, Math.abs(value));
        }
        for (int i = 0; i < array.length; i++) {
            // der betragsmäßig größte Wert bekommt die volle Höhe, jeder Balken ist mindestens 1 Pixel hoch
            double height = Math.max(1, Math.abs(array[i]) * maxBarHeight / max);
            bars[i].setSize(Math.max(1, barWidth * BAR_SHARE), height);
            double y = array[i] >= 0 ? baseline - height / 2 : baseline + height / 2;
            bars[i].moveTo(barX(i), y);
            bars[i].setColor(BAR);
            bars[i].setBorderColor("none");
            if (labels != null) {
                labels[i].setText(array[i]);
            }
        }
    }

    /** Der Auftrag hebt das Element an der Stelle index hervor, z. B. das gerade betrachtete. */
    public void highlight(int index) {
        check(index);
        emphasize(index, HIGHLIGHT);
    }

    /** Der Auftrag markiert zwei Elemente, z. B. die beiden, die gerade verglichen oder vertauscht werden. */
    public void mark(int indexA, int indexB) {
        check(indexA);
        check(indexB);
        emphasize(indexA, MARK);
        emphasize(indexB, MARK);
    }

    private void emphasize(int index, String color) {
        bars[index].setColor(color);
        bars[index].setBorderColor(EMPHASIS_BORDER);
    }

    private void check(int index) {
        if (index < 0 || index >= array.length) {
            throw new IllegalArgumentException("Der Index " + index + " liegt außerhalb des Feldes. "
                + "Erlaubt sind 0 bis " + (array.length - 1) + ".");
        }
    }
}
