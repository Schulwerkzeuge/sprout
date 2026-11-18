package sprout.viz;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Ordnet die Knoten eines Graphen auf der Fläche an. Intern; gehört zu {@link GraphView}.
 *
 * <p>Verfahren (Federmodell): Kanten ziehen ihre beiden Knoten zusammen wie Federn, alle Knoten stoßen sich
 * gegenseitig ab. In vielen kleinen Schritten wandern die Knoten dorthin, wo sich die Kräfte ausgleichen;
 * die Schritte werden dabei immer kleiner, bis das Bild zur Ruhe kommt.</p>
 *
 * <p>Neu angeordnet wird nur, wenn Knoten oder Kanten hinzukommen oder wegfallen – ändern sich nur
 * Markierungen oder Gewichte (etwa während eine Tiefensuche läuft), bleibt das Bild ruhig. Mit der Maus
 * verschobene und mit place() gesetzte Knoten bleiben liegen.</p>
 */
final class GraphLayout {

    // Fläche: Abstand der Knoten zum Rand, oben Platz für die Überschrift, unten für die Legende
    private static final double SIDE_GAP = 4;
    private static final double TITLE_SPACE = 30;
    private static final double LEGEND_SPACE = 22;

    // Startlagen
    /** Beim ersten Anordnen liegen die Knoten auf einem Kreis, der diesen Anteil der Fläche ausfüllt. */
    private static final double START_CIRCLE_SHARE = 0.7;
    private static final double NEIGHBOUR_OFFSET = 20;
    private static final double FREE_SPOT_MIN_GRID = 10;
    private static final int FREE_SPOT_COLUMNS = 8;
    private static final int FREE_SPOT_ROWS = 6;
    private static final double FREE_SPOT_CENTER_PREFERENCE = 0.15;

    // Federmodell
    private static final int ITERATIONS = 400;
    /** Wunschlänge einer Kante: abhängig vom Platz je Knoten, aber innerhalb fester Grenzen. */
    private static final double MIN_SPRING_LENGTH = 70;
    private static final double MAX_SPRING_LENGTH = 140;
    private static final double SPRING_LENGTH_SHARE = 0.5;
    /** Weiter entfernte Knoten stoßen sich nicht ab, sonst fliegen getrennte Teile an den Rand. */
    private static final double REPULSION_REACH = 2.2;
    /** Liegen zwei Knoten (fast) aufeinander, werden sie um einen festen Betrag auseinandergeschoben. */
    private static final double COINCIDENT = 0.01;
    private static final double NUDGE_X = 0.5;
    private static final double NUDGE_Y = 0.3;
    /** Leichter Zug zur Mitte, damit einzelne Knoten nicht an den Rand wandern. */
    private static final double CENTER_PULL = 0.02;
    private static final double CENTER_PULL_SCALE = 10;
    /** Größter Schritt je Durchgang als Anteil der Fläche: beim ersten Mal gröber, später behutsamer. */
    private static final double FIRST_STEP_DIVISOR = 8;
    private static final double LATER_STEP_DIVISOR = 14;
    private static final double COOLING = 0.985;
    private static final double MIN_STEP = 0.3;

    private final Map<Object, double[]> positions;
    private final Map<Object, double[]> targets;
    private final Map<Object, Boolean> movedByMouse;
    private final Map<String, double[]> placedByLabel;
    /** Knoten und Kanten beim letzten Anordnen; ändert sich daran nichts, bleibt alles liegen. */
    private String arrangedStructure;

    // gilt jeweils für einen Aufruf von arrange
    private GraphReader.GraphData data;
    private int vertexCount;
    private double halfWidth;
    private double top;
    private double bottom;
    private double middleY;
    /** Knoten, die das Federmodell bewegen darf (weder mit der Maus verschoben noch mit place() gesetzt). */
    private boolean[] movable;

    GraphLayout(Map<Object, double[]> positions, Map<Object, double[]> targets, Map<Object, Boolean> movedByMouse,
        Map<String, double[]> placedByLabel) {
        this.positions = positions;
        this.targets = targets;
        this.movedByMouse = movedByMouse;
        this.placedByLabel = placedByLabel;
    }

    /** Beim nächsten arrange wird auf jeden Fall neu angeordnet. */
    void forget() {
        arrangedStructure = null;
    }

    /**
     * Legt die Ziel-Lagen aller Knoten fest. (viewX|viewY) ist die Mitte der Ansicht in der Welt, radius der
     * Knotenradius. Liefert true, wenn neu angeordnet wurde; die Ansicht lässt die Knoten dann dorthin gleiten.
     */
    boolean arrange(GraphReader.GraphData data, double width, double height, double radius, double viewX, double viewY) {
        this.data = data;
        vertexCount = data.keys.size();
        halfWidth = width / 2 - radius - SIDE_GAP;
        top = -height / 2 + TITLE_SPACE + radius;
        bottom = height / 2 - radius - LEGEND_SPACE;
        middleY = (top + bottom) / 2;

        String structure = structure();
        forgetRemovedVertices();
        boolean firstTime = targets.isEmpty();
        int newVertices = applyPlacedAndFindMovable(viewX, viewY);
        if (structure.equals(arrangedStructure) && newVertices == 0) {
            return false;
        }
        arrangedStructure = structure;
        chooseStartPositions(firstTime, newVertices);
        double springLength = Math.max(MIN_SPRING_LENGTH,
            Math.min(MAX_SPRING_LENGTH, Math.sqrt(width * height / Math.max(1, vertexCount)) * SPRING_LENGTH_SHARE));
        double maxStep = Math.min(width, height) / (firstTime ? FIRST_STEP_DIVISOR : LATER_STEP_DIVISOR);
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            double[][] force = new double[vertexCount][2];
            addRepulsion(force, springLength);
            addSpringForces(force, springLength);
            moveVertices(force, springLength, maxStep);
            maxStep = Math.max(MIN_STEP, maxStep * COOLING);
        }
        return true;
    }

    /** Ein Text, der sich genau dann ändert, wenn Knoten oder Kanten hinzukommen oder wegfallen. */
    private String structure() {
        StringBuilder text = new StringBuilder();
        for (Object key : data.keys) {
            text.append(System.identityHashCode(key)).append(',');
        }
        for (int[] edge : data.edges) {
            text.append(edge[0]).append('-').append(edge[1]).append(',');
        }
        return text.toString();
    }

    private void forgetRemovedVertices() {
        Map<Object, Boolean> present = new IdentityHashMap<>();
        for (Object key : data.keys) {
            present.put(key, true);
        }
        positions.keySet().removeIf(key -> !present.containsKey(key));
        targets.keySet().removeIf(key -> !present.containsKey(key));
        movedByMouse.keySet().removeIf(key -> !present.containsKey(key));
    }

    /** Setzt die mit place() vorgegebenen Knoten und merkt sich, welche frei beweglich sind; liefert die Zahl neuer Knoten. */
    private int applyPlacedAndFindMovable(double viewX, double viewY) {
        movable = new boolean[vertexCount];
        int newVertices = 0;
        for (int i = 0; i < vertexCount; i++) {
            Object key = data.keys.get(i);
            if (movedByMouse.containsKey(key)) {
                continue;
            }
            double[] placed = placedByLabel.get(data.labels.get(i));
            if (placed != null) {
                double[] local = {placed[0] - viewX, placed[1] - viewY};
                targets.put(key, local);
                positions.put(key, local.clone());
            } else {
                movable[i] = true;
                if (!targets.containsKey(key)) {
                    newVertices++;
                }
            }
        }
        return newVertices;
    }

    /** Startlagen neuer Knoten: beim ersten Mal auf einem Kreis, später nahe den Nachbarn bzw. an einem freien Platz. */
    private void chooseStartPositions(boolean firstTime, int newVertices) {
        int placedSoFar = 0;
        for (int i = 0; i < vertexCount; i++) {
            Object key = data.keys.get(i);
            if (targets.containsKey(key)) {
                continue;
            }
            double[] start;
            if (firstTime) {
                double angle = -Math.PI / 2 + 2 * Math.PI * placedSoFar / newVertices;
                start = new double[] {Math.cos(angle) * halfWidth * START_CIRCLE_SHARE,
                    middleY + Math.sin(angle) * (bottom - top) / 2 * START_CIRCLE_SHARE};
            } else {
                start = nearNeighbours(i);
                if (start == null) {
                    start = freeSpot();
                }
            }
            targets.put(key, start);
            positions.put(key, start.clone());
            placedSoFar++;
        }
    }

    private double[] target(int vertex) {
        return targets.get(data.keys.get(vertex));
    }

    /** Jeder bewegliche Knoten wird von allen nahen Knoten weggedrückt, umso stärker, je näher sie sind. */
    private void addRepulsion(double[][] force, double springLength) {
        for (int i = 0; i < vertexCount; i++) {
            if (!movable[i]) {
                continue;
            }
            double[] here = target(i);
            for (int j = 0; j < vertexCount; j++) {
                if (i == j) {
                    continue;
                }
                double[] other = target(j);
                double dx = here[0] - other[0];
                double dy = here[1] - other[1];
                double distance = Math.hypot(dx, dy);
                if (distance < COINCIDENT) {
                    // immer gleich auseinanderschieben, damit dasselbe Programm dasselbe Bild ergibt
                    dx = (i - j) * NUDGE_X;
                    dy = (i + j) % 2 == 0 ? NUDGE_Y : -NUDGE_Y;
                    distance = Math.hypot(dx, dy);
                }
                if (distance > REPULSION_REACH * springLength) {
                    continue;
                }
                double strength = springLength * springLength / distance;
                force[i][0] += dx / distance * strength;
                force[i][1] += dy / distance * strength;
            }
        }
    }

    /** Jede Kante zieht ihre beiden Knoten zusammen, umso stärker, je länger sie ist. */
    private void addSpringForces(double[][] force, double springLength) {
        for (int[] edge : data.edges) {
            double[] from = target(edge[0]);
            double[] to = target(edge[1]);
            double dx = from[0] - to[0];
            double dy = from[1] - to[1];
            double distance = Math.max(COINCIDENT, Math.hypot(dx, dy));
            double strength = distance * distance / springLength;
            force[edge[0]][0] -= dx / distance * strength;
            force[edge[0]][1] -= dy / distance * strength;
            force[edge[1]][0] += dx / distance * strength;
            force[edge[1]][1] += dy / distance * strength;
        }
    }

    /** Bewegt jeden beweglichen Knoten ein Stück in Richtung seiner Kraft, höchstens maxStep, und hält ihn auf der Fläche. */
    private void moveVertices(double[][] force, double springLength, double maxStep) {
        for (int i = 0; i < vertexCount; i++) {
            if (!movable[i]) {
                continue;
            }
            double[] position = target(i);
            force[i][0] -= position[0] * CENTER_PULL * springLength / CENTER_PULL_SCALE;
            force[i][1] -= (position[1] - middleY) * CENTER_PULL * springLength / CENTER_PULL_SCALE;
            double strength = Math.hypot(force[i][0], force[i][1]);
            if (strength > 0) {
                double step = Math.min(strength, maxStep);
                position[0] += force[i][0] / strength * step;
                position[1] += force[i][1] / strength * step;
            }
            position[0] = Math.max(-halfWidth, Math.min(halfWidth, position[0]));
            position[1] = Math.max(top, Math.min(bottom, position[1]));
        }
    }

    /** Ein Platz neben dem Schwerpunkt der schon liegenden Nachbarn, oder null, wenn es keine gibt. */
    private double[] nearNeighbours(int vertex) {
        double sumX = 0;
        double sumY = 0;
        int neighbours = 0;
        for (int[] edge : data.edges) {
            int other = edge[0] == vertex ? edge[1] : edge[1] == vertex ? edge[0] : -1;
            double[] otherPosition = other < 0 ? null : target(other);
            if (otherPosition != null) {
                sumX += otherPosition[0];
                sumY += otherPosition[1];
                neighbours++;
            }
        }
        if (neighbours == 0) {
            return null;
        }
        // je nach Knotennummer etwas versetzt, damit mehrere neue Knoten nicht aufeinanderliegen
        double variationX = vertex % 3 * 7;
        double variationY = vertex % 2 * 9;
        return new double[] {sumX / neighbours + NEIGHBOUR_OFFSET + variationX, sumY / neighbours + NEIGHBOUR_OFFSET - variationY};
    }

    /** Der Platz auf einem groben Raster, der von allen Knoten am weitesten entfernt ist. */
    private double[] freeSpot() {
        double[] best = {0, middleY};
        double bestDistance = -1;
        double gridX = Math.max(FREE_SPOT_MIN_GRID, halfWidth / FREE_SPOT_COLUMNS);
        double gridY = Math.max(FREE_SPOT_MIN_GRID, (bottom - top) / FREE_SPOT_ROWS);
        for (double x = -halfWidth; x <= halfWidth; x += gridX) {
            for (double y = top; y <= bottom; y += gridY) {
                double nearest = Double.MAX_VALUE;
                for (double[] taken : targets.values()) {
                    nearest = Math.min(nearest, Math.hypot(taken[0] - x, taken[1] - y));
                }
                nearest -= Math.hypot(x, y - middleY) * FREE_SPOT_CENTER_PREFERENCE;
                if (nearest > bestDistance) {
                    bestDistance = nearest;
                    best = new double[] {x, y};
                }
            }
        }
        return best;
    }
}
