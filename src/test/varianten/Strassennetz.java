/** Eigenbau mit Adjazenzmatrix fester Größe, Namen in einem Feld und Besucht-Markierung. */
public class Strassennetz {
    private String[] orte = new String[10];
    private int[][] km = new int[10][10];
    private boolean[] besucht = new boolean[10];
    private int anzahl;

    public void ort(String name) {
        orte[anzahl] = name;
        anzahl++;
    }

    public void strasse(String a, String b, int laenge) {
        km[nr(a)][nr(b)] = laenge;
        km[nr(b)][nr(a)] = laenge;
    }

    public void besuche(String name) {
        besucht[nr(name)] = true;
    }

    private int nr(String name) {
        for (int i = 0; i < anzahl; i++) {
            if (orte[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }
}
