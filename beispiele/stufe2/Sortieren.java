// Stufe 2: Bubblesort sichtbar gemacht. Rot: die beiden verglichenen Elemente.
import sprout.*;
import sprout.viz.ArrayView;

void main() {
    int[] zahlen = new int[20];
    for (int i = 0; i < zahlen.length; i++) {
        zahlen[i] = 1 + (int) (Math.random() * 50);
    }
    ArrayView ansicht = new ArrayView(zahlen);
    for (int ende = zahlen.length - 1; ende > 0; ende--) {
        for (int i = 0; i < ende; i++) {
            ansicht.refresh();
            ansicht.mark(i, i + 1);
            World.pause(60);
            if (zahlen[i] > zahlen[i + 1]) {
                int tausch = zahlen[i];
                zahlen[i] = zahlen[i + 1];
                zahlen[i + 1] = tausch;
            }
        }
    }
    ansicht.refresh();
}
