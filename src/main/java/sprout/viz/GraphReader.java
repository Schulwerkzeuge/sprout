package sprout.viz;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Liest einen Graphen, ohne ihn zu verändern. Intern.
 *
 * <p>Wie bei den anderen Ansichten wird nach der Struktur erkannt, nicht nach Namen. Unterstützt werden:</p>
 * <ul>
 * <li>Kantenliste wie die Abiturklasse {@code Graph}: eine Sammlung von Knoten und eine Sammlung von Kanten,
 *     wobei eine Kante zwei Verweise auf Knoten hat (zwei Attribute oder ein Feld der Länge 2);</li>
 * <li>Adjazenzmatrix: ein quadratisches {@code int[][]}, {@code double[][]} oder {@code boolean[][]},
 *     dazu, falls vorhanden, ein Feld oder eine Liste mit den Namen der Knoten;</li>
 * <li>Nachbarlisten: Knotenobjekte mit einer Sammlung ihrer Nachbarn oder ihrer ausgehenden Kanten;</li>
 * <li>{@code Map} von Knoten auf Nachbarn ({@code Map<K, List<K>>} oder {@code Map<K, Map<K, Zahl>>}).</li>
 * </ul>
 *
 * <p>Öffentliche Methoden des Graphen werden bewusst nicht aufgerufen: {@code getVertices()} der
 * Abiturklasse verschiebt z. B. das aktuelle Element der inneren Liste und würde einen laufenden
 * Algorithmus stören. Gelesen werden nur Attribute.</p>
 */
final class GraphReader {

    static final int MAX_VERTICES = 200;

    private GraphReader() {
    }

    /** Ergebnis: Knoten mit Schlüssel (für die Lage), Beschriftung und Markierung; Kanten als Indexpaare. */
    static final class GraphData {
        final List<Object> keys = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        final List<Boolean> marked = new ArrayList<>();
        final List<int[]> edges = new ArrayList<>();
        final List<Double> weights = new ArrayList<>();
        final List<Boolean> edgeMarked = new ArrayList<>();
        boolean directed;
        /** Wie der Graph gespeichert ist, z. B. "Kantenliste (vertices, edges)". */
        String storage = "";
        /** true, wenn der Graph selbst als Adjazenzmatrix gespeichert ist. */
        boolean matrixStored;
        String problem;

        int index(Object key) {
            for (int i = 0; i < keys.size(); i++) {
                if (keys.get(i) == key) {
                    return i;
                }
            }
            return -1;
        }

        int addVertex(Object key, Object labelSource) {
            int i = index(key);
            if (i >= 0 || keys.size() >= MAX_VERTICES) {
                return i;
            }
            keys.add(key);
            labels.add(StructureReader.label(labelSource));
            marked.add(isMarked(labelSource));
            return keys.size() - 1;
        }

        void addEdge(int from, int to, Double weight, boolean mark) {
            if (from < 0 || to < 0) {
                return;
            }
            edges.add(new int[] {from, to});
            weights.add(weight);
            edgeMarked.add(mark);
        }

        /** Sind alle Gewichte gleich (oder fehlen), werden sie nicht angezeigt. */
        boolean weighted() {
            Double first = null;
            for (Double weight : weights) {
                if (weight == null) {
                    continue;
                }
                if (first == null) {
                    first = weight;
                } else if (!first.equals(weight)) {
                    return true;
                }
            }
            return first != null && edges.size() == 1 && first != 1.0 && first != 0.0;
        }

        String signature() {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < keys.size(); i++) {
                text.append(System.identityHashCode(keys.get(i))).append(labels.get(i)).append(marked.get(i) ? '*' : ' ');
            }
            text.append('|');
            for (int i = 0; i < edges.size(); i++) {
                text.append(edges.get(i)[0]).append('-').append(edges.get(i)[1]).append(':').append(weights.get(i))
                    .append(edgeMarked.get(i) ? '*' : ' ');
            }
            return text.append(directed).append(problem).toString();
        }
    }

    static GraphData read(Object graph) {
        GraphData data = new GraphData();
        if (graph == null) {
            data.problem = "Es wurde kein Graph übergeben (null).";
            return data;
        }
        try {
            if (graph instanceof Map<?, ?> map) {
                readMap(map, data);
                data.storage = "Map von Knoten auf Nachbarn";
                return data;
            }
            if (isMatrix(graph)) {
                readMatrix(graph, null, null, data);
                return data;
            }
            List<Object> direct = elements(graph);
            if (direct != null) {
                readVertexCollection(direct, data);
                data.storage = "Sammlung von Knoten mit Nachbarlisten";
                return data;
            }
            readObject(graph, data);
        } catch (RuntimeException e) {
            data.problem = "Der Graph ändert sich gerade.";
        }
        return data;
    }

    /** Die Attribute eines Graph-Objekts, nach ihrer Art sortiert. */
    private static final class Attributes {
        Field matrix;
        Field map;
        /** Attribute, die eine Sammlung enthalten (Liste, Feld, eigene Listenklasse), und deren Elemente. */
        final List<Field> collectionFields = new ArrayList<>();
        final List<List<Object>> collectionContents = new ArrayList<>();
    }

    private static Attributes sortAttributes(Object graph) {
        Attributes attributes = new Attributes();
        for (Field field : StructureReader.fields(graph.getClass())) {
            Object value = StructureReader.get(field, graph);
            if (value == null) {
                continue;
            }
            if (isMatrix(value)) {
                if (attributes.matrix == null) {
                    attributes.matrix = field;
                }
            } else if (value instanceof Map<?, ?>) {
                if (attributes.map == null) {
                    attributes.map = field;
                }
            } else if (!(value instanceof String)) {
                List<Object> elements = elements(value);
                if (elements != null) {
                    attributes.collectionFields.add(field);
                    attributes.collectionContents.add(elements);
                }
            }
        }
        return attributes;
    }

    /** Ein eigenes Graph-Objekt: Der Reihe nach wird geprüft, auf welche der vier Arten es gespeichert ist. */
    private static void readObject(Object graph, GraphData data) {
        Attributes attributes = sortAttributes(graph);
        if (attributes.matrix != null) {
            readMatrix(StructureReader.get(attributes.matrix, graph), graph, attributes.matrix, data);
            return;
        }
        if (readEdgeList(attributes, data)) {
            return;
        }
        if (attributes.map != null) {
            readMap((Map<?, ?>) StructureReader.get(attributes.map, graph), data);
            data.storage = "Map " + attributes.map.getName();
            return;
        }
        readNeighbourLists(graph, attributes, data);
    }

    /**
     * Kantenliste: eine Sammlung, deren Elemente zwei Knoten verbinden, und meist eine zweite mit den Knoten.
     * Liefert false, wenn es keine Sammlung von Kanten gibt.
     */
    private static boolean readEdgeList(Attributes attributes, GraphData data) {
        List<List<Object>> contents = attributes.collectionContents;
        int edgeCollection = -1;
        Class<?> vertexType = null;
        for (int i = 0; i < contents.size(); i++) {
            Object sample = firstNonNull(contents.get(i));
            Class<?> endpointType = sample == null ? null : endpointType(sample.getClass());
            if (endpointType != null) {
                edgeCollection = i;
                vertexType = endpointType;
                break;
            }
        }
        if (edgeCollection < 0) {
            return false;
        }
        // Knotensammlung: die letzte, die Knoten enthält; eine leere gilt nur, solange keine andere gefunden ist
        int vertexCollection = -1;
        for (int i = 0; i < contents.size(); i++) {
            Object sample = firstNonNull(contents.get(i));
            boolean fits = sample == null ? vertexCollection < 0 : vertexType.isInstance(sample);
            if (i != edgeCollection && fits) {
                vertexCollection = i;
            }
        }
        if (vertexCollection >= 0) {
            for (Object vertex : contents.get(vertexCollection)) {
                if (vertex != null) {
                    data.addVertex(vertex, vertex);
                }
            }
        }
        for (Object edge : contents.get(edgeCollection)) {
            Object[] ends = edge == null ? null : endpoints(edge);
            if (ends == null) {
                continue;
            }
            int from = data.addVertex(ends[0], ends[0]);
            int to = data.addVertex(ends[1], ends[1]);
            data.addEdge(from, to, weight(edge), isMarked(edge));
        }
        String vertexName = vertexCollection >= 0 ? attributes.collectionFields.get(vertexCollection).getName() + ", " : "";
        data.storage = "Kantenliste (" + vertexName + attributes.collectionFields.get(edgeCollection).getName() + ")";
        return true;
    }

    /** Nachbarlisten: Die größte Sammlung von Objekten gilt als Knotenmenge; die Nachbarn stehen in den Knoten. */
    private static void readNeighbourLists(Object graph, Attributes attributes, GraphData data) {
        List<List<Object>> contents = attributes.collectionContents;
        int largest = -1;
        for (int i = 0; i < contents.size(); i++) {
            if (largest < 0 || contents.get(i).size() > contents.get(largest).size()) {
                largest = i;
            }
        }
        if (largest < 0) {
            data.problem = "In " + graph.getClass().getSimpleName() + " wurden weder Knoten und Kanten noch eine "
                + "Adjazenzmatrix gefunden.";
            return;
        }
        // Das trifft auch eine Kantenliste mit noch leerer Kantensammlung: Die Knoten bleiben dann einzeln.
        readVertexCollection(contents.get(largest), data);
        data.storage = "Nachbarlisten in den Knoten (" + attributes.collectionFields.get(largest).getName() + ")";
    }

    // ------------------------------------------------------------------
    // Adjazenzmatrix

    static boolean isMatrix(Object value) {
        if (value == null || !value.getClass().isArray()) {
            return false;
        }
        Class<?> rowType = value.getClass().getComponentType();
        if (!rowType.isArray() || !(rowType.getComponentType().isPrimitive() || Number.class.isAssignableFrom(rowType.getComponentType())
            || rowType.getComponentType() == Boolean.class)) {
            return false;
        }
        int size = Array.getLength(value);
        for (int i = 0; i < size; i++) {
            Object row = Array.get(value, i);
            if (row == null || Array.getLength(row) != size) {
                return false;
            }
        }
        return size > 0;
    }

    /**
     * Liest eine Adjazenzmatrix. owner ist das Objekt, in dem sie als Attribut matrixField steht (beides null,
     * wenn die Matrix direkt übergeben wurde); dort wird nach Knotennamen und Markierungen gesucht.
     */
    private static void readMatrix(Object matrix, Object owner, Field matrixField, GraphData data) {
        int size = Array.getLength(matrix);
        Field marksField = owner == null ? null : findMarksField(owner, matrixField, size);
        boolean[] marks = marksField == null ? null : (boolean[]) StructureReader.get(marksField, owner);
        List<Object> names = owner == null ? null : findNames(owner, matrixField, marksField, size);
        int vertexCount = usedCount(names, size);
        for (int i = 0; i < vertexCount; i++) {
            Object name = names != null && i < names.size() && names.get(i) != null ? names.get(i) : String.valueOf(i);
            // Schlüssel für die Lage in der Ansicht: bleibt gleich, solange Nummer und Name gleich bleiben
            Object key = ("#" + i + ":" + StructureReader.label(name)).intern();
            data.keys.add(key);
            data.labels.add(StructureReader.label(name));
            data.marked.add(marks != null && marks[i] || (names != null && isMarked(name)));
        }
        boolean symmetric = isSymmetric(matrix, vertexCount);
        data.directed = !symmetric;
        for (int from = 0; from < vertexCount; from++) {
            // bei einem ungerichteten Graphen steht jede Kante zweimal in der Matrix: nur die obere Hälfte lesen
            for (int to = symmetric ? from + 1 : 0; to < vertexCount; to++) {
                Double weight = cell(matrix, from, to);
                if (from != to && weight != null) {
                    data.addEdge(from, to, weight, false);
                }
            }
        }
        data.matrixStored = true;
        data.storage = "Adjazenzmatrix" + (matrixField != null ? " (" + matrixField.getName() + ")" : "");
    }

    /** Das erste boolean-Feld passender Länge gilt als Markierung der Knoten, z. B. „besucht“. */
    private static Field findMarksField(Object owner, Field matrixField, int size) {
        for (Field field : StructureReader.fields(owner.getClass())) {
            if (field != matrixField && StructureReader.get(field, owner) instanceof boolean[] marks && marks.length == size) {
                return field;
            }
        }
        return null;
    }

    /** Die erste Sammlung mit höchstens so vielen Elementen, wie die Matrix Zeilen hat, gilt als Liste der Namen. */
    private static List<Object> findNames(Object owner, Field matrixField, Field marksField, int size) {
        for (Field field : StructureReader.fields(owner.getClass())) {
            Object value = StructureReader.get(field, owner);
            if (field == matrixField || field == marksField || value == null || isMatrix(value) || value instanceof String) {
                continue;
            }
            boolean objectArray = value.getClass().isArray() && !value.getClass().getComponentType().isPrimitive();
            List<Object> elements = objectArray ? arrayElements(value, true) : elements(value);
            if (elements != null && elements.size() <= size && !elements.isEmpty()) {
                return elements;
            }
        }
        return null;
    }

    /** Bei festen Feldgrößen (z. B. new String[20] und ein Zähler) zählen nur die belegten Plätze. */
    private static int usedCount(List<Object> names, int size) {
        if (names == null) {
            return size;
        }
        int lastUsed = -1;
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i) != null) {
                lastUsed = i;
            }
        }
        return lastUsed + 1;
    }

    private static boolean isSymmetric(Object matrix, int vertexCount) {
        for (int i = 0; i < vertexCount; i++) {
            for (int j = 0; j < vertexCount; j++) {
                if (!java.util.Objects.equals(cell(matrix, i, j), cell(matrix, j, i))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Der Eintrag als Gewicht oder null, wenn er „keine Kante“ bedeutet (0, negativ, unendlich, MAX_VALUE, false). */
    static Double cell(Object matrix, int i, int j) {
        Object entry = Array.get(Array.get(matrix, i), j);
        if (entry instanceof Boolean edge) {
            return edge ? 1.0 : null;
        }
        if (!(entry instanceof Number num)) {
            return null;
        }
        double value = num.doubleValue();
        if (value <= 0 || Double.isNaN(value) || Double.isInfinite(value) || value >= Integer.MAX_VALUE) {
            return null;
        }
        return value;
    }

    // ------------------------------------------------------------------
    // Nachbarlisten und Map

    /**
     * Eine gefundene Verbindung zwischen zwei Knoten (Nummern wie in GraphData.keys). Erst wenn alle gefunden
     * sind, entscheidet {@link #addFound}, ob der Graph gerichtet ist.
     */
    private record Connection(int from, int to, Double weight, boolean marked) {
    }

    /**
     * Knoten mit Nachbarlisten: In jedem Knoten wird jede Sammlung durchsucht. Enthält sie andere Knoten, sind
     * das die Nachbarn; enthält sie Kantenobjekte, führt jede Kante zu dem Knoten, der nicht der eigene ist.
     */
    private static void readVertexCollection(List<Object> vertices, GraphData data) {
        for (Object vertex : vertices) {
            if (vertex != null) {
                data.addVertex(vertex, vertex);
            }
        }
        List<Connection> found = new ArrayList<>();
        for (int from = 0; from < data.keys.size(); from++) {
            Object vertex = data.keys.get(from);
            for (Field field : StructureReader.fields(vertex.getClass())) {
                Object value = StructureReader.get(field, vertex);
                if (value == null || value instanceof String || value == vertex) {
                    continue;
                }
                List<Object> items = elements(value);
                if (items == null) {
                    continue;
                }
                for (Object item : items) {
                    if (item == null) {
                        continue;
                    }
                    int neighbour = data.index(item);
                    if (neighbour >= 0) {
                        found.add(new Connection(from, neighbour, null, false));
                    } else {
                        Object target = outgoingTarget(item, vertex, data);
                        if (target != null) {
                            found.add(new Connection(from, data.index(target), weight(item), isMarked(item)));
                        }
                    }
                }
            }
        }
        addFound(found, data);
    }

    /** Map von Knoten auf ihre Nachbarn: als Sammlung oder als Map von Nachbar auf Gewicht. */
    private static void readMap(Map<?, ?> map, GraphData data) {
        List<Map.Entry<?, ?>> entries = new ArrayList<>(map.entrySet());
        for (Map.Entry<?, ?> entry : entries) {
            data.addVertex(entry.getKey(), entry.getKey());
        }
        List<Connection> found = new ArrayList<>();
        for (Map.Entry<?, ?> entry : entries) {
            int from = data.index(entry.getKey());
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> inner) {
                for (Map.Entry<?, ?> neighbour : new ArrayList<>(inner.entrySet())) {
                    Double weight = neighbour.getValue() instanceof Number number ? number.doubleValue() : null;
                    found.add(new Connection(from, keyIndex(neighbour.getKey(), data), weight, false));
                }
            } else {
                List<Object> items = elements(value);
                if (items != null) {
                    for (Object neighbour : items) {
                        found.add(new Connection(from, keyIndex(neighbour, data), null, false));
                    }
                }
            }
        }
        addFound(found, data);
    }

    /** Schlüssel einer Map werden über equals verglichen (z. B. zwei gleiche Strings). */
    private static int keyIndex(Object key, GraphData data) {
        if (key == null) {
            return -1;
        }
        for (int i = 0; i < data.keys.size(); i++) {
            if (key.equals(data.keys.get(i))) {
                return i;
            }
        }
        return data.addVertex(key, key);
    }

    /** Ungerichtet, wenn jede Verbindung auch in Gegenrichtung vorkommt; dann wird jede Kante nur einmal gezeigt. */
    private static void addFound(List<Connection> found, GraphData data) {
        boolean symmetric = true;
        for (Connection connection : found) {
            boolean back = false;
            for (Connection other : found) {
                if (other.from() == connection.to() && other.to() == connection.from()) {
                    back = true;
                    break;
                }
            }
            if (!back) {
                symmetric = false;
                break;
            }
        }
        data.directed = !symmetric;
        for (Connection connection : found) {
            int from = connection.from();
            int to = connection.to();
            // unbekannte Knoten, Schleifen und bei ungerichteten Graphen die Rückrichtung weglassen
            if (from < 0 || to < 0 || from == to || (symmetric && from > to)) {
                continue;
            }
            data.addEdge(from, to, connection.weight(), connection.marked());
        }
    }

    /** Für ein Kantenobjekt in einer Nachbarliste: der Knoten, zu dem es führt (nicht der eigene). */
    private static Object outgoingTarget(Object edge, Object from, GraphData data) {
        for (Field field : StructureReader.fields(edge.getClass())) {
            Object value = StructureReader.get(field, edge);
            if (value == null) {
                continue;
            }
            if (value.getClass().isArray() && !value.getClass().getComponentType().isPrimitive()) {
                for (Object element : arrayElements(value, false)) {
                    if (element != from && data.index(element) >= 0) {
                        return element;
                    }
                }
            } else if (value != from && data.index(value) >= 0) {
                return value;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Kanten

    /** Ist k eine Kantenklasse, liefert die Anfrage den Typ ihrer Endpunkte, sonst null. */
    static Class<?> endpointType(Class<?> edgeClass) {
        if (!isUserType(edgeClass)) {
            return null;
        }
        Map<Class<?>, Integer> counts = new IdentityHashMap<>();
        for (Field field : StructureReader.fields(edgeClass)) {
            Class<?> type = field.getType();
            if (type.isArray() && isUserType(type.getComponentType()) && type.getComponentType() != edgeClass) {
                counts.merge(type.getComponentType(), 2, Integer::sum);
            } else if (isUserType(type) && type != edgeClass) {
                counts.merge(type, 1, Integer::sum);
            }
        }
        for (Map.Entry<Class<?>, Integer> entry : counts.entrySet()) {
            if (entry.getValue() == 2) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static Object[] endpoints(Object edge) {
        Class<?> vertexType = endpointType(edge.getClass());
        List<Object> ends = new ArrayList<>();
        for (Field field : StructureReader.fields(edge.getClass())) {
            Object value = StructureReader.get(field, edge);
            if (value == null) {
                continue;
            }
            if (field.getType().isArray() && field.getType().getComponentType() == vertexType) {
                ends.addAll(arrayElements(value, true));
            } else if (field.getType() == vertexType) {
                ends.add(value);
            }
        }
        return ends.size() == 2 && ends.get(0) != null && ends.get(1) != null ? ends.toArray() : null;
    }

    private static boolean isUserType(Class<?> type) {
        return type != null && !type.isPrimitive() && !type.isArray() && !type.getName().startsWith("java.") && type != Object.class;
    }

    /** Das Gewicht: das erste Zahlattribut (bevorzugt mit passendem Namen) oder null. */
    static Double weight(Object edge) {
        Double first = null;
        for (Field field : StructureReader.fields(edge.getClass())) {
            Class<?> type = field.getType();
            boolean isNumber = type == double.class || type == int.class || type == float.class || type == long.class
                || Number.class.isAssignableFrom(type);
            if (!isNumber) {
                continue;
            }
            Object value = StructureReader.get(field, edge);
            if (!(value instanceof Number number)) {
                continue;
            }
            if (StructureReader.nameHint(field.getName(), "weight", "gewicht", "kosten", "cost", "laenge", "länge",
                "distanz", "entfernung", "km")) {
                return number.doubleValue();
            }
            if (first == null) {
                first = number.doubleValue();
            }
        }
        return first;
    }

    /** Die Markierung: ein boolean-Attribut, bevorzugt mit Namen wie mark, markiert, besucht, visited. */
    static boolean isMarked(Object object) {
        if (object == null || object instanceof String || object instanceof Number) {
            return false;
        }
        Boolean first = null;
        for (Field field : StructureReader.fields(object.getClass())) {
            if (field.getType() != boolean.class && field.getType() != Boolean.class) {
                continue;
            }
            Object value = StructureReader.get(field, object);
            boolean marked = Boolean.TRUE.equals(value);
            if (StructureReader.nameHint(field.getName(), "mark", "besucht", "visit", "erledigt", "done")) {
                return marked;
            }
            if (first == null) {
                first = marked;
            }
        }
        return first != null && first;
    }

    // ------------------------------------------------------------------
    // Sammlungen

    /** Die Elemente einer Sammlung (java.util, Feld oder verkettete Liste), sonst null. */
    static List<Object> elements(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Collection<?> collection) {
            return new ArrayList<>(collection);
        }
        if (value.getClass().isArray()) {
            return value.getClass().getComponentType().isPrimitive() ? null : arrayElements(value, false);
        }
        if (value instanceof Map<?, ?> || !isUserType(value.getClass())) {
            return null;
        }
        // eine verkettete Liste wie die Abiturklasse List: hat Zeiger auf Knoten
        boolean linked = false;
        for (Field field : StructureReader.fields(value.getClass())) {
            if (StructureReader.isNodeType(field.getType(), value.getClass()) && field.getType() != value.getClass()) {
                linked = true;
            }
        }
        if (!linked) {
            return null;
        }
        StructureReader.Linear linear = StructureReader.readLinear(value);
        return linear.problem == null ? new ArrayList<>(linear.contents) : null;
    }

    private static List<Object> arrayElements(Object array, boolean keepNulls) {
        List<Object> out = new ArrayList<>();
        int length = Array.getLength(array);
        for (int i = 0; i < length; i++) {
            Object element = Array.get(array, i);
            if (element != null || keepNulls) {
                out.add(element);
            }
        }
        return out;
    }

    private static Object firstNonNull(List<Object> list) {
        for (Object element : list) {
            if (element != null) {
                return element;
            }
        }
        return null;
    }

    static String format(double weight) {
        if (weight == Math.rint(weight) && Math.abs(weight) < 1e9) {
            return String.valueOf((long) weight);
        }
        return String.format(Locale.ROOT, "%.2f", weight).replaceAll("0+$", "");
    }
}
