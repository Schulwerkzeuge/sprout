package sprout;

import java.io.PrintWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import sprout.viz.*;

/**
 * Werkzeug für Umbauten an den Ansichten: zeichnet alle Ansichten mit festen Daten und vergleicht zwei
 * solche Läufe.
 *
 * <pre>
 *   ./gradlew ansichtenZeichnen -Pziel=build/vorher     (vor dem Umbau)
 *   ./gradlew ansichtenZeichnen -Pziel=build/nachher    (nach dem Umbau)
 *   ./gradlew ansichtenVergleichen -Pa=build/vorher -Pb=build/nachher
 * </pre>
 *
 * <p>Je Ansicht entstehen ein Bild und eine Beschreibung aller gezeichneten Figuren. Verglichen werden die
 * Bilder pixelgenau und die Beschreibungen zeilengenau. Schriften unterscheiden sich zwischen Rechnern:
 * beide Läufe deshalb auf demselben Rechner machen. Beim Netzwerk schwankt die Reihenfolge gleichzeitig
 * eintreffender Nachrichten; dort wird nur verglichen, welche Figuren es gibt, nicht ihre Höhe.</p>
 */
public class Ansichtsvergleich {
    static String out;
    static World w;

    static class Ergebnis { String[][] daten; String[] spaltenNamen; String[] spaltenTypen; }
    static class Verbindung { Ergebnis aktuellesErgebnis; String message; }
    static class Unsinn { int zahl = 3; }

    public static void main(String[] a) throws Exception {
        if (a.length == 3 && a[0].equals("vergleichen")) {
            System.exit(vergleiche(new java.io.File(a[1]), new java.io.File(a[2])) ? 0 : 1);
        }
        if (a.length != 2 || !a[0].equals("zeichnen")) {
            System.err.println("Aufruf: zeichnen <Ordner>  oder  vergleichen <Ordner A> <Ordner B>");
            System.exit(2);
        }
        out = a[1];
        new java.io.File(out).mkdirs();
        // ---- linear
        for (int n : new int[] {0, 3, 15}) {
            Object s = make("Stack"); for (int i = 0; i < n; i++) call(s, "push", "Karte " + i);
            scene("stack" + n, () -> new StackView(s), true);
            Object q = make("Queue"); for (int i = 0; i < n; i++) call(q, "enqueue", "Patient " + i);
            scene("queue" + n, () -> new QueueView(q), true);
        }
        for (int n : new int[] {0, 4, 30}) {
            Object l = make("List"); for (int i = 0; i < n; i++) call(l, "append", "Titel " + (i * 7));
            call(l, "toFirst"); if (n > 0) call(l, "next");
            scene("list" + n, () -> new ListView(l), true);
        }
        Object l2 = make("List"); for (int i = 0; i < 4; i++) call(l2, "append", i); call(l2, "toLast"); call(l2, "next");
        scene("listOhneZugriff", () -> new ListView(l2), true);
        Object lang = make("List"); call(lang, "append", "Ein sehr langer Eintrag, der gekürzt werden muss"); call(lang, "append", "kurz");
        scene("listLang", () -> new ListView(lang), true);
        scene("javaListe", () -> new ListView(new ArrayList<>(java.util.List.of("a", "b", "c"))), true);
        scene("problem", () -> new StackView(new Unsinn()), false);
        // ---- Baum
        Class<?> bt = Class.forName("BinaryTree");
        Constructor<?> b1 = bt.getConstructor(Object.class), b3 = bt.getConstructor(Object.class, bt, bt);
        Object baum = b3.newInstance(50, b3.newInstance(30, b1.newInstance(20), b1.newInstance(40)),
            b3.newInstance(70, b1.newInstance(60), b3.newInstance(80, bt.getConstructor().newInstance(), b1.newInstance(90))));
        scene("tree", () -> new TreeView(baum), true);
        scene("treeLeer", () -> new TreeView(bt.getConstructor().newInstance()), true);
        // ---- Graph
        Class<?> vk = Class.forName("Vertex"), ek = Class.forName("Edge");
        Object g = make("Graph");
        String[] orte = {"Köln", "Bonn", "Aachen", "Düsseldorf", "Essen", "Dortmund", "Münster"};
        Map<String, Object> v = new LinkedHashMap<>();
        for (String o : orte) { v.put(o, vk.getConstructor(String.class).newInstance(o)); call(g, "addVertex", v.get(o)); }
        Object[][] kanten = {{"Köln", "Bonn", 28.0}, {"Köln", "Aachen", 70.0}, {"Köln", "Düsseldorf", 40.0}, {"Aachen", "Düsseldorf", 80.0},
            {"Düsseldorf", "Essen", 35.0}, {"Essen", "Dortmund", 38.0}, {"Dortmund", "Münster", 65.0}};
        Object erste = null;
        for (Object[] k : kanten) {
            Object e = ek.getConstructor(vk, vk, double.class).newInstance(v.get(k[0]), v.get(k[1]), k[2]);
            call(g, "addEdge", e); if (erste == null) erste = e;
        }
        call(v.get("Köln"), "setMark", true); call(v.get("Bonn"), "setMark", true); call(erste, "setMark", true);
        scene("graph", () -> new GraphView(g), true);
        scene("graphLeer", () -> new GraphView(make("Graph")), true);
        scene("graphGesetzt", () -> { GraphView gv = new GraphView(g); gv.place("Köln", 200, 200); gv.place("Münster", 700, 100); gv.setSize(700, 400); return gv; }, true);
        int[][] matrix = {{0, 4, 0, 2}, {4, 0, 7, 0}, {0, 7, 0, 1}, {2, 0, 1, 0}};
        scene("matrix", () -> new GraphView(matrix), true);
        double[][] gerichtet = {{0, 1.5, 0}, {0, 0, 2.5}, {3, 0, 0}};
        scene("matrixGerichtet", () -> new GraphView(gerichtet), true);
        Map<String, java.util.List<String>> m = new LinkedHashMap<>();
        m.put("x", java.util.List.of("y", "z")); m.put("y", java.util.List.of("z")); m.put("z", new ArrayList<>());
        scene("map", () -> new GraphView(m), true);
        Object gross = make("Graph"); Object[] gv = new Object[16];
        for (int i = 0; i < 16; i++) { gv[i] = vk.getConstructor(String.class).newInstance("K" + i); call(gross, "addVertex", gv[i]); }
        for (int i = 0; i < 16; i++) for (int j : new int[] {(i + 1) % 16, (i * 5 + 3) % 16})
            if (i != j) call(gross, "addEdge", ek.getConstructor(vk, vk, double.class).newInstance(gv[i], gv[j], (double) (i + j)));
        scene("graphGross", () -> new GraphView(gross), true);
        // ---- Datenbank
        Ergebnis e = new Ergebnis();
        e.spaltenNamen = new String[] {"id", "titel", "autor", "jahr"}; e.spaltenTypen = new String[] {"INTEGER", "VARCHAR", "VARCHAR", "INTEGER"};
        e.daten = new String[][] {{"1", "1984", "Orwell", "1949"}, {"2", "Farm der Tiere", "Orwell", null}, {"3", "Ein Titel, der deutlich zu lang für eine Zelle ist", "N. N.", "2001"}};
        scene("db", () -> new DatabaseView(e), true);
        Ergebnis viele = new Ergebnis(); viele.spaltenNamen = new String[] {"nr", "wert"}; viele.daten = new String[20][];
        for (int i = 0; i < 20; i++) viele.daten[i] = new String[] {"" + i, "Wert " + i * i};
        scene("dbViele", () -> new DatabaseView(viele), true);
        Ergebnis leer = new Ergebnis(); leer.spaltenNamen = new String[] {"a", "b"}; leer.daten = new String[0][];
        scene("dbLeer", () -> new DatabaseView(leer), true);
        Verbindung c1 = new Verbindung(); c1.message = "near \"Connor\": syntax error";
        scene("dbFehler", () -> new DatabaseView(c1), true);
        Verbindung c2 = new Verbindung();
        scene("dbNichts", () -> new DatabaseView(c2), true);
        Verbindung c3 = new Verbindung(); c3.aktuellesErgebnis = e; c3.message = "Eine sehr lange Fehlermeldung ".repeat(6);
        scene("dbBeides", () -> new DatabaseView(c3), true);
        scene("dbProblem", () -> new DatabaseView(new Unsinn()), false);
        // ---- Netzwerk (nur Beschreibung, Ports maskiert)
        netz();
        System.exit(0);
    }

    static void netz() throws Exception {
        w = new World(900, 600);
        int serverPort = freePort(), viewPort = freePort();
        Object server = Class.forName("ChatServer").getConstructor(int.class).newInstance(serverPort);
        NetworkView nv = new NetworkView(viewPort, serverPort);
        Class<?> ck = Class.forName("ChatClient");
        Object ada = ck.getConstructor(String.class, int.class).newInstance("localhost", viewPort);
        call(ada, "anmelden", "Ada"); warte(() -> (Integer) call(ada, "anzahlEmpfangen") >= 2);
        Object ben = ck.getConstructor(String.class, int.class).newInstance("localhost", viewPort);
        call(ben, "anmelden", "Ben"); warte(() -> (Integer) call(ben, "anzahlEmpfangen") >= 2 && (Integer) call(ada, "anzahlEmpfangen") >= 3);
        call(ada, "sagen", "Hallo"); warte(() -> (Integer) call(ben, "anzahlEmpfangen") >= 3 && (Integer) call(ada, "anzahlEmpfangen") >= 4);
        Thread.sleep(300);
        dump("netz", true);
        nv.setHolding(true);
        call(ben, "sagen", "Wartet"); warte(() -> nv.getWaitingCount() >= 1);
        call(ada, "sagen", "Ich!"); warte(() -> nv.getWaitingCount() >= 2);
        Thread.sleep(300);
        dump("netzHalten", true);
        nv.setSize(600, 300);
        dump("netzKlein", true);
        call(server, "close"); nv.close();
    }


    // ------------------------------------------------------------------
    // Vergleichen

    static boolean vergleiche(java.io.File a, java.io.File b) throws Exception {
        String[] namen = a.list();
        if (namen == null) {
            throw new IllegalArgumentException("Ordner nicht gefunden: " + a);
        }
        java.util.Arrays.sort(namen);
        int bilder = 0, texte = 0, abweichend = 0;
        for (String name : namen) {
            java.io.File x = new java.io.File(a, name), y = new java.io.File(b, name);
            if (!y.exists()) {
                System.out.println("fehlt in " + b + ": " + name);
                abweichend++;
            } else if (name.endsWith(".png") && !name.startsWith("netz")) {
                bilder++;
                if (!gleichesBild(x, y)) {
                    System.out.println("BILD anders: " + name);
                    abweichend++;
                }
            } else if (name.endsWith(".txt")) {
                texte++;
                if (!normiert(x, name).equals(normiert(y, name))) {
                    System.out.println("TEXT anders: " + name);
                    abweichend++;
                }
            }
        }
        System.out.println(bilder + " Bilder und " + texte + " Beschreibungen verglichen, " + abweichend + " abweichend");
        return abweichend == 0;
    }

    static boolean gleichesBild(java.io.File x, java.io.File y) throws Exception {
        java.awt.image.BufferedImage p = javax.imageio.ImageIO.read(x), q = javax.imageio.ImageIO.read(y);
        if (p.getWidth() != q.getWidth() || p.getHeight() != q.getHeight()) {
            return false;
        }
        for (int i = 0; i < p.getWidth(); i++) {
            for (int j = 0; j < p.getHeight(); j++) {
                if ((p.getRGB(i, j) & 0xffffff) != (q.getRGB(i, j) & 0xffffff)) {
                    return false;
                }
            }
        }
        return true;
    }

    static java.util.List<String> normiert(java.io.File f, String name) throws Exception {
        java.util.List<String> zeilen = java.nio.file.Files.readAllLines(f.toPath());
        if (!name.startsWith("netz")) {
            return zeilen;
        }
        java.util.List<String> ohneHoehe = new ArrayList<>();
        for (String z : zeilen) {
            ohneHoehe.add(z.replaceAll(" y=[-0-9.E]+", ""));
        }
        java.util.Collections.sort(ohneHoehe);
        return ohneHoehe;
    }

    // ------------------------------------------------------------------
    // Zeichnen

    interface Bau { Object get() throws Exception; }
    interface Bedingung { boolean ok() throws Exception; }

    static void warte(Bedingung b) throws Exception {
        long ende = System.currentTimeMillis() + 5000;
        while (!b.ok()) { if (System.currentTimeMillis() > ende) throw new IllegalStateException("Zeitüberschreitung"); Thread.sleep(20); }
    }

    static void scene(String name, Bau bau, boolean beide) throws Exception {
        w = new World(900, 600);
        Object view = bau.get();
        bild(name);
        if (beide && view instanceof StructureView sv) {
            sv.showDetails(true);
            bild(name + "-details");
        }
    }

    static void bild(String name) throws Exception {
        for (int i = 0; i < 80; i++) w.snapshot(out + "/" + name + ".png"); // Gleiten des Graphen auslaufen lassen
        dump(name, false);
    }

    static void dump(String name, boolean maskPorts) throws Exception {
        w.snapshot(out + "/" + name + ".png");
        try (PrintWriter p = new PrintWriter(out + "/" + name + ".txt", "UTF-8")) {
            synchronized (World.LOCK) {
                for (Shape s : w.allShapes()) {
                    Shape oben = s;
                    while (oben.parent() != null) oben = oben.parent();
                    if (!oben.getClass().getName().startsWith("sprout.viz")) continue; // nur, was zu einer Ansicht gehört
                    StringBuilder sb = new StringBuilder(s.getClass().getSimpleName());
                    for (Class<?> k = s.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
                        if (k.getName().startsWith("sprout.viz")) continue; // Zustand der Ansicht selbst: darf sich ändern
                        for (Field f : k.getDeclaredFields()) {
                            if (Modifier.isStatic(f.getModifiers())) continue;
                            Class<?> t = f.getType();
                            if (!(t.isPrimitive() || t == String.class || t == double[].class)) continue;
                            if (f.getName().equals("addedAtTick") || f.getName().equals("ready")) continue;
                            if (maskPorts && f.getName().startsWith("measured")) continue; // hängt von den Ziffern des Ports ab
                            f.setAccessible(true);
                            Object val = f.get(s);
                            String txt = val instanceof double[] d ? java.util.Arrays.toString(java.util.Arrays.stream(d).map(Ansichtsvergleich::rund).toArray())
                                : val instanceof Double d ? "" + rund(d) : String.valueOf(val);
                            sb.append(' ').append(f.getName()).append('=').append(txt);
                        }
                    }
                    String line = sb.toString();
                    if (maskPorts) line = line.replaceAll("\\b\\d{4,5}\\b", "PORT");
                    p.println(line);
                }
            }
        }
    }

    static double rund(double d) { return Math.round(d * 1e6) / 1e6; }

    static Object make(String k) throws Exception { return Class.forName(k).getConstructor().newInstance(); }

    static Object call(Object o, String name, Object... args) throws Exception {
        for (Method m : o.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) { m.setAccessible(true); return m.invoke(o, args); }
        }
        throw new NoSuchMethodException(name);
    }

    static int freePort() throws Exception { try (java.net.ServerSocket s = new java.net.ServerSocket(0)) { return s.getLocalPort(); } }
}
