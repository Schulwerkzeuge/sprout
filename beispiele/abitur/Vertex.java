/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Vertex (NRW) zum Ausprobieren.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class Vertex {

    private String id;
    private boolean mark;

    public Vertex(String pID) {
        id = pID;
    }

    public String getID() {
        return id;
    }

    public void setMark(boolean pMark) {
        mark = pMark;
    }

    public boolean isMarked() {
        return mark;
    }
}
