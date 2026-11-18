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

        void addEdge(int a, int b, Double w, boolean mark) {
            if (a < 0 || b < 0) {
                return;
            }
            edges.add(new int[] {a, b});
            weights.add(w);
            edgeMarked.add(mark);
        }

        /** Sind alle Gewichte gleich (oder fehlen), werden sie nicht angezeigt. */
        boolean weighted() {
            Double first = null;
            for (Double w : weights) {
                if (w == null) {
                    continue;
                }
                if (first == null) {
                    first = w;
                } else if (!first.equals(w)) {
                    return true;
                }
            }
            return first != null && edges.size() == 1 && first != 1.0 && first != 0.0;
        }

        String signature() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < keys.size(); i++) {
                sb.append(System.identityHashCode(keys.get(i))).append(labels.get(i)).append(marked.get(i) ? '*' : ' ');
            }
            sb.append('|');
            for (int i = 0; i < edges.size(); i++) {
                sb.append(edges.get(i)[0]).append('-').append(edges.get(i)[1]).append(':').append(weights.get(i))
                    .append(edgeMarked.get(i) ? '*' : ' ');
            }
            return sb.append(directed).append(problem).toString();
        }
    }

    static GraphData read(Object g) {
        GraphData d = new GraphData();
        if (g == null) {
            d.problem = "Es wurde kein Graph übergeben (null).";
            return d;
        }
        try {
            if (g instanceof Map<?, ?> m) {
                readMap(m, d);
                d.storage = "Map von Knoten auf Nachbarn";
                return d;
            }
            if (isMatrix(g)) {
                readMatrix(g, null, null, d);
                return d;
            }
            List<Object> direct = elements(g);
            if (direct != null) {
                readVertexCollection(direct, d);
                d.storage = "Sammlung von Knoten mit Nachbarlisten";
                return d;
            }
            readObject(g, d);
        } catch (RuntimeException e) {
            d.problem = "Der Graph ändert sich gerade.";
        }
        return d;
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

    static boolean isMatrix(Object v) {
        if (v == null || !v.getClass().isArray()) {
            return false;
        }
        Class<?> row = v.getClass().getComponentType();
        if (!row.isArray() || !(row.getComponentType().isPrimitive() || Number.class.isAssignableFrom(row.getComponentType())
            || row.getComponentType() == Boolean.class)) {
            return false;
        }
        int n = Array.getLength(v);
        for (int i = 0; i < n; i++) {
            Object r = Array.get(v, i);
            if (r == null || Array.getLength(r) != n) {
                return false;
            }
        }
        return n > 0;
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
    static Double cell(Object m, int i, int j) {
        Object v = Array.get(Array.get(m, i), j);
        if (v instanceof Boolean b) {
            return b ? 1.0 : null;
        }
        if (!(v instanceof Number num)) {
            return null;
        }
        double x = num.doubleValue();
        if (x <= 0 || Double.isNaN(x) || Double.isInfinite(x) || x >= Integer.MAX_VALUE) {
            return null;
        }
        return x;
    }

    // ------------------------------------------------------------------
    // Nachbarlisten und Map

    private static void readVertexCollection(List<Object> vertices, GraphData d) {
        for (Object v : vertices) {
            if (v != null) {
                d.addVertex(v, v);
            }
        }
        List<Object[]> found = new ArrayList<>();
        for (int i = 0; i < d.keys.size(); i++) {
            Object v = d.keys.get(i);
            for (Field f : StructureReader.fields(v.getClass())) {
                Object val = StructureReader.get(f, v);
                if (val == null || val instanceof String || val == v) {
                    continue;
                }
                List<Object> items = elements(val);
                if (items == null) {
                    continue;
                }
                for (Object item : items) {
                    if (item == null) {
                        continue;
                    }
                    int j = d.index(item);
                    if (j >= 0) {
                        found.add(new Object[] {i, j, null, false}); // Nachbar direkt
                    } else {
                        Object target = outgoingTarget(item, v, d);
                        if (target != null) {
                            found.add(new Object[] {i, d.index(target), weight(item), isMarked(item)});
                        }
                    }
                }
            }
        }
        addFound(found, d);
    }

    private static void readMap(Map<?, ?> m, GraphData d) {
        List<Map.Entry<?, ?>> entries = new ArrayList<>(m.entrySet());
        for (Map.Entry<?, ?> e : entries) {
            d.addVertex(e.getKey(), e.getKey());
        }
        List<Object[]> found = new ArrayList<>();
        for (Map.Entry<?, ?> e : entries) {
            int i = d.index(e.getKey());
            Object val = e.getValue();
            if (val instanceof Map<?, ?> inner) {
                for (Map.Entry<?, ?> n : new ArrayList<>(inner.entrySet())) {
                    int j = keyIndex(n.getKey(), d);
                    Double w = n.getValue() instanceof Number num ? num.doubleValue() : null;
                    found.add(new Object[] {i, j, w, false});
                }
            } else {
                List<Object> items = elements(val);
                if (items != null) {
                    for (Object n : items) {
                        found.add(new Object[] {i, keyIndex(n, d), null, false});
                    }
                }
            }
        }
        addFound(found, d);
    }

    /** Schlüssel einer Map werden über equals verglichen (z. B. zwei gleiche Strings). */
    private static int keyIndex(Object k, GraphData d) {
        if (k == null) {
            return -1;
        }
        for (int i = 0; i < d.keys.size(); i++) {
            if (k.equals(d.keys.get(i))) {
                return i;
            }
        }
        return d.addVertex(k, k);
    }

    /** Ungerichtet, wenn jede Verbindung auch in Gegenrichtung vorkommt; dann wird jede Kante nur einmal gezeigt. */
    private static void addFound(List<Object[]> found, GraphData d) {
        boolean symmetric = true;
        for (Object[] f : found) {
            boolean back = false;
            for (Object[] g : found) {
                if (g[0].equals(f[1]) && g[1].equals(f[0])) {
                    back = true;
                    break;
                }
            }
            if (!back) {
                symmetric = false;
                break;
            }
        }
        d.directed = !symmetric;
        for (Object[] f : found) {
            int a = (Integer) f[0];
            int b = (Integer) f[1];
            if (a < 0 || b < 0 || a == b || (symmetric && a > b)) {
                continue;
            }
            d.addEdge(a, b, (Double) f[2], (Boolean) f[3]);
        }
    }

    /** Für ein Kantenobjekt in einer Nachbarliste: der Knoten, zu dem es führt (nicht der eigene). */
    private static Object outgoingTarget(Object edge, Object from, GraphData d) {
        for (Field f : StructureReader.fields(edge.getClass())) {
            Object v = StructureReader.get(f, edge);
            if (v == null) {
                continue;
            }
            if (v.getClass().isArray() && !v.getClass().getComponentType().isPrimitive()) {
                for (Object o : arrayElements(v, false)) {
                    if (o != from && d.index(o) >= 0) {
                        return o;
                    }
                }
            } else if (v != from && d.index(v) >= 0) {
                return v;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Kanten

    /** Ist k eine Kantenklasse, liefert die Anfrage den Typ ihrer Endpunkte, sonst null. */
    static Class<?> endpointType(Class<?> k) {
        if (!isUserType(k)) {
            return null;
        }
        Map<Class<?>, Integer> counts = new IdentityHashMap<>();
        for (Field f : StructureReader.fields(k)) {
            Class<?> t = f.getType();
            if (t.isArray() && isUserType(t.getComponentType()) && t.getComponentType() != k) {
                counts.merge(t.getComponentType(), 2, Integer::sum);
            } else if (isUserType(t) && t != k) {
                counts.merge(t, 1, Integer::sum);
            }
        }
        for (Map.Entry<Class<?>, Integer> e : counts.entrySet()) {
            if (e.getValue() == 2) {
                return e.getKey();
            }
        }
        return null;
    }

    private static Object[] endpoints(Object edge) {
        Class<?> vt = endpointType(edge.getClass());
        List<Object> ends = new ArrayList<>();
        for (Field f : StructureReader.fields(edge.getClass())) {
            Object v = StructureReader.get(f, edge);
            if (v == null) {
                continue;
            }
            if (f.getType().isArray() && f.getType().getComponentType() == vt) {
                ends.addAll(arrayElements(v, true));
            } else if (f.getType() == vt) {
                ends.add(v);
            }
        }
        return ends.size() == 2 && ends.get(0) != null && ends.get(1) != null ? ends.toArray() : null;
    }

    private static boolean isUserType(Class<?> k) {
        return k != null && !k.isPrimitive() && !k.isArray() && !k.getName().startsWith("java.") && k != Object.class;
    }

    /** Das Gewicht: das erste Zahlattribut (bevorzugt mit passendem Namen) oder null. */
    static Double weight(Object o) {
        Double first = null;
        for (Field f : StructureReader.fields(o.getClass())) {
            Class<?> t = f.getType();
            boolean number = t == double.class || t == int.class || t == float.class || t == long.class
                || Number.class.isAssignableFrom(t);
            if (!number) {
                continue;
            }
            Object v = StructureReader.get(f, o);
            if (!(v instanceof Number n)) {
                continue;
            }
            if (StructureReader.nameHint(f.getName(), "weight", "gewicht", "kosten", "cost", "laenge", "länge",
                "distanz", "entfernung", "km")) {
                return n.doubleValue();
            }
            if (first == null) {
                first = n.doubleValue();
            }
        }
        return first;
    }

    /** Die Markierung: ein boolean-Attribut, bevorzugt mit Namen wie mark, markiert, besucht, visited. */
    static boolean isMarked(Object o) {
        if (o == null || o instanceof String || o instanceof Number) {
            return false;
        }
        Boolean first = null;
        for (Field f : StructureReader.fields(o.getClass())) {
            if (f.getType() != boolean.class && f.getType() != Boolean.class) {
                continue;
            }
            Object v = StructureReader.get(f, o);
            boolean b = Boolean.TRUE.equals(v);
            if (StructureReader.nameHint(f.getName(), "mark", "besucht", "visit", "erledigt", "done")) {
                return b;
            }
            if (first == null) {
                first = b;
            }
        }
        return first != null && first;
    }

    // ------------------------------------------------------------------
    // Sammlungen

    /** Die Elemente einer Sammlung (java.util, Feld oder verkettete Liste), sonst null. */
    static List<Object> elements(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Collection<?> c) {
            return new ArrayList<>(c);
        }
        if (v.getClass().isArray()) {
            return v.getClass().getComponentType().isPrimitive() ? null : arrayElements(v, false);
        }
        if (v instanceof Map<?, ?> || !isUserType(v.getClass())) {
            return null;
        }
        // eine verkettete Liste wie die Abiturklasse List: hat Zeiger auf Knoten
        boolean linked = false;
        for (Field f : StructureReader.fields(v.getClass())) {
            if (StructureReader.isNodeType(f.getType(), v.getClass()) && f.getType() != v.getClass()) {
                linked = true;
            }
        }
        if (!linked) {
            return null;
        }
        StructureReader.Linear r = StructureReader.readLinear(v);
        return r.problem == null ? new ArrayList<>(r.contents) : null;
    }

    private static List<Object> arrayElements(Object a, boolean keepNulls) {
        List<Object> out = new ArrayList<>();
        int n = Array.getLength(a);
        for (int i = 0; i < n; i++) {
            Object o = Array.get(a, i);
            if (o != null || keepNulls) {
                out.add(o);
            }
        }
        return out;
    }

    private static Object firstNonNull(List<Object> l) {
        for (Object o : l) {
            if (o != null) {
                return o;
            }
        }
        return null;
    }

    static String format(double w) {
        if (w == Math.rint(w) && Math.abs(w) < 1e9) {
            return String.valueOf((long) w);
        }
        return String.format(Locale.ROOT, "%.2f", w).replaceAll("0+$", "");
    }
}
