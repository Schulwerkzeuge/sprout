package sprout.viz;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Tests der Strukturerkennung. Die Testklassen (Nachbau der Abiturklassen und Eigenbauten) liegen im
 * Standardpaket und werden deshalb über ihren Namen geladen.
 */
public final class VizTests {

    private static int passed;
    private static final List<String> FAILED = new ArrayList<>();

    public static void main(String[] args) {
        test("Stack (NRW-Schnittstelle): oben zuerst", () -> {
            Object s = make("Stack");
            call(s, "push", "A");
            call(s, "push", "B");
            call(s, "push", "C");
            StructureReader.Linear r = StructureReader.readLinear(s);
            check(r.labels.equals(List.of("C", "B", "A")), r.labels.toString());
            check(r.pointers.get("head") == 0, r.pointers.toString());
        });
        test("Queue: vorne zuerst, head und tail erkannt", () -> {
            Object q = make("Queue");
            for (String x : new String[] {"1", "2", "3"}) {
                call(q, "enqueue", x);
            }
            call(q, "dequeue");
            StructureReader.Linear r = StructureReader.readLinear(q);
            check(r.labels.equals(List.of("2", "3")), r.labels.toString());
            check(r.pointers.get("head") == 0 && r.pointers.get("tail") == 1, r.pointers.toString());
            check(r.nextName.equals("nextNode"), r.nextName);
        });
        test("List: aktuelles Element und fehlender Zugriff", () -> {
            Object l = make("List");
            for (int i = 1; i <= 4; i++) {
                call(l, "append", i * 10);
            }
            call(l, "toFirst");
            call(l, "next");
            StructureReader.Linear r = StructureReader.readLinear(l);
            check(LinearDrawer.currentIndex(r) == 1, r.pointers.toString());
            call(l, "toLast");
            call(l, "next");
            r = StructureReader.readLinear(l);
            check(LinearDrawer.currentIndex(r) == -1, "kein Zugriff: " + r.pointers);
            check(r.labels.equals(List.of("10", "20", "30", "40")), r.labels.toString());
        });
        test("Leere Strukturen", () -> {
            check(StructureReader.readLinear(make("Queue")).nodes.isEmpty(), "Queue leer");
            String[] p = new String[1];
            check(StructureReader.readTree(make("BinaryTree"), p) == null && p[0] == null, "Baum leer");
        });
        test("BinaryTree: Struktur und leere Teilbäume", () -> {
            Object leaf = make("BinaryTree", "B");
            Object t = make("BinaryTree", "A");
            call(t, "setLeftTree", leaf);
            String[] p = new String[1];
            StructureReader.TreeNode root = StructureReader.readTree(t, p);
            check(root != null && root.label.equals("A") && root.left.label.equals("B") && root.right == null, "Struktur");
            check(root.rightEmptyTree && root.left.leftEmptyTree, "leere Teilbäume erkannt");
        });
        test("Eigenbau mit deutschen Namen", () -> {
            Object s = make("Schlange");
            call(s, "hinten", (Object) "x");
            call(s, "hinten", (Object) "y");
            StructureReader.Linear r = StructureReader.readLinear(s);
            check(r.labels.equals(List.of("x", "y")) && r.pointers.get("ende") == 1, r.labels + " " + r.pointers);
        });
        test("Kompositum mit Abschlussknoten", () -> {
            Object k = make("Kompositum");
            call(k, "vorne", (Object) "b");
            call(k, "vorne", (Object) "a");
            StructureReader.Linear r = StructureReader.readLinear(k);
            check(r.labels.equals(List.of("a", "b")), r.labels.toString());
            check("Abschluss".equals(r.endName), "Ende: " + r.endName);
        });
        test("Suchbaum mit Wurzel und Knoten", () -> {
            Object b = make("Suchbaum");
            for (int x : new int[] {5, 3, 8, 4}) {
                call(b, "einfuegen", x);
            }
            String[] p = new String[1];
            StructureReader.TreeNode r = StructureReader.readTree(b, p);
            check(r.label.equals("5") && r.left.label.equals("3") && r.left.right.label.equals("4") && r.right.label.equals("8"),
                "Suchbaum");
        });
        test("Java-Sammlungen ohne Hineinschauen", () -> {
            java.util.Stack<String> st = new java.util.Stack<>();
            st.push("1");
            st.push("2");
            StructureReader.Linear r = StructureReader.readLinear(st);
            check(r.javaCollection && r.labels.equals(List.of("2", "1")), r.labels.toString());
        });
        test("Objekte ohne toString() bekommen einen lesbaren Namen", () -> {
            Object o = Class.forName("Ort").getConstructor(String.class).newInstance("Köln");
            check(StructureReader.label(o).equals("Köln"), StructureReader.label(o));
            check(StructureReader.label(new Object()).equals("Object"), StructureReader.label(new Object()));
        });
        test("Ring statt Kette: kein Endlosdurchlauf", () -> {
            Object l = make("List");
            call(l, "append", "a");
            call(l, "append", "b");
            Object first = field(l, "first");
            Object last = field(l, "last");
            Field next = last.getClass().getDeclaredField("next");
            next.setAccessible(true);
            next.set(last, first);
            StructureReader.Linear r = StructureReader.readLinear(l);
            check(r.labels.size() == 2, r.labels.toString());
        });
        test("Graph (NRW): Knoten, Kanten, Gewichte und Markierungen", () -> {
            Object netz = make("Streckennetz");
            for (String o : new String[] {"Köln", "Bonn", "Aachen", "Essen"}) {
                call(netz, "ortHinzufuegen", o);
            }
            call(netz, "streckeHinzufuegen", "Köln", "Bonn", 28.0);
            call(netz, "streckeHinzufuegen", "Köln", "Aachen", 70.0);
            call(netz, "erreichbareMarkieren", "Bonn");
            GraphReader.GraphData d = GraphReader.read(field(netz, "netz"));
            check(d.problem == null && d.labels.equals(List.of("Köln", "Bonn", "Aachen", "Essen")), d.labels + " " + d.problem);
            check(d.edges.size() == 2 && d.weights.equals(List.of(28.0, 70.0)) && !d.directed, d.weights.toString());
            check(d.marked.equals(List.of(true, true, true, false)), "Markierung " + d.marked);
            check(d.edgeMarked.equals(List.of(true, true)), "Kantenmarkierung " + d.edgeMarked);
            check(d.storage.equals("Kantenliste (vertices, edges)"), d.storage);
        });
        test("Graph lesen verändert das aktuelle Element der inneren Listen nicht", () -> {
            Object g = make("Graph");
            for (String o : new String[] {"A", "B", "C"}) {
                call(g, "addVertex", Class.forName("Vertex").getConstructor(String.class).newInstance(o));
            }
            Object liste = field(g, "vertices");
            call(liste, "toFirst");
            call(liste, "next");
            Object vorher = field(liste, "current");
            GraphReader.read(g);
            check(field(liste, "current") == vorher, "current wurde verändert");
        });
        test("Graph ohne Kanten und leerer Graph", () -> {
            Object g = make("Graph");
            check(GraphReader.read(g).keys.isEmpty(), "leer");
            call(g, "addVertex", Class.forName("Vertex").getConstructor(String.class).newInstance("X"));
            GraphReader.GraphData d = GraphReader.read(g);
            check(d.labels.equals(List.of("X")) && d.edges.isEmpty(), d.labels.toString());
        });
        test("Adjazenzmatrix mit Namen, fester Feldgröße und besucht[]", () -> {
            Object s = make("Strassennetz");
            for (String o : new String[] {"Hamm", "Unna", "Soest"}) {
                call(s, "ort", o);
            }
            call(s, "strasse", "Hamm", "Unna", 18);
            call(s, "strasse", "Unna", "Soest", 31);
            call(s, "besuche", "Unna");
            GraphReader.GraphData d = GraphReader.read(s);
            check(d.labels.equals(List.of("Hamm", "Unna", "Soest")), d.labels.toString());
            check(d.edges.size() == 2 && !d.directed && d.matrixStored, d.edges.size() + " " + d.directed);
            check(d.weights.equals(List.of(18.0, 31.0)) && d.marked.equals(List.of(false, true, false)), d.weights + " " + d.marked);
        });
        test("Nachbarlisten in den Knoten (Eigenbau)", () -> {
            Object w = make("Wegenetz");
            Object a = call(w, "neu", "A");
            Object b = call(w, "neu", "B");
            Object c = call(w, "neu", "C");
            call(a, "verbinde", b);
            call(b, "verbinde", c);
            call(c, "besuche", b);
            GraphReader.GraphData d = GraphReader.read(w);
            check(d.labels.equals(List.of("A", "B", "C")) && d.edges.size() == 2 && !d.directed,
                d.labels + " " + d.edges.size() + " " + d.directed);
            check(d.marked.equals(List.of(false, false, true)), d.marked.toString());
        });
        test("Map als gerichteter Graph", () -> {
            java.util.Map<String, java.util.List<String>> m = new java.util.LinkedHashMap<>();
            m.put("x", new java.util.ArrayList<>(List.of("y")));
            m.put("y", new java.util.ArrayList<>(List.of("z")));
            m.put("z", new java.util.ArrayList<>());
            GraphReader.GraphData d = GraphReader.read(m);
            check(d.directed && d.edges.size() == 2 && d.labels.equals(List.of("x", "y", "z")), d.labels + " " + d.directed);
            int[][] matrix = {{0, 1}, {0, 0}};
            check(GraphReader.read(matrix).directed, "unsymmetrische Matrix");
        });
        test("GraphView: place() gilt, Markieren bewegt nichts, neue Knoten finden Platz", () -> {
            new sprout.World(800, 600);
            Object g = make("Graph");
            Class<?> vk = Class.forName("Vertex");
            Object a = vk.getConstructor(String.class).newInstance("A");
            Object b = vk.getConstructor(String.class).newInstance("B");
            call(g, "addVertex", a);
            call(g, "addVertex", b);
            call(g, "addEdge", Class.forName("Edge").getConstructor(vk, vk, double.class).newInstance(a, b, 5.0));
            GraphView v = new GraphView(g);
            v.place("A", 100, 100);
            v.refresh();
            v.settle();
            double[] pa = v.positionOf("A").clone();
            check(pa[0] == 100 - 400 && pa[1] == 100 - 300, "place: " + pa[0] + "," + pa[1]);
            for (String id : new String[] {"C", "D", "E"}) {
                call(g, "addVertex", vk.getConstructor(String.class).newInstance(id));
            }
            v.refresh();
            v.settle();
            v.refresh();
            double[] pb = v.positionOf("B").clone();
            check(java.util.Arrays.equals(pa, v.positionOf("A")), "A ist verrutscht");
            double[] pc = v.positionOf("C");
            double[] pd = v.positionOf("D");
            check(pc != null && pd != null && Math.hypot(pc[0] - pd[0], pc[1] - pd[1]) > 40, "neue Knoten überlappen");
            call(g, "setAllVertexMarks", true);
            v.refresh();
            v.refresh();
            check(java.util.Arrays.equals(pb, v.positionOf("B")), "Markieren hat B bewegt");
            v.showDetails(true);
            v.refresh();
            check(v.size() > 25, "Matrix gezeichnet: " + v.size());
        });

        test("QueryResult: Tabelle mit Spaltennamen und -typen", () -> {
            Object r = queryResult(new String[][] {{"1", "Momo"}, {"2", null}}, new String[] {"id", "titel"},
                new String[] {"INTEGER", "TEXT"});
            DatabaseView.Snapshot s = DatabaseView.read(r);
            check(s.problem == null && s.isResultOnly && s.data.length == 2, "gelesen: " + s.problem);
            check(java.util.Arrays.equals(s.names, new String[] {"id", "titel"}), "Namen " + java.util.Arrays.toString(s.names));
            check(java.util.Arrays.equals(s.types, new String[] {"INTEGER", "TEXT"}), "Typen " + java.util.Arrays.toString(s.types));
        });
        test("DatabaseConnector: Fehlermeldung und aktuelles Ergebnis", () -> {
            Object db = Class.forName("DatabaseConnector")
                .getConstructor(String.class, int.class, String.class, String.class, String.class)
                .newInstance("", 0, "/gibt/es/nicht.db", "", "");
            DatabaseView.Snapshot s = DatabaseView.read(db);
            check(s.problem == null && s.data == null && s.message != null, "ohne Treiber: Meldung erwartet, war " + s.message);
            Field f = db.getClass().getDeclaredField("currentQueryResult");
            f.setAccessible(true);
            f.set(db, queryResult(new String[][] {{"Ada"}}, new String[] {"name"}, new String[] {"TEXT"}));
            s = DatabaseView.read(db);
            check(s.data != null && s.data[0][0].equals("Ada") && s.names[0].equals("name"), "Ergebnis gelesen");
            new sprout.World(800, 600);
            DatabaseView v = new DatabaseView(db);
            v.refresh();
            int inhalt = v.size();
            v.showDetails(true);
            v.refresh();
            check(inhalt > 5 && v.size() > inhalt, "gezeichnet: " + inhalt + " / " + v.size());
        });

        test("Java-Sammlung: unverändert gelesen ergibt dieselbe Signatur (kein Neuzeichnen in jedem Bild)", () -> {
            java.util.List<Object> liste = new java.util.ArrayList<>(java.util.Arrays.asList("a", null, 3));
            String erste = StructureReader.readLinear(liste).signature();
            check(erste.equals(StructureReader.readLinear(liste).signature()), "Signatur schwankt");
            liste.add("b");
            check(!erste.equals(StructureReader.readLinear(liste).signature()), "Änderung nicht bemerkt");
        });
        test("Mithörer: reicht weiter, zählt mit und hält auf Wunsch an", () -> {
            new sprout.World(900, 600);
            int serverPort = freePort();
            int viewPort = freePort();
            Object server = Class.forName("ChatServer").getConstructor(int.class).newInstance(serverPort);
            NetworkView v = new NetworkView(viewPort, serverPort);
            Class<?> ck = Class.forName("ChatClient");
            Object ada = ck.getConstructor(String.class, int.class).newInstance("localhost", viewPort);
            Object ben = ck.getConstructor(String.class, int.class).newInstance("localhost", viewPort);
            call(ada, "anmelden", "Ada");
            waitFor(() -> ((Integer) call(ada, "anzahlEmpfangen")) >= 2);
            call(ben, "anmelden", "Ben");
            call(ada, "sagen", "Hallo");
            // Ada: OK, NEU:Ada, NEU:Ben, VON:Ada:Hallo
            waitFor(() -> ((Integer) call(ada, "anzahlEmpfangen")) >= 4);
            check(((Integer) call(ada, "anzahlEmpfangen")) == 4, "Ada hat " + call(ada, "anzahlEmpfangen"));
            check(v.getMessageCount() >= 9, "mitgezählt: " + v.getMessageCount());
            // Ben: OK, NEU:Ben, VON:Ada:Hallo – erst wenn alles angekommen ist, ist nichts mehr unterwegs
            waitFor(() -> ((Integer) call(ben, "anzahlEmpfangen")) >= 3);
            v.setHolding(true);
            int vorher = (Integer) call(ben, "anzahlEmpfangen");
            call(ben, "sagen", "Wartet");
            Thread.sleep(300);
            check((Integer) call(ben, "anzahlEmpfangen") == vorher, "Nachricht hätte warten müssen");
            v.releaseNext(); // Ben -> Server
            waitFor(() -> v.getMessageCount() >= 10);
            v.setHolding(false); // Antworten des Servers frei
            waitFor(() -> ((Integer) call(ben, "anzahlEmpfangen")) > vorher);
            v.refresh();
            check(v.size() > 20, "Ablauf gezeichnet: " + v.size());
            call(server, "close");
            v.close();
        });

        System.out.println();
        System.out.println(passed + " Tests bestanden, " + FAILED.size() + " fehlgeschlagen.");
        FAILED.forEach(f -> System.out.println("  FEHLER: " + f));
        System.exit(FAILED.isEmpty() ? 0 : 1);
    }

    interface Body {
        void run() throws Exception;
    }

    private static void test(String name, Body b) {
        try {
            b.run();
            passed++;
            System.out.println("ok      " + name);
        } catch (Throwable t) {
            FAILED.add(name + ": " + t);
            System.out.println("FEHLER  " + name + ": " + t);
        }
    }

    private static void check(boolean c, String what) {
        if (!c) {
            throw new AssertionError(what);
        }
    }

    private static Object make(String cls, Object... args) throws Exception {
        Class<?> c = Class.forName(cls);
        if (args.length == 0) {
            return c.getConstructor().newInstance();
        }
        return c.getConstructor(Object.class).newInstance(args);
    }

    private static Object call(Object o, String name, Object... args) throws Exception {
        for (Method m : o.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                return m.invoke(o, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Object queryResult(String[][] data, String[] names, String[] types) throws Exception {
        java.lang.reflect.Constructor<?> c = Class.forName("QueryResult")
            .getDeclaredConstructor(String[][].class, String[].class, String[].class);
        c.setAccessible(true);
        return c.newInstance(data, names, types);
    }

    private static int freePort() throws Exception {
        try (java.net.ServerSocket s = new java.net.ServerSocket(0)) {
            return s.getLocalPort();
        }
    }

    interface Cond {
        boolean ok() throws Exception;
    }

    private static void waitFor(Cond c) throws Exception {
        long end = System.currentTimeMillis() + 3000;
        while (!c.ok() && System.currentTimeMillis() < end) {
            Thread.sleep(20);
        }
    }

    private static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }
}
