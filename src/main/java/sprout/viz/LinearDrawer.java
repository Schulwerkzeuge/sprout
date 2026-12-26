package sprout.viz;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import sprout.World;

/**
 * Zeichnet Stapel, Schlangen und Listen in eine Ansicht. Intern.
 *
 * <p>Ablauf: Zuerst wird ausgemessen, wie viele Elemente in eine Zeile passen ({@link #measure()}), dann
 * bekommt jedes sichtbare Element seinen Platz ({@link #placeElements()}), danach wird gezeichnet: Titel,
 * Elemente und zum Schluss die Beschriftungen (top(), front(), aktuelles Element bzw. die Zeiger).</p>
 */
final class LinearDrawer {

    enum Kind { STACK, QUEUE, LIST }

    /** Breiter wird ein Kasten nicht; längere Inhalte ragen nicht hinaus, sie wurden vorher gekürzt. */
    private static final double MAX_BOX_WIDTH = 150;
    private static final double BOX_PADDING = 16;
    /** Abstand zwischen zwei Elementen: mit Zeigern braucht der Pfeil Platz. */
    private static final double GAP_WITH_POINTERS = 34;
    private static final double GAP_PLAIN = 6;
    private static final double ROW_HEIGHT_WITH_POINTERS = 92;
    private static final double ROW_HEIGHT_PLAIN = 70;
    /** So viel Platz bleibt links und rechts in der Welt zusammen frei. */
    private static final double SIDE_MARGIN = 100;
    private static final int MAX_STACK_ELEMENTS = 12;
    private static final int MAX_ROWS = 4;
    private static final double TITLE_ABOVE_WITH_POINTERS = 62;
    private static final double TITLE_ABOVE_PLAIN = 44;
    /** Abstand einer Beschriftung (z. B. „front()“) vom Kasten und Länge ihres kleinen Pfeils. */
    private static final double MARKER_TEXT_DISTANCE = 26;
    private static final double MARKER_ARROW_START = 16;
    private static final double MARKER_ARROW_END = 2;
    private static final double POINTER_TEXT_DISTANCE = 30;
    private static final double POINTER_ARROW_START = 20;
    /** Zeilenumbruch in der Knotendarstellung: Der Pfeil landet etwas rechts der linken Kastenkante. */
    private static final double WRAP_ARROW_INSET = 8;
    private static final double END_MARK_BELOW = 14;
    private static final double END_MARK_RIGHT = 16;
    /** Halbe geschätzte Zeichenbreite in Schriftgröße NOTE_SIZE, um den Text „null“ rechts anzusetzen. */
    private static final double END_MARK_HALF_CHAR = 3.5;
    private static final double OVERFLOW_HINT_BELOW = 48;
    /** Rückgabewerte von currentIndex. */
    static final int NO_ACCESS = -1;
    static final int UNKNOWN = -2;

    private final StructureView view;
    private final StructureReader.Linear reading;
    private final Kind kind;
    private final boolean vertical;
    private final boolean showsPointers;
    private final int elementCount;

    private double contentWidth;
    private double elementWidth;
    private double gap;
    private double rowHeight;
    private int elementsPerRow;
    private int visibleCount;
    private double totalHeight;
    private double[] centerX;
    private double[] centerY;

    private LinearDrawer(StructureView view, StructureReader.Linear reading, boolean nodes, Kind kind) {
        this.view = view;
        this.reading = reading;
        this.kind = kind;
        this.vertical = kind == Kind.STACK;
        this.showsPointers = nodes && !reading.javaCollection;
        this.elementCount = reading.nodes.size();
    }

    static void draw(StructureView view, StructureReader.Linear reading, boolean nodes, Kind kind, String typeName) {
        if (reading.problem != null) {
            view.problem(reading.problem);
            return;
        }
        LinearDrawer drawer = new LinearDrawer(view, reading, nodes, kind);
        drawer.measure();
        drawer.placeElements();
        drawer.drawTitle(typeName);
        int current = kind == Kind.LIST ? currentIndex(reading) : UNKNOWN;
        drawer.drawElements(current);
        drawer.drawOverflowHint();
        if (drawer.showsPointers) {
            drawer.drawPointers();
        } else {
            drawer.drawInterfaceMarkers(current);
        }
    }

    /** Legt Kastenbreite, Abstände und die Zahl der sichtbaren Elemente fest. */
    private void measure() {
        int longestLabel = 0;
        for (String label : reading.labels) {
            longestLabel = Math.max(longestLabel, label.length());
        }
        contentWidth = Math.max(StructureView.BOX_W,
            Math.min(MAX_BOX_WIDTH, longestLabel * StructureView.CHAR_WIDTH + BOX_PADDING));
        elementWidth = showsPointers ? contentWidth + StructureView.CELL_W : contentWidth;
        gap = showsPointers ? GAP_WITH_POINTERS : GAP_PLAIN;
        rowHeight = showsPointers ? ROW_HEIGHT_WITH_POINTERS : ROW_HEIGHT_PLAIN;
        double availableWidth = World.getActive().getWidth() - SIDE_MARGIN;
        elementsPerRow = vertical ? 1 : Math.max(1, (int) ((availableWidth + gap) / (elementWidth + gap)));
        visibleCount = Math.min(elementCount, vertical ? MAX_STACK_ELEMENTS : elementsPerRow * MAX_ROWS);
    }

    /** Berechnet die Mittelpunkte der sichtbaren Elemente: der Stapel untereinander, sonst zeilenweise. */
    private void placeElements() {
        int rows = vertical ? visibleCount : Math.max(1, (visibleCount + elementsPerRow - 1) / elementsPerRow);
        int columns = vertical ? 1 : Math.min(elementsPerRow, Math.max(1, visibleCount));
        double totalWidth = columns * elementWidth + (columns - 1) * gap;
        totalHeight = vertical
            ? visibleCount * StructureView.BOX_H + Math.max(0, visibleCount - 1) * gap
            : rows * rowHeight;
        centerX = new double[visibleCount];
        centerY = new double[visibleCount];
        for (int i = 0; i < visibleCount; i++) {
            int column = vertical ? 0 : i % elementsPerRow;
            int row = vertical ? i : i / elementsPerRow;
            centerX[i] = -totalWidth / 2 + elementWidth / 2 + column * (elementWidth + gap);
            centerY[i] = vertical
                ? -totalHeight / 2 + StructureView.BOX_H / 2 + row * (StructureView.BOX_H + gap)
                : -totalHeight / 2 + rowHeight / 2 + row * rowHeight;
        }
    }

    private void drawTitle(String typeName) {
        String count = elementCount == 0 ? "leer" : elementCount + (elementCount == 1 ? " Element" : " Elemente");
        String title = typeName + " · " + count + (reading.truncated ? " (gekürzt)" : "");
        double above = showsPointers ? TITLE_ABOVE_WITH_POINTERS : TITLE_ABOVE_PLAIN;
        view.text(0, -totalHeight / 2 - above, title, StructureView.TITLE_SIZE, StructureView.TITLE_COLOR);
        if (elementCount == 0) {
            view.text(0, 0, "isEmpty() liefert true", StructureView.HINT_SIZE, StructureView.MUTED);
        }
    }

    private void drawElements(int current) {
        for (int i = 0; i < visibleCount; i++) {
            String fill = i == current ? StructureView.CURRENT : StructureView.BOX;
            String label = reading.labels.get(i);
            if (showsPointers) {
                double pointerFieldX = view.node(centerX[i], centerY[i], label, fill, contentWidth)[0];
                if (i + 1 < visibleCount) {
                    drawLinkToNext(i, pointerFieldX);
                } else if (i == elementCount - 1) {
                    drawEndMark(i, pointerFieldX);
                }
            } else {
                view.box(centerX[i], centerY[i], elementWidth, StructureView.BOX_H, fill);
                view.text(centerX[i], centerY[i], label, StructureView.LABEL_SIZE, StructureView.LABEL_COLOR);
            }
        }
    }

    /** Der Pfeil vom Zeigerfeld des Knotens i zum nächsten Knoten. */
    private void drawLinkToNext(int i, double pointerFieldX) {
        double halfBox = StructureView.BOX_H / 2;
        double nextX = centerX[i + 1];
        double nextY = centerY[i + 1];
        boolean sameRow = Math.abs(nextY - centerY[i]) < 1;
        if (vertical) {
            view.arrow(pointerFieldX, centerY[i] + halfBox,
                nextX + elementWidth / 2 - StructureView.CELL_W / 2, nextY - halfBox, StructureView.BOX_BORDER);
        } else if (sameRow) {
            view.arrow(pointerFieldX, centerY[i], nextX - elementWidth / 2, nextY, StructureView.BOX_BORDER);
        } else {
            // Zeilenumbruch: schräg hinunter zum ersten Knoten der nächsten Zeile
            view.arrow(pointerFieldX, centerY[i] + halfBox,
                nextX - elementWidth / 2 + WRAP_ARROW_INSET, nextY - halfBox, StructureView.BOX_BORDER);
        }
    }

    /** Am letzten Knoten steht, worauf sein Zeiger zeigt: null oder der Name des Abschlussknotens. */
    private void drawEndMark(int i, double pointerFieldX) {
        String end = reading.endName == null ? "null" : reading.endName;
        if (vertical) {
            view.text(pointerFieldX, centerY[i] + StructureView.BOX_H / 2 + END_MARK_BELOW, end,
                StructureView.NOTE_SIZE, StructureView.MUTED);
        } else {
            view.text(pointerFieldX + END_MARK_RIGHT + end.length() * END_MARK_HALF_CHAR, centerY[i], end,
                StructureView.NOTE_SIZE, StructureView.MUTED);
        }
    }

    /**
     * Passen nicht alle Elemente ins Bild, steht unter dem letzten sichtbaren, wie viele fehlen. Bei Schlange und
     * Liste tief genug, dass „aktuelles Element“ und die Zeigernamen darüber noch Platz haben.
     */
    private void drawOverflowHint() {
        if (visibleCount >= elementCount) {
            return;
        }
        int last = visibleCount - 1;
        double below = vertical ? StructureView.BOX_H : StructureView.BOX_H / 2 + OVERFLOW_HINT_BELOW;
        view.text(centerX[last], centerY[last] + below, "… " + (elementCount - visibleCount) + " weitere",
            StructureView.NOTE_SIZE, StructureView.MUTED);
    }

    /** In der Inhaltsdarstellung: die Begriffe der Schnittstelle (top, front, aktuelles Element). */
    private void drawInterfaceMarkers(int current) {
        if (elementCount == 0 || visibleCount == 0) {
            return;
        }
        double halfBox = StructureView.BOX_H / 2;
        String color = StructureView.POINTER;
        double size = StructureView.LABEL_SIZE;
        if (kind == Kind.STACK) {
            double leftEdge = centerX[0] - elementWidth / 2;
            double topTextDistance = 40; // „top()“ steht links neben dem obersten Kasten
            double topArrowStart = 18;
            view.text(leftEdge - topTextDistance, centerY[0], "top()", size, color);
            view.arrow(leftEdge - topArrowStart, centerY[0], leftEdge - MARKER_ARROW_END, centerY[0], color);
        } else if (kind == Kind.QUEUE) {
            double topEdge = centerY[0] - halfBox;
            view.text(centerX[0], topEdge - MARKER_TEXT_DISTANCE, "front()", size, color);
            view.arrow(centerX[0], topEdge - MARKER_ARROW_START, centerX[0], topEdge - MARKER_ARROW_END, color);
        } else if (current >= 0 && current < visibleCount) {
            double bottomEdge = centerY[current] + halfBox;
            view.text(centerX[current], bottomEdge + MARKER_TEXT_DISTANCE, "aktuelles Element", size, color);
            view.arrow(centerX[current], bottomEdge + MARKER_ARROW_START, centerX[current],
                bottomEdge + MARKER_ARROW_END, color);
        } else if (current == NO_ACCESS) {
            double noAccessBelow = 28;
            double lastBottomEdge = centerY[visibleCount - 1] + halfBox;
            view.text(0, lastBottomEdge + noAccessBelow, "kein aktuelles Element: hasAccess() liefert false", size, color);
        }
    }

    /** In der Knotendarstellung: alle Zeiger der Datenstruktur mit ihren echten Namen. */
    private void drawPointers() {
        List<String> pointersWithoutVisibleTarget = new ArrayList<>();
        Map<Integer, List<String>> namesByElement = new TreeMap<>();
        for (Map.Entry<String, Integer> pointer : reading.pointers.entrySet()) {
            int target = pointer.getValue();
            if (target < 0) {
                pointersWithoutVisibleTarget.add(pointer.getKey() + " = null");
            } else if (target >= visibleCount) {
                pointersWithoutVisibleTarget.add(pointer.getKey() + " → (weiter hinten)");
            } else {
                namesByElement.computeIfAbsent(target, index -> new ArrayList<>()).add(pointer.getKey());
            }
        }
        double halfBox = StructureView.BOX_H / 2;
        String color = StructureView.POINTER;
        for (Map.Entry<Integer, List<String>> entry : namesByElement.entrySet()) {
            int i = entry.getKey();
            String names = String.join(", ", entry.getValue());
            double contentX = centerX[i] - StructureView.CELL_W / 2; // Mitte des Inhaltsfelds
            if (vertical) {
                double stackTextDistance = 48;
                double leftEdge = contentX - elementWidth / 2;
                view.text(leftEdge - stackTextDistance, centerY[i], names, StructureView.LABEL_SIZE, color);
                view.arrow(leftEdge - POINTER_ARROW_START, centerY[i],
                    contentX - (elementWidth - StructureView.CELL_W) / 2 - MARKER_ARROW_END, centerY[i], color);
            } else {
                double topEdge = centerY[i] - halfBox;
                view.text(contentX, topEdge - POINTER_TEXT_DISTANCE, names, StructureView.LABEL_SIZE, color);
                view.arrow(contentX, topEdge - POINTER_ARROW_START, contentX, topEdge - MARKER_ARROW_END, color);
            }
        }
        if (!pointersWithoutVisibleTarget.isEmpty()) {
            double y = visibleCount > 0 ? centerY[visibleCount - 1] + halfBox + POINTER_TEXT_DISTANCE : POINTER_TEXT_DISTANCE;
            view.text(0, y, String.join("    ", pointersWithoutVisibleTarget), StructureView.LABEL_SIZE, color);
        }
    }

    /** Index des aktuellen Elements einer Liste; NO_ACCESS ohne Zugriff, UNKNOWN, wenn kein solcher Zeiger existiert. */
    static int currentIndex(StructureReader.Linear reading) {
        for (Map.Entry<String, Integer> pointer : reading.pointers.entrySet()) {
            if (StructureReader.nameHint(pointer.getKey(), "current", "aktuell", "cursor", "pos")) {
                return pointer.getValue();
            }
        }
        return UNKNOWN;
    }
}
