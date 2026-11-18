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
        if (array.length == 0 || array.length > 200) {
            throw new IllegalArgumentException("Das Feld muss 1 bis 200 Elemente haben, hat aber " + array.length + ".");
        }
        this.array = array;
        double w = World.getActive().getWidth() - 60;
        double h = World.getActive().getHeight() - 100;
        barWidth = w / array.length;
        maxBarHeight = h;
        baseline = h / 2;
        bars = new Rectangle[array.length];
        labels = array.length <= 30 ? new Text[array.length] : null;
        for (int i = 0; i < array.length; i++) {
            bars[i] = new Rectangle(barX(i), 0, Math.max(1, barWidth * 0.8), 1);
            add(bars[i]);
            if (labels != null) {
                labels[i] = new Text(barX(i), baseline + 22, "");
                labels[i].setSize(Math.min(18, barWidth * 0.5 + 6));
                add(labels[i]);
            }
        }
        refresh();
    }

    private double barX(int i) {
        return -(barWidth * array.length) / 2 + barWidth * (i + 0.5);
    }

    /** Der Auftrag zeigt den aktuellen Inhalt des Feldes an und nimmt alle Markierungen zurück. */
    public void refresh() {
        int max = 1;
        for (int v : array) {
            max = Math.max(max, Math.abs(v));
        }
        for (int i = 0; i < array.length; i++) {
            double h = Math.max(1, Math.abs(array[i]) * maxBarHeight / max);
            bars[i].setSize(Math.max(1, barWidth * 0.8), h);
            double y = array[i] >= 0 ? baseline - h / 2 : baseline + h / 2;
            bars[i].moveTo(barX(i), y);
            bars[i].setColor(BAR);
            if (labels != null) {
                labels[i].setText(array[i]);
            }
        }
    }

    /** Der Auftrag hebt das Element an der Stelle index hervor, z. B. das gerade betrachtete. */
    public void highlight(int index) {
        check(index);
        bars[index].setColor(HIGHLIGHT);
    }

    /** Der Auftrag markiert zwei Elemente, z. B. die beiden, die gerade verglichen oder vertauscht werden. */
    public void mark(int indexA, int indexB) {
        check(indexA);
        check(indexB);
        bars[indexA].setColor(MARK);
        bars[indexB].setColor(MARK);
    }

    private void check(int index) {
        if (index < 0 || index >= array.length) {
            throw new IllegalArgumentException("Der Index " + index + " liegt außerhalb des Feldes. "
                + "Erlaubt sind 0 bis " + (array.length - 1) + ".");
        }
    }
}
