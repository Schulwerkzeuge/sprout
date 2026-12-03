package sprout.viz;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Liest den Aufbau einer verketteten Datenstruktur, ohne sie zu verändern. Intern.
 *
 * <p>Erkannt wird nach der Struktur, nicht nach Namen: Ein Knoten ist ein Objekt einer Klasse, die in der
 * Datenstruktur deklariert ist oder auf ihresgleichen verweist (z. B. {@code next}, {@code nachfolger}).
 * Alle übrigen Attribute eines Knotens gelten als Inhalt. So werden die Abiturklassen aus NRW ebenso
 * gelesen wie Eigenbauten mit deutschen Namen oder Listen mit Abschlussknoten (Kompositum).
 * Namen dienen nur als Hinweis, wenn die Struktur mehrdeutig ist, etwa für den aktuellen Zeiger einer Liste.</p>
 */
final class StructureReader {

    static final int MAX_NODES = 400;

    private StructureReader() {
    }

    /** Ergebnis für lineare Strukturen: Knoten in Reihenfolge, Beschriftungen und benannte Zeiger. */
    static final class Linear {
        final List<Object> nodes = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        /** Die Inhalte selbst (für die Graph-Erkennung), in derselben Reihenfolge wie labels. */
        final List<Object> contents = new ArrayList<>();
        /** Zeigername -> Index in nodes, -1 für null bzw. nicht in der Kette. */
        final Map<String, Integer> pointers = new LinkedHashMap<>();
        String nextName = "next";
        /** Name der Klasse des Abschlussknotens (Kompositum) oder null, wenn die Kette mit null endet. */
        String endName;
        boolean javaCollection;
        boolean truncated;
        String problem;

        String signature() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < nodes.size(); i++) {
                sb.append(System.identityHashCode(nodes.get(i))).append(':').append(labels.get(i)).append('|');
            }
            sb.append(pointers).append(problem);
            return sb.toString();
        }
    }

    /** Ein Knoten eines Baums; leere Teilbäume sind null bzw. als empty markiert. */
    static final class TreeNode {
        String label;
        TreeNode left;
        TreeNode right;
        boolean leftEmptyTree;
        boolean rightEmptyTree;
    }

    // ------------------------------------------------------------------
    // Lineare Strukturen

    /** Liest Stapel, Schlange oder Liste: eine Sammlung aus der Java-Bibliothek oder eine eigene verkettete Struktur. */
    static Linear readLinear(Object root) {
        Linear reading = new Linear();
        if (root == null) {
            reading.problem = "Es wurde keine Datenstruktur übergeben (null).";
        } else if (root instanceof Collection<?> collection) {
            readJavaCollection(collection, reading);
        } else {
            readLinkedStructure(root, reading);
        }
        return reading;
    }

    /** Eine Sammlung aus der Java-Bibliothek (ArrayList, LinkedList, Stack ...): Sie hat keine sichtbaren Knoten. */
    private static void readJavaCollection(Collection<?> collection, Linear reading) {
        reading.javaCollection = true;
        List<Object> items = new ArrayList<>();
        try {
            items.addAll(collection);
        } catch (RuntimeException e) {
            reading.problem = "Die Sammlung ändert sich gerade.";
            return;
        }
        if (collection instanceof java.util.Stack) {
            java.util.Collections.reverse(items); // oben liegt das zuletzt hinzugefügte Element
        }
        for (Object item : items) {
            if (reading.nodes.size() >= MAX_NODES) {
                reading.truncated = true;
                break;
            }
            // das Element selbst steht für den Knoten: So bleibt die Signatur gleich, solange sich nichts ändert
            reading.nodes.add(item);
            reading.labels.add(label(item));
            reading.contents.add(item);
        }
    }

    /** Eine eigene verkettete Struktur wie die Abiturklassen: Knoten, die auf ihren Nachfolger zeigen. */
    private static void readLinkedStructure(Object root, Linear reading) {
        Class<?> container = root.getClass();
        Map<String, Object> pointers = nodePointers(root);
        if (pointers.isEmpty()) {
            reading.problem = "In " + container.getSimpleName() + " wurde kein Verweis auf Knoten gefunden. "
                + "Ist das eine verkettete Struktur?";
            return;
        }
        reading.nodes.addAll(longestChain(pointers, container, reading));
        if (reading.nodes.size() >= MAX_NODES) {
            reading.truncated = true;
        }
        Map<Object, Integer> indexOfNode = new IdentityHashMap<>();
        for (int i = 0; i < reading.nodes.size(); i++) {
            Object node = reading.nodes.get(i);
            Object content = content(node, container);
            reading.contents.add(content);
            reading.labels.add(label(content));
            indexOfNode.put(node, i);
        }
        for (Map.Entry<String, Object> pointer : pointers.entrySet()) {
            Object node = pointer.getValue();
            reading.pointers.put(pointer.getKey(), node == null ? -1 : indexOfNode.getOrDefault(node, -1));
        }
    }

    /** Alle Attribute der Struktur, die auf einen Knoten zeigen (oder zeigen könnten, wenn sie gerade null sind). */
    private static Map<String, Object> nodePointers(Object root) {
        Class<?> container = root.getClass();
        Map<String, Object> pointers = new LinkedHashMap<>();
        for (Field field : fields(container)) {
            Object value = get(field, root);
            boolean pointsToNode = value != null ? isNode(value.getClass(), container) : isNodeType(field.getType(), container);
            if (pointsToNode) {
                pointers.put(field.getName(), value);
            }
        }
        return pointers;
    }

    /**
     * Der Anfang der Struktur ist der Zeiger, von dem aus die längste Kette erreichbar ist; bei Gleichstand
     * gewinnt einer, der wie ein Anfang heißt (first, head ...). Setzt auch reading.endName passend zur Kette.
     */
    private static List<Object> longestChain(Map<String, Object> pointers, Class<?> container, Linear reading) {
        List<Object> longest = List.of();
        String longestName = null;
        String longestEnd = null;
        for (Map.Entry<String, Object> pointer : pointers.entrySet()) {
            reading.endName = null;
            List<Object> chain = chain(pointer.getValue(), container, reading);
            boolean isFirst = longestName == null;
            boolean longer = chain.size() > longest.size();
            boolean sameLengthButBetterName = !isFirst && chain.size() == longest.size()
                && startHint(pointer.getKey()) && !startHint(longestName);
            if (isFirst || longer || sameLengthButBetterName) {
                longest = chain;
                longestName = pointer.getKey();
                longestEnd = reading.endName;
            }
        }
        reading.endName = longestEnd;
        return longest;
    }

    /** Folgt dem Nachfolger-Zeiger bis null, zu einem Abschlussknoten oder einem schon besuchten Knoten. */
    private static List<Object> chain(Object start, Class<?> container, Linear r) {
        List<Object> out = new ArrayList<>();
        Map<Object, Boolean> seen = new IdentityHashMap<>();
        Object n = start;
        while (n != null && !seen.containsKey(n) && out.size() < MAX_NODES) {
            seen.put(n, true);
            Field next = nextField(n.getClass(), container);
            boolean sentinel = next == null && contentField(n.getClass(), container) == null;
            if (sentinel) {
                r.endName = n.getClass().getSimpleName(); // Abschlussknoten eines Kompositums
                break;
            }
            out.add(n);
            if (next == null) {
                break;
            }
            r.nextName = next.getName();
            n = get(next, n);
        }
        return out;
    }

    private static Field nextField(Class<?> nodeClass, Class<?> container) {
        Field found = null;
        for (Field f : fields(nodeClass)) {
            if (isNodeType(f.getType(), container) || isNode(f.getType(), container)) {
                if (found == null || nameHint(f.getName(), "next", "nachfolger", "naechst", "nächst", "succ")) {
                    found = f;
                }
            }
        }
        return found;
    }

    // ------------------------------------------------------------------
    // Bäume

    /** Liest einen Baum; liefert null für einen leeren Baum. */
    static TreeNode readTree(Object root, String[] problem) {
        if (root == null) {
            problem[0] = "Es wurde kein Baum übergeben (null).";
            return null;
        }
        return tree(root, root.getClass(), new IdentityHashMap<>(), 0, problem);
    }

    private static TreeNode tree(Object o, Class<?> container, Map<Object, Boolean> seen, int depth, String[] problem) {
        if (o == null || depth > 40 || seen.containsKey(o) || seen.size() > MAX_NODES) {
            return null;
        }
        seen.put(o, true);
        Field content = contentField(o.getClass(), container);
        List<Field> pointers = pointerFields(o.getClass(), container);
        if (content == null) {
            // Hülle wie BinaryTree (Verweis auf einen Knoten) oder Suchbaum (Verweis auf die Wurzel)
            if (pointers.size() == 1) {
                return tree(get(pointers.get(0), o), container, seen, depth, problem);
            }
            if (pointers.isEmpty()) {
                return null;
            }
            problem[0] = "Der Aufbau von " + o.getClass().getSimpleName() + " wurde nicht erkannt.";
            return null;
        }
        TreeNode t = new TreeNode();
        t.label = label(get(content, o));
        Field left = null;
        Field right = null;
        for (Field f : pointers) {
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (n.contains("parent") || n.contains("vater") || n.contains("eltern") || n.contains("mutter")) {
                continue;
            }
            if (left == null && !nameHint(n, "right", "rechts")) {
                left = f;
            } else if (right == null) {
                right = f;
            }
        }
        if (left != null) {
            Object v = get(left, o);
            t.left = tree(v, container, seen, depth + 1, problem);
            t.leftEmptyTree = v != null && t.left == null;
        }
        if (right != null) {
            Object v = get(right, o);
            t.right = tree(v, container, seen, depth + 1, problem);
            t.rightEmptyTree = v != null && t.right == null;
        }
        return t;
    }

    // ------------------------------------------------------------------
    // Hilfen

    /** Ein Typ gehört zur Struktur, wenn er die Struktur selbst ist, in ihr deklariert ist oder auf seinesgleichen verweist. */
    static boolean isNodeType(Class<?> k, Class<?> container) {
        if (k == null || k.isPrimitive() || k.isArray() || k.getName().startsWith("java.")) {
            return false;
        }
        if (k == container) {
            return true;
        }
        for (Class<?> c = k; c != null; c = c.getEnclosingClass()) {
            if (c.getEnclosingClass() == container) {
                return true;
            }
        }
        return referencesOwnKind(k);
    }

    static boolean isNode(Class<?> k, Class<?> container) {
        if (isNodeType(k, container)) {
            return true;
        }
        // z. B. Abschluss im Kompositum: keine eigenen Felder, aber Unterklasse eines Knotentyps
        Class<?> s = k == null ? null : k.getSuperclass();
        return s != null && s != Object.class && isNodeType(s, container);
    }

    private static boolean referencesOwnKind(Class<?> k) {
        for (Class<?> c = k; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                Class<?> t = f.getType();
                if (!t.isPrimitive() && t != Object.class && t.isAssignableFrom(k)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<Field> pointerFields(Class<?> nodeClass, Class<?> container) {
        List<Field> out = new ArrayList<>();
        for (Field f : fields(nodeClass)) {
            if (isNodeType(f.getType(), container)) {
                out.add(f);
            }
        }
        return out;
    }

    /** Das Inhaltsattribut eines Knotens: das erste Attribut, das kein Zeiger ist (bevorzugt mit passendem Namen). */
    static Field contentField(Class<?> nodeClass, Class<?> container) {
        Field first = null;
        for (Field f : fields(nodeClass)) {
            if (isNodeType(f.getType(), container) || isNode(f.getType(), container)) {
                continue;
            }
            if (f.isSynthetic() || f.getName().startsWith("this$")) {
                continue;
            }
            if (nameHint(f.getName(), "content", "inhalt", "daten", "data", "wert", "value", "item", "element")) {
                return f;
            }
            if (first == null) {
                first = f;
            }
        }
        return first;
    }

    static Object content(Object node, Class<?> container) {
        Field f = contentField(node.getClass(), container);
        return f == null ? null : get(f, node);
    }

    static List<Field> fields(Class<?> k) {
        List<Field> out = new ArrayList<>();
        for (Class<?> c = k; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                } catch (RuntimeException e) {
                    continue;
                }
                out.add(f);
            }
        }
        return out;
    }

    static Object get(Field f, Object o) {
        try {
            return f.get(o);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    static String label(Object o) {
        String s;
        try {
            s = hasOwnToString(o) ? String.valueOf(o) : describe(o);
        } catch (RuntimeException e) {
            s = "?";
        }
        return s.length() > 16 ? s.substring(0, 15) + "…" : s;
    }

    private static boolean hasOwnToString(Object o) {
        if (o == null) {
            return true;
        }
        try {
            return o.getClass().getMethod("toString").getDeclaringClass() != Object.class;
        } catch (NoSuchMethodException e) {
            return true;
        }
    }

    /**
     * Für Objekte ohne eigenes toString(), z. B. Vertex: statt "Vertex@1b6d3586" eine Kennung wie getID()
     * oder getName(), sonst das erste Text-Attribut, sonst nur der Klassenname.
     */
    private static String describe(Object o) {
        for (String m : new String[] {"getID", "getId", "getName", "getBezeichnung", "getTitel", "getTitle"}) {
            try {
                java.lang.reflect.Method method = o.getClass().getMethod(m);
                if (method.getParameterCount() == 0) {
                    Object v = method.invoke(o);
                    if (v != null) {
                        return String.valueOf(v);
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // diese Methode gibt es nicht oder sie scheitert: die nächste versuchen
            }
        }
        for (Field f : fields(o.getClass())) {
            if (f.getType() == String.class) {
                Object v = get(f, o);
                if (v != null) {
                    return String.valueOf(v);
                }
            }
        }
        return o.getClass().getSimpleName();
    }

    private static boolean startHint(String name) {
        return nameHint(name, "first", "head", "anfang", "kopf", "top", "front", "start", "erst");
    }

    static boolean nameHint(String name, String... hints) {
        String n = name.toLowerCase(Locale.ROOT);
        for (String h : hints) {
            if (n.contains(h)) {
                return true;
            }
        }
        return false;
    }
}
