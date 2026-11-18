/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Edge (NRW) zum Ausprobieren.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class Edge {

    private Vertex[] vertices;
    private double weight;
    private boolean mark;

    public Edge(Vertex pVertex, Vertex pAnotherVertex, double pWeight) {
        vertices = new Vertex[] {pVertex, pAnotherVertex};
        weight = pWeight;
    }

    public Vertex[] getVertices() {
        return new Vertex[] {vertices[0], vertices[1]};
    }

    public void setWeight(double pWeight) {
        weight = pWeight;
    }

    public double getWeight() {
        return weight;
    }

    public void setMark(boolean pMark) {
        mark = pMark;
    }

    public boolean isMarked() {
        return mark;
    }
}
