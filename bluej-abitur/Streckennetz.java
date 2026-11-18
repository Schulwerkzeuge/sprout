/**
 * Lösungsklasse im Abiturstil: ein Streckennetz mit der Abiturklasse Graph.
 * Diese Klasse benutzt Sprout nicht; die Vorführklasse macht sichtbar, was hier passiert.
 */
public class Streckennetz {

    private Graph netz;

    public Streckennetz() {
        netz = new Graph();
    }

    public void ortHinzufuegen(String pName) {
        netz.addVertex(new Vertex(pName));
    }

    public void streckeHinzufuegen(String pVon, String pNach, double pKm) {
        Vertex von = netz.getVertex(pVon);
        Vertex nach = netz.getVertex(pNach);
        if (von != null && nach != null) {
            netz.addEdge(new Edge(von, nach, pKm));
        }
    }

    public void streckeSperren(String pVon, String pNach) {
        Edge e = netz.getEdge(netz.getVertex(pVon), netz.getVertex(pNach));
        if (e != null) {
            netz.removeEdge(e);
        }
    }

    /** Markiert alle Orte, die von pStart aus erreichbar sind (Tiefensuche). */
    public void erreichbareMarkieren(String pStart) {
        netz.setAllVertexMarks(false);
        netz.setAllEdgeMarks(false);
        Vertex start = netz.getVertex(pStart);
        if (start != null) {
            tiefensuche(start);
        }
    }

    private void tiefensuche(Vertex pAktuell) {
        pAktuell.setMark(true);
        List<Vertex> nachbarn = netz.getNeighbours(pAktuell);
        nachbarn.toFirst();
        while (nachbarn.hasAccess()) {
            Vertex n = nachbarn.getContent();
            if (!n.isMarked()) {
                netz.getEdge(pAktuell, n).setMark(true);
                tiefensuche(n);
            }
            nachbarn.next();
        }
    }

    /** Liefert true, wenn jeder Ort von jedem anderen aus erreichbar ist. */
    public boolean istZusammenhaengend() {
        if (netz.isEmpty()) {
            return true;
        }
        List<Vertex> orte = netz.getVertices();
        orte.toFirst();
        erreichbareMarkieren(orte.getContent().getID());
        return netz.allVerticesMarked();
    }
}
