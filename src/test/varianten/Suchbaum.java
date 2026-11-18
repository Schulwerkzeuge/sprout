/** Eigenbau eines Suchbaums mit Wurzel und Knoten. */
public class Suchbaum {
    static class Baumknoten {
        int wert;
        Baumknoten links;
        Baumknoten rechts;

        Baumknoten(int wert) {
            this.wert = wert;
        }
    }

    Baumknoten wurzel;

    public void einfuegen(int w) {
        if (wurzel == null) {
            wurzel = new Baumknoten(w);
            return;
        }
        Baumknoten k = wurzel;
        while (true) {
            if (w < k.wert) {
                if (k.links == null) {
                    k.links = new Baumknoten(w);
                    return;
                }
                k = k.links;
            } else {
                if (k.rechts == null) {
                    k.rechts = new Baumknoten(w);
                    return;
                }
                k = k.rechts;
            }
        }
    }
}
