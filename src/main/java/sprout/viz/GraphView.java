package sprout.viz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import sprout.Circle;
import sprout.Line;
import sprout.Mouse;
import sprout.Rectangle;
import sprout.World;
import sprout.spi.PointerState;

/**
 * Zeigt einen Graphen (z. B. die Abiturklasse Graph) und aktualisiert sich vor jedem Zeichnen selbst.
 * Der Graph wird nur gelesen, nie verändert, und seine Methoden werden nicht aufgerufen (Knoten ohne eigenes
 * toString() werden über getID() beschriftet).
 *
 * <p>Markierte Knoten und Kanten erscheinen orange, Gewichte stehen an den Kanten. Die Knoten ordnen sich
 * beim ersten Zeichnen selbst an und bleiben dann liegen; neue Knoten suchen sich einen freien Platz.
 * Mit der Maus lassen sich Knoten verschieben, mit {@link #place(String, double, double)} fest platzieren,
 * z. B. passend zu einer Landkarte im Hintergrund.</p>
 *
 * <p>Ein Klick schaltet zwischen dem Graphen und seiner Adjazenzmatrix um.</p>
 */
public class GraphView extends StructureView {

    private static final String EDGE_COLOR = "#546e7a";
    private static final String MARK_BORDER = "#e65100";
    private static final String WEIGHT_BORDER = "#cfd8dc";
    private static final String WEIGHT_TEXT = "#37474f";
    private static final String FRAME_COLOR = "#eceff1";
    private static final String MATRIX_GRID = "#90a4ae";
    private static final String MATRIX_MARKED = "#ffe0b2";

    // Größe der Fläche
    private static final double WORLD_MARGIN = 40;
    private static final double DEFAULT_MIN_WIDTH = 200;
    private static final double DEFAULT_MIN_HEIGHT = 160;
    private static final double MIN_WIDTH = 120;
    private static final double MIN_HEIGHT = 100;

    // Knoten: Der Radius richtet sich nach der längsten Beschriftung
    private static final int MAX_LABEL_CHARS = 10;
    private static final double MIN_RADIUS = 18;
    private static final double MAX_RADIUS = 36;
    private static final double RADIUS_BASE = 8;
    private static final double RADIUS_PER_CHAR = 3.6;
    /** So viele Pixel neben dem Kreis gilt ein Klick noch als Treffer. */
    private static final double HIT_TOLERANCE = 3;

    // Kanten
    private static final double EDGE_WIDTH = 2;
    private static final double MARKED_EDGE_WIDTH = 5;
    /** Hin- und Rückkante eines gerichteten Graphen liegen um diesen Betrag nebeneinander. */
    private static final double TWIN_EDGE_OFFSET = 5;
    /** Das Gewicht steht bei solchen Kanten weiter außen als die Kante selbst. */
    private static final double TWIN_WEIGHT_FACTOR = 2.4;
    private static final double ARROW_GAP_BEFORE_VERTEX = 2;
    // Markiertes ist nicht nur an der Farbe zu erkennen (Farbfehlsichtigkeit, Schwarz-Weiß-Druck): Knoten haben
    // einen zweiten Ring, Kanten sind dicker, Matrixfelder haben einen inneren Rahmen
    private static final double MARK_RING_GAP = 4;
    private static final double MARK_FRAME_INSET = 7;
    private static final double WEIGHT_BOX_PADDING = 8;
    private static final double WEIGHT_CHAR_WIDTH = 7.5;
    private static final double WEIGHT_BOX_HEIGHT = 18;

    // Überschrift und Legende
    private static final double TITLE_BELOW_TOP = 4;
    private static final double SUBTITLE_BELOW_TOP = 24;
    private static final double EMPTY_HINT_SIZE = 15;
    private static final double LEGEND_DOT_X = 10;
    private static final double LEGEND_TEXT_X = 52;
    private static final double LEGEND_ABOVE_BOTTOM = 8;
    private static final double LEGEND_DOT_RADIUS = 6;

    // Adjazenzmatrix
    private static final int MAX_MATRIX_VERTICES = 24;
    private static final double MAX_MATRIX_CELL = 46;
    private static final double MATRIX_MARGIN_X = 20;
    private static final double MATRIX_MARGIN_Y = 60;
    private static final double MATRIX_SHIFT_DOWN = 22;
    private static final double MATRIX_FOOTNOTE_BELOW = 18;
    private static final double MATRIX_TEXT_SHARE = 0.36;
    private static final double MIN_MATRIX_TEXT = 9;
    private static final double MATRIX_CHAR_WIDTH = 8;
    private static final int MIN_MATRIX_LABEL_CHARS = 2;

    // Gleiten und Ziehen
    /** Je Bild rückt ein Knoten um diesen Anteil des restlichen Wegs zu seinem Ziel. */
    private static final double GLIDE_SHARE = 0.18;
    private static final double GLIDE_ARRIVED = 0.6;
    private static final double DRAG_THRESHOLD = 0.5;

    private double width;
    private double height;
    /** Gezeigte Lage der Knoten relativ zur Mitte der Ansicht, nach Schlüssel (Knotenobjekt). */
    private final Map<Object, double[]> positions = new IdentityHashMap<>();
    /** Ziel der Anordnung; die gezeigte Lage gleitet dorthin. */
    private final Map<Object, double[]> targets = new IdentityHashMap<>();
    /** Mit der Maus verschobene Knoten: Sie bleiben beim Neuanordnen liegen. */
    private final Map<Object, Boolean> movedByMouse = new IdentityHashMap<>();
    /** Mit place() vorgegebene Lagen in Weltkoordinaten, nach Beschriftung. */
    private final Map<String, double[]> placedByLabel = new HashMap<>();
    private final GraphLayout layout = new GraphLayout(positions, targets, movedByMouse, placedByLabel);
    private boolean gliding;
    /** Wird bei jeder Änderung der Lagen erhöht; so merkt die Ansicht, dass sie neu zeichnen muss. */
    private int layoutVersion;
    private GraphReader.GraphData data;
    private double radius = MIN_RADIUS;
    private String targetName = "Graph";

    private long seenPresses = PointerState.presses();
    private Object draggedVertex;
    private boolean draggedSincePress;

    /** Der Konstruktor zeigt den Graphen in der Mitte der aktiven Welt. */
    public GraphView(Object graph) {
        this(graph, cx(), cy());
    }

    /** Der Konstruktor zeigt den Graphen mit Mittelpunkt (x|y). */
    public GraphView(Object graph, double x, double y) {
        super(graph, x, y);
        useDefaultSize();
        done();
    }

    /**
     * Der Konstruktor zeigt den Graphen, der im Attribut attributName des Objekts steht, z. B.
     * {@code new GraphView(netz, "strassen")}. Das Attribut darf privat sein und wird laufend neu gelesen.
     */
    public GraphView(Object objekt, String attributName) {
        this(objekt, attributName, cx(), cy());
    }

    /** Wie oben, mit Mittelpunkt (x|y). */
    public GraphView(Object objekt, String attributName, double x, double y) {
        super(objekt, attributName, x, y);
        useDefaultSize();
        done();
    }

    private void useDefaultSize() {
        width = Math.max(DEFAULT_MIN_WIDTH, World.getActive().getWidth() - WORLD_MARGIN);
        height = Math.max(DEFAULT_MIN_HEIGHT, World.getActive().getHeight() - WORLD_MARGIN);
    }

    /** Der Auftrag legt die Größe der Fläche fest, auf der die Knoten liegen (Standard: fast die ganze Welt). */
    public void setSize(double width, double height) {
        this.width = Math.max(MIN_WIDTH, width);
        this.height = Math.max(MIN_HEIGHT, height);
        forgetArrangement();
    }

    /**
     * Der Auftrag legt die Lage des Knotens mit der Beschriftung label fest (Weltkoordinaten), z. B.
     * {@code place("Köln", 120, 300)}. Das gilt auch für Knoten, die erst später eingefügt werden.
     */
    public void place(String label, double x, double y) {
        placedByLabel.put(label, new double[] {x, y});
        layoutVersion++;
    }

    /** Der Auftrag ordnet alle Knoten neu an; nur die mit place() festgelegten bleiben, wo sie sind. */
    public void arrange() {
        forgetArrangement();
    }

    private void forgetArrangement() {
        positions.clear();
        targets.clear();
        movedByMouse.clear();
        layout.forget();
        layoutVersion++;
    }

    @Override
    boolean clickWasDrag() {
        return draggedSincePress;
    }

    @Override
    public void refresh() {
        if (!isConstructed()) {
            return;
        }
        handleMouse();
        glide();
        super.refresh();
    }

    /** Die gezeigte Lage gleitet in einigen Bildern zum Ziel der Anordnung. */
    private void glide() {
        if (!gliding) {
            return;
        }
        boolean allArrived = true;
        for (Map.Entry<Object, double[]> entry : targets.entrySet()) {
            double[] shown = positions.get(entry.getKey());
            double[] target = entry.getValue();
            if (shown == null) {
                positions.put(entry.getKey(), target.clone());
                continue;
            }
            double dx = target[0] - shown[0];
            double dy = target[1] - shown[1];
            if (Math.hypot(dx, dy) < GLIDE_ARRIVED) {
                shown[0] = target[0];
                shown[1] = target[1];
            } else {
                shown[0] += dx * GLIDE_SHARE;
                shown[1] += dy * GLIDE_SHARE;
                allArrived = false;
            }
        }
        gliding = !allArrived;
        layoutVersion++;
    }

    /** Für Tests: springt ans Ende des Gleitens. */
    void settle() {
        for (Map.Entry<Object, double[]> entry : targets.entrySet()) {
            positions.put(entry.getKey(), entry.getValue().clone());
        }
        gliding = false;
        layoutVersion++;
    }

    // ------------------------------------------------------------------
    // Verschieben mit der Maus

    private void handleMouse() {
        long presses = PointerState.presses();
        boolean newPress = presses != seenPresses;
        seenPresses = presses;
        boolean pressed = Mouse.isPressed();
        if (newPress) {
            draggedSincePress = false;
        }
        if (getWorld() == null || isShowingDetails()) {
            draggedVertex = null;
            return;
        }
        if (newPress) {
            // Ort des Drückens aus dem Ereignis, nicht die jetzige Mausposition
            double[] press = PointerState.lastPress();
            draggedVertex = pressed ? vertexAt(press[0] - getX(), press[1] - getY()) : null;
        }
        if (pressed && draggedVertex != null) {
            dragTo(Mouse.getX() - getX(), Mouse.getY() - getY());
        }
        if (!pressed) {
            draggedVertex = null;
        }
    }

    /** Zieht den gegriffenen Knoten an die Stelle (x|y) relativ zur Mitte, höchstens bis zum Rand der Fläche. */
    private void dragTo(double x, double y) {
        double[] position = positions.get(draggedVertex);
        if (position == null || Math.hypot(position[0] - x, position[1] - y) <= DRAG_THRESHOLD) {
            return;
        }
        position[0] = limit(x, width / 2 - radius);
        position[1] = limit(y, height / 2 - radius);
        targets.put(draggedVertex, position.clone());
        movedByMouse.put(draggedVertex, true);
        draggedSincePress = true;
        layoutVersion++;
    }

    /** Der oberste Knoten an der Stelle (x|y) relativ zur Mitte, oder null. */
    private Object vertexAt(double x, double y) {
        if (data == null) {
            return null;
        }
        for (int i = data.keys.size() - 1; i >= 0; i--) {
            double[] position = positions.get(data.keys.get(i));
            if (position != null && Math.hypot(position[0] - x, position[1] - y) <= radius + HIT_TOLERANCE) {
                return data.keys.get(i);
            }
        }
        return null;
    }

    /** Begrenzt value auf den Bereich von -max bis max. */
    private static double limit(double value, double max) {
        return Math.max(-max, Math.min(max, value));
    }

    // ------------------------------------------------------------------
    // Aufbau

    @Override
    String signature(Object target) {
        return GraphReader.read(target).signature() + "#" + layoutVersion;
    }

    @Override
    void build(Object target, boolean showMatrix) {
        data = GraphReader.read(target);
        targetName = target.getClass().getSimpleName();
        if (data.problem != null) {
            problem(data.problem);
            return;
        }
        radius = radiusForLabels();
        if (layout.arrange(data, width, height, radius, getX(), getY())) {
            gliding = true;
        }
        // durchsichtige Fläche: macht die ganze Ansicht anklickbar und zeigt dezent ihre Größe
        Rectangle frame = keep(new Rectangle(0, 0, width, height));
        frame.setColor("none");
        frame.setBorderColor(FRAME_COLOR);
        if (showMatrix) {
            drawMatrix();
        } else {
            drawGraph();
        }
    }

    private double radiusForLabels() {
        int longest = 1;
        for (String label : data.labels) {
            longest = Math.max(longest, Math.min(MAX_LABEL_CHARS, label.length()));
        }
        return Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, RADIUS_BASE + longest * RADIUS_PER_CHAR));
    }

    private String title() {
        int vertices = data.keys.size();
        int edges = data.edges.size();
        return targetName + " · " + vertices + " Knoten · " + edges + (edges == 1 ? " Kante" : " Kanten")
            + (data.directed ? " · gerichtet" : "");
    }

    private double[] position(int vertex) {
        return positions.get(data.keys.get(vertex));
    }

    // ------------------------------------------------------------------
    // Darstellung als Graph

    private void drawGraph() {
        text(0, -height / 2 + TITLE_BELOW_TOP, title(), TITLE_SIZE, TITLE_COLOR);
        if (data.keys.isEmpty()) {
            text(0, 0, "Der Graph hat noch keine Knoten.", EMPTY_HINT_SIZE, MUTED);
            return;
        }
        boolean weighted = data.weighted();
        for (int i = 0; i < data.edges.size(); i++) {
            drawEdge(i, weighted);
        }
        for (int i = 0; i < data.keys.size(); i++) {
            drawVertex(i);
        }
        if (data.marked.contains(true) || data.edgeMarked.contains(true)) {
            drawLegend();
        }
    }

    /** Eine Kante als Linie (ungerichtet) oder Pfeil (gerichtet), dazu ihr Gewicht in einem kleinen Kasten. */
    private void drawEdge(int edgeIndex, boolean weighted) {
        int[] edge = data.edges.get(edgeIndex);
        double[] from = position(edge[0]);
        double[] to = position(edge[1]);
        boolean marked = data.edgeMarked.get(edgeIndex);
        String color = marked ? CURRENT : EDGE_COLOR;
        double length = Math.max(1, Math.hypot(to[0] - from[0], to[1] - from[1]));
        // seitlicher Versatz, damit Hin- und Rückkante nebeneinander liegen
        double offsetX = 0;
        double offsetY = 0;
        if (data.directed && hasReverseEdge(edge)) {
            offsetX = -(to[1] - from[1]) / length * TWIN_EDGE_OFFSET;
            offsetY = (to[0] - from[0]) / length * TWIN_EDGE_OFFSET;
        }
        if (data.directed) {
            double directionX = (to[0] - from[0]) / length;
            double directionY = (to[1] - from[1]) / length;
            double beforeTarget = radius + ARROW_GAP_BEFORE_VERTEX;
            arrow(from[0] + offsetX + directionX * radius, from[1] + offsetY + directionY * radius,
                to[0] + offsetX - directionX * beforeTarget, to[1] + offsetY - directionY * beforeTarget, color,
                marked ? MARKED_EDGE_WIDTH : EDGE_WIDTH);
        } else {
            Line line = keep(new Line(from[0], from[1], to[0], to[1]));
            line.setColor(color);
            line.setWidth(marked ? MARKED_EDGE_WIDTH : EDGE_WIDTH);
        }
        Double weight = data.weights.get(edgeIndex);
        if (weighted && weight != null) {
            double x = (from[0] + to[0]) / 2 + offsetX * TWIN_WEIGHT_FACTOR;
            double y = (from[1] + to[1]) / 2 + offsetY * TWIN_WEIGHT_FACTOR;
            drawWeight(x, y, GraphReader.format(weight), marked);
        }
    }

    private void drawWeight(double x, double y, String weight, boolean marked) {
        double boxWidth = WEIGHT_BOX_PADDING + weight.length() * WEIGHT_CHAR_WIDTH;
        Rectangle background = keep(new Rectangle(x, y, boxWidth, WEIGHT_BOX_HEIGHT));
        background.setColor("white");
        background.setBorderColor(marked ? CURRENT : WEIGHT_BORDER);
        text(x, y, weight, NOTE_SIZE, marked ? MARK_BORDER : WEIGHT_TEXT);
    }

    private void drawVertex(int vertex) {
        double[] position = position(vertex);
        boolean marked = data.marked.get(vertex);
        Circle circle = keep(new Circle(position[0], position[1], radius));
        circle.setColor(marked ? CURRENT : BOX);
        circle.setBorderColor(marked ? MARK_BORDER : BOX_BORDER);
        if (marked) {
            markRing(position[0], position[1], radius + MARK_RING_GAP);
        }
        String label = data.labels.get(vertex);
        if (label.length() > MAX_LABEL_CHARS) {
            label = label.substring(0, MAX_LABEL_CHARS - 1) + "…";
        }
        text(position[0], position[1], label, NOTE_SIZE, LABEL_COLOR);
    }

    private void markRing(double x, double y, double ringRadius) {
        Circle ring = keep(new Circle(x, y, ringRadius));
        ring.setColor("none");
        ring.setBorderColor(MARK_BORDER);
    }

    /** Der innere Rahmen eines markierten Matrixfelds. */
    private void markFrame(double x, double y, double cellSize) {
        double size = Math.max(1, cellSize - MARK_FRAME_INSET);
        Rectangle frame = keep(new Rectangle(x, y, size, size));
        frame.setColor("none");
        frame.setBorderColor(MARK_BORDER);
    }

    /** Unten links: ein oranger Punkt mit Ring und das Wort „markiert“. */
    private void drawLegend() {
        double y = height / 2 - LEGEND_ABOVE_BOTTOM;
        Circle dot = keep(new Circle(-width / 2 + LEGEND_DOT_X, y, LEGEND_DOT_RADIUS));
        dot.setColor(CURRENT);
        dot.setBorderColor(MARK_BORDER);
        markRing(-width / 2 + LEGEND_DOT_X, y, LEGEND_DOT_RADIUS + MARK_RING_GAP);
        text(-width / 2 + LEGEND_TEXT_X, y, "markiert", NOTE_SIZE, MUTED);
    }

    private boolean hasReverseEdge(int[] edge) {
        for (int[] other : data.edges) {
            if (other[0] == edge[1] && other[1] == edge[0]) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Darstellung als Adjazenzmatrix

    /** Die Adjazenzmatrix, aus den gelesenen Kanten aufgebaut. */
    private void drawMatrix() {
        int vertexCount = data.keys.size();
        text(0, -height / 2 + TITLE_BELOW_TOP, "Adjazenzmatrix", TITLE_SIZE, TITLE_COLOR);
        String howStored = data.matrixStored
            ? "so gespeichert: " + data.storage
            : "berechnet – gespeichert ist eine " + data.storage;
        text(0, -height / 2 + SUBTITLE_BELOW_TOP, howStored, NOTE_SIZE, MUTED);
        if (vertexCount == 0) {
            text(0, 0, "Der Graph hat noch keine Knoten.", EMPTY_HINT_SIZE, MUTED);
            return;
        }
        if (vertexCount > MAX_MATRIX_VERTICES) {
            text(0, 0, "Für " + vertexCount + " Knoten ist die Matrix zu groß. Ein Klick zeigt wieder den Graphen.",
                EMPTY_HINT_SIZE, MUTED);
            return;
        }
        // eine Zeile und eine Spalte mehr als Knoten: für die Beschriftungen
        int cellsPerSide = vertexCount + 1;
        double cellSize = Math.min(MAX_MATRIX_CELL,
            Math.min((width - MATRIX_MARGIN_X) / cellsPerSide, (height - MATRIX_MARGIN_Y) / cellsPerSide));
        double textSize = Math.max(MIN_MATRIX_TEXT, Math.min(LABEL_SIZE, cellSize * MATRIX_TEXT_SHARE));
        double left = -cellsPerSide * cellSize / 2;
        double top = -cellsPerSide * cellSize / 2 + MATRIX_SHIFT_DOWN;

        drawMatrixLabels(left, top, cellSize, textSize);
        drawMatrixCells(left, top, cellSize, textSize);
        String footnote = data.directed ? "Zeile: von · Spalte: nach" : "ungerichtet: die Matrix ist symmetrisch";
        text(0, top + cellsPerSide * cellSize + MATRIX_FOOTNOTE_BELOW, footnote, NOTE_SIZE, MUTED);
    }

    /** Die Knotennamen oben als Spaltenköpfe und links als Zeilenköpfe. */
    private void drawMatrixLabels(double left, double top, double cellSize, double textSize) {
        double headerX = left + cellSize / 2;
        double headerY = top + cellSize / 2;
        for (int i = 0; i < data.keys.size(); i++) {
            String label = shortenForCell(data.labels.get(i), cellSize);
            String fill = data.marked.get(i) ? CURRENT : HEADER;
            double alongX = left + (i + 1.5) * cellSize;
            double alongY = top + (i + 1.5) * cellSize;
            box(alongX, headerY, cellSize, cellSize, fill);
            text(alongX, headerY, label, textSize, LABEL_COLOR);
            box(headerX, alongY, cellSize, cellSize, fill);
            if (data.marked.get(i)) {
                markFrame(alongX, headerY, cellSize);
                markFrame(headerX, alongY, cellSize);
            }
            text(headerX, alongY, label, textSize, LABEL_COLOR);
        }
    }

    /** Die Zellen: das Kantengewicht bzw. 1, wo eine Kante ist, sonst „–“ bzw. 0. */
    private void drawMatrixCells(double left, double top, double cellSize, double textSize) {
        int vertexCount = data.keys.size();
        Double[][] weightOf = new Double[vertexCount][vertexCount];
        boolean[][] markedAt = new boolean[vertexCount][vertexCount];
        for (int i = 0; i < data.edges.size(); i++) {
            int[] edge = data.edges.get(i);
            Double weight = data.weights.get(i) == null ? 1.0 : data.weights.get(i);
            weightOf[edge[0]][edge[1]] = weight;
            markedAt[edge[0]][edge[1]] = data.edgeMarked.get(i);
            if (!data.directed) {
                weightOf[edge[1]][edge[0]] = weight;
                markedAt[edge[1]][edge[0]] = data.edgeMarked.get(i);
            }
        }
        boolean weighted = data.weighted();
        for (int row = 0; row < vertexCount; row++) {
            for (int column = 0; column < vertexCount; column++) {
                double x = left + (column + 1.5) * cellSize;
                double y = top + (row + 1.5) * cellSize;
                Double weight = weightOf[row][column];
                boolean hasEdge = weight != null;
                Rectangle cell = keep(new Rectangle(x, y, cellSize, cellSize));
                cell.setColor(markedAt[row][column] ? MATRIX_MARKED : hasEdge ? BOX : "white");
                cell.setBorderColor(MATRIX_GRID);
                if (markedAt[row][column]) {
                    markFrame(x, y, cellSize);
                }
                String content;
                if (hasEdge) {
                    content = weighted ? GraphReader.format(weight) : "1";
                } else {
                    content = weighted && row != column ? "–" : "0";
                }
                text(x, y, content, textSize, hasEdge ? LABEL_COLOR : MUTED);
            }
        }
    }

    /** Kürzt eine Beschriftung so, dass sie in eine Matrixzelle passt. */
    private static String shortenForCell(String label, double cellSize) {
        int maxChars = Math.max(MIN_MATRIX_LABEL_CHARS, (int) (cellSize / MATRIX_CHAR_WIDTH));
        return label.length() > maxChars ? label.substring(0, maxChars - 1) + "…" : label;
    }

    // ------------------------------------------------------------------
    // Für Tests

    /** Die Lage eines Knotens relativ zur Mitte der Ansicht oder null. */
    double[] positionOf(String label) {
        if (data == null) {
            return null;
        }
        for (int i = 0; i < data.labels.size(); i++) {
            if (data.labels.get(i).equals(label)) {
                return position(i);
            }
        }
        return null;
    }

    List<String> labels() {
        return data == null ? List.of() : new ArrayList<>(data.labels);
    }
}
