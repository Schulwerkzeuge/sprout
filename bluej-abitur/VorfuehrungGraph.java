import sprout.*;
import sprout.viz.*;

/**
 * Vorführung für Graphen (LK) in BlueJ: Rechtsklick auf VorfuehrungGraph und starten() wählen.
 * Streckennetz ist im Abiturstil geschrieben und benutzt Sprout nicht. Zwei Ansichten beobachten dasselbe
 * private Attribut "netz": links der Graph, rechts die Adjazenzmatrix. Knoten lassen sich mit der Maus
 * verschieben; ein Klick auf eine Ansicht schaltet die Darstellung um.
 *
 * Ohne diese Klasse: ein Streckennetz auf der Objektleiste erzeugen, dann über
 * "Werkzeuge > Bibliotheksklasse verwenden" sprout.viz.GraphView mit dem Streckennetz und "netz" erzeugen.
 */
public class VorfuehrungGraph {

    public static void starten() {
        World welt = new World(1200, 720);
        welt.setBackground("#fafafa");
        Text hinweis = new Text(600, 695, "");
        hinweis.setSize(18);

        Streckennetz nrw = new Streckennetz();
        GraphView graph = new GraphView(nrw, "netz", 330, 345);
        graph.setSize(640, 640);
        GraphView matrix = new GraphView(nrw, "netz", 900, 345);
        matrix.setSize(500, 640);
        matrix.showDetails(true);

        for (String ort : new String[] {"Köln", "Bonn", "Aachen", "Düsseldorf", "Essen", "Dortmund", "Münster"}) {
            schritt(hinweis, "nrw.ortHinzufuegen(\"" + ort + "\")", () -> nrw.ortHinzufuegen(ort));
        }
        Object[][] strecken = {
            {"Köln", "Bonn", 28}, {"Köln", "Aachen", 70}, {"Köln", "Düsseldorf", 40},
            {"Düsseldorf", "Essen", 35}, {"Essen", "Dortmund", 38}, {"Dortmund", "Münster", 65},
            {"Aachen", "Düsseldorf", 80},
        };
        for (Object[] s : strecken) {
            schritt(hinweis, "nrw.streckeHinzufuegen(\"" + s[0] + "\", \"" + s[1] + "\", " + s[2] + ")",
                () -> nrw.streckeHinzufuegen((String) s[0], (String) s[1], (Integer) s[2]));
        }
        schritt(hinweis, "nrw.erreichbareMarkieren(\"Bonn\")   – Tiefensuche", () -> nrw.erreichbareMarkieren("Bonn"));
        schritt(hinweis, "nrw.streckeSperren(\"Düsseldorf\", \"Essen\")", () -> nrw.streckeSperren("Düsseldorf", "Essen"));
        schritt(hinweis, "nrw.erreichbareMarkieren(\"Bonn\")", () -> nrw.erreichbareMarkieren("Bonn"));
        boolean zusammen = nrw.istZusammenhaengend();
        schritt(hinweis, "nrw.istZusammenhaengend() liefert " + zusammen, () -> { });
        hinweis.setText("fertig – Knoten lassen sich mit der Maus verschieben");
    }

    private static void schritt(Text hinweis, String code, Runnable aktion) {
        hinweis.setText(code);
        aktion.run();
        World.pause(1100);
    }
}
