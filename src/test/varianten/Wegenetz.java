import java.util.ArrayList;

/** Eigenbau: Sammlung von Knoten mit Nachbarlisten. */
public class Wegenetz {
    private String titel = "Wege";
    private ArrayList<Knoten> knoten = new ArrayList<>();

    public Knoten neu(String name) {
        Knoten k = new Knoten(name);
        knoten.add(k);
        return k;
    }
}
