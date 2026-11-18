/** Eigenbau mit deutschen Namen, wie ihn Lernende im LK schreiben könnten. */
public class Schlange {
    class Knoten {
        Object inhalt;
        Knoten nachfolger;
    }

    Knoten anfang;
    Knoten ende;
    int anzahl;

    public void hinten(Object o) {
        Knoten k = new Knoten();
        k.inhalt = o;
        if (anfang == null) {
            anfang = k;
        } else {
            ende.nachfolger = k;
        }
        ende = k;
        anzahl++;
    }
}
