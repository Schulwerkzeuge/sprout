/** Liste nach dem Kompositum-Muster mit Abschlussknoten (verbreitet z. B. in Bayern). */
public class Kompositum {
    abstract static class Listenelement {
    }

    static class Knoten extends Listenelement {
        Listenelement nachfolger;
        Object daten;

        Knoten(Object daten, Listenelement nachfolger) {
            this.daten = daten;
            this.nachfolger = nachfolger;
        }
    }

    static class Abschluss extends Listenelement {
    }

    Listenelement anfang = new Abschluss();

    public void vorne(Object o) {
        anfang = new Knoten(o, anfang);
    }
}
