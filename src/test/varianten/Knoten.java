import java.util.ArrayList;

/** Eigenbau mit Nachbarlisten in den Knoten. */
public class Knoten {
    private String name;
    private ArrayList<Knoten> nachbarn = new ArrayList<>();
    private boolean besucht;
    private Knoten vorgaenger;

    public Knoten(String name) {
        this.name = name;
    }

    public void verbinde(Knoten k) {
        nachbarn.add(k);
        k.nachbarn.add(this);
    }

    public void besuche(Knoten von) {
        besucht = true;
        vorgaenger = von;
    }

    public String toString() {
        return name;
    }
}
