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
    /** Tiefer liest der Baumleser nicht; so tief ist kein Baum, der noch lesbar auf eine Welt passt. */
    private static final int MAX_TREE_DEPTH = 40;
    /** Längere Beschriftungen werden gekürzt, damit sie in ein Kästchen passen. */
    private static final int MAX_LABEL_LENGTH = 16;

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
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < nodes.size(); i++) {
                text.append(System.identityHashCode(nodes.get(i))).append(':').append(labels.get(i)).append('|');
            }
            text.append(pointers).append(problem);
            return text.toString();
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
    private static List<Object> chain(Object start, Class<?> container, Linear reading) {
        List<Object> out = new ArrayList<>();
        Map<Object, Boolean> seen = new IdentityHashMap<>();
        Object node = start;
        while (node != null && !seen.containsKey(node) && out.size() < MAX_NODES) {
            seen.put(node, true);
            Field next = nextField(node.getClass(), container);
            boolean sentinel = next == null && contentField(node.getClass(), container) == null;
            if (sentinel) {
                reading.endName = node.getClass().getSimpleName(); // Abschlussknoten eines Kompositums
                break;
            }
            out.add(node);
            if (next == null) {
                break;
            }
            reading.nextName = next.getName();
            node = get(next, node);
        }
        return out;
    }

    private static Field nextField(Class<?> nodeClass, Class<?> container) {
        Field found = null;
        for (Field field : fields(nodeClass)) {
            if (isNodeType(field.getType(), container) || isNode(field.getType(), container)) {
                if (found == null || nameHint(field.getName(), "next", "nachfolger", "naechst", "nächst", "succ")) {
                    found = field;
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

    private static TreeNode tree(Object object, Class<?> container, Map<Object, Boolean> seen, int depth, String[] problem) {
        if (object == null || depth > MAX_TREE_DEPTH || seen.containsKey(object) || seen.size() > MAX_NODES) {
            return null;
        }
        seen.put(object, true);
        Field content = contentField(object.getClass(), container);
        List<Field> pointers = pointerFields(object.getClass(), container);
        if (content == null) {
            // Hülle wie BinaryTree (Verweis auf einen Knoten) oder Suchbaum (Verweis auf die Wurzel)
            if (pointers.size() == 1) {
                return tree(get(pointers.get(0), object), container, seen, depth, problem);
            }
            if (pointers.isEmpty()) {
                return null;
            }
            problem[0] = "Der Aufbau von " + object.getClass().getSimpleName() + " wurde nicht erkannt.";
            return null;
        }
        TreeNode node = new TreeNode();
        node.label = label(get(content, object));
        Field left = null;
        Field right = null;
        for (Field field : pointers) {
            String name = field.getName().toLowerCase(Locale.ROOT);
            if (name.contains("parent") || name.contains("vater") || name.contains("eltern") || name.contains("mutter")) {
                continue;
            }
            if (left == null && !nameHint(name, "right", "rechts")) {
                left = field;
            } else if (right == null) {
                right = field;
            }
        }
        if (left != null) {
            Object child = get(left, object);
            node.left = tree(child, container, seen, depth + 1, problem);
            node.leftEmptyTree = child != null && node.left == null;
        }
        if (right != null) {
            Object child = get(right, object);
            node.right = tree(child, container, seen, depth + 1, problem);
            node.rightEmptyTree = child != null && node.right == null;
        }
        return node;
    }

    // ------------------------------------------------------------------
    // Hilfen

    /** Ein Typ gehört zur Struktur, wenn er die Struktur selbst ist, in ihr deklariert ist oder auf seinesgleichen verweist. */
    static boolean isNodeType(Class<?> type, Class<?> container) {
        if (type == null || type.isPrimitive() || type.isArray() || type.getName().startsWith("java.")) {
            return false;
        }
        if (type == container) {
            return true;
        }
        for (Class<?> outer = type; outer != null; outer = outer.getEnclosingClass()) {
            if (outer.getEnclosingClass() == container) {
                return true;
            }
        }
        return referencesOwnKind(type);
    }

    static boolean isNode(Class<?> type, Class<?> container) {
        if (isNodeType(type, container)) {
            return true;
        }
        // z. B. Abschluss im Kompositum: keine eigenen Felder, aber Unterklasse eines Knotentyps
        Class<?> superclass = type == null ? null : type.getSuperclass();
        return superclass != null && superclass != Object.class && isNodeType(superclass, container);
    }

    private static boolean referencesOwnKind(Class<?> type) {
        for (Class<?> declaring = type; declaring != null && declaring != Object.class; declaring = declaring.getSuperclass()) {
            for (Field field : declaring.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Class<?> fieldType = field.getType();
                if (!fieldType.isPrimitive() && fieldType != Object.class && fieldType.isAssignableFrom(type)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<Field> pointerFields(Class<?> nodeClass, Class<?> container) {
        List<Field> out = new ArrayList<>();
        for (Field field : fields(nodeClass)) {
            if (isNodeType(field.getType(), container)) {
                out.add(field);
            }
        }
        return out;
    }

    /** Das Inhaltsattribut eines Knotens: das erste Attribut, das kein Zeiger ist (bevorzugt mit passendem Namen). */
    static Field contentField(Class<?> nodeClass, Class<?> container) {
        Field first = null;
        for (Field field : fields(nodeClass)) {
            if (isNodeType(field.getType(), container) || isNode(field.getType(), container)) {
                continue;
            }
            if (field.isSynthetic() || field.getName().startsWith("this$")) {
                continue;
            }
            if (nameHint(field.getName(), "content", "inhalt", "daten", "data", "wert", "value", "item", "element")) {
                return field;
            }
            if (first == null) {
                first = field;
            }
        }
        return first;
    }

    static Object content(Object node, Class<?> container) {
        Field field = contentField(node.getClass(), container);
        return field == null ? null : get(field, node);
    }

    static List<Field> fields(Class<?> type) {
        List<Field> out = new ArrayList<>();
        for (Class<?> declaring = type; declaring != null && declaring != Object.class; declaring = declaring.getSuperclass()) {
            for (Field field : declaring.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                } catch (RuntimeException e) {
                    continue;
                }
                out.add(field);
            }
        }
        return out;
    }

    static Object get(Field field, Object object) {
        try {
            return field.get(object);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    static String label(Object object) {
        String text;
        try {
            text = hasOwnToString(object) ? String.valueOf(object) : describe(object);
        } catch (RuntimeException | StackOverflowError e) {
            // ein Fehler im toString() der Lernenden, z. B. ein endloser Aufruf von sich selbst
            text = "toString()?";
        }
        return text.length() > MAX_LABEL_LENGTH ? text.substring(0, MAX_LABEL_LENGTH - 1) + "…" : text;
    }

    private static boolean hasOwnToString(Object object) {
        if (object == null) {
            return true;
        }
        try {
            return object.getClass().getMethod("toString").getDeclaringClass() != Object.class;
        } catch (NoSuchMethodException e) {
            return true;
        }
    }

    /**
     * Für Objekte ohne eigenes toString(), z. B. Vertex: statt "Vertex@1b6d3586" eine Kennung wie getID()
     * oder getName(), sonst das erste Text-Attribut, sonst nur der Klassenname.
     */
    private static String describe(Object object) {
        for (String methodName : new String[] {"getID", "getId", "getName", "getBezeichnung", "getTitel", "getTitle"}) {
            try {
                java.lang.reflect.Method method = object.getClass().getMethod(methodName);
                if (method.getParameterCount() == 0) {
                    Object value = method.invoke(object);
                    if (value != null) {
                        return String.valueOf(value);
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // diese Methode gibt es nicht oder sie scheitert: die nächste versuchen
            }
        }
        for (Field field : fields(object.getClass())) {
            if (field.getType() == String.class) {
                Object value = get(field, object);
                if (value != null) {
                    return String.valueOf(value);
                }
            }
        }
        return object.getClass().getSimpleName();
    }

    private static boolean startHint(String name) {
        return nameHint(name, "first", "head", "anfang", "kopf", "top", "front", "start", "erst");
    }

    static boolean nameHint(String name, String... hints) {
        String lowerCase = name.toLowerCase(Locale.ROOT);
        for (String hint : hints) {
            if (lowerCase.contains(hint)) {
                return true;
            }
        }
        return false;
    }
}
