/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Graph (NRW) zum Ausprobieren:
 * ungerichtet, gewichtet, gespeichert als Knotenliste und Kantenliste.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class Graph {

    private List<Vertex> vertices;
    private List<Edge> edges;

    public Graph() {
        vertices = new List<Vertex>();
        edges = new List<Edge>();
    }

    public List<Vertex> getVertices() {
        return copy(vertices);
    }

    public List<Edge> getEdges() {
        return copy(edges);
    }

    private static <T> List<T> copy(List<T> source) {
        List<T> result = new List<T>();
        source.toFirst();
        while (source.hasAccess()) {
            result.append(source.getContent());
            source.next();
        }
        result.toFirst();
        return result;
    }

    public Vertex getVertex(String pID) {
        vertices.toFirst();
        while (vertices.hasAccess()) {
            if (vertices.getContent().getID().equals(pID)) {
                return vertices.getContent();
            }
            vertices.next();
        }
        return null;
    }

    public void addVertex(Vertex pVertex) {
        if (pVertex != null && pVertex.getID() != null && getVertex(pVertex.getID()) == null) {
            vertices.append(pVertex);
        }
    }

    public void addEdge(Edge pEdge) {
        if (pEdge == null) {
            return;
        }
        Vertex[] pair = pEdge.getVertices();
        if (pair[0] != null && pair[1] != null && pair[0] != pair[1]
            && getVertex(pair[0].getID()) == pair[0] && getVertex(pair[1].getID()) == pair[1]
            && getEdge(pair[0], pair[1]) == null) {
            edges.append(pEdge);
        }
    }

    public void removeVertex(Vertex pVertex) {
        edges.toFirst();
        while (edges.hasAccess()) {
            Vertex[] pair = edges.getContent().getVertices();
            if (pair[0] == pVertex || pair[1] == pVertex) {
                edges.remove();
            } else {
                edges.next();
            }
        }
        vertices.toFirst();
        while (vertices.hasAccess() && vertices.getContent() != pVertex) {
            vertices.next();
        }
        vertices.remove();
    }

    public void removeEdge(Edge pEdge) {
        edges.toFirst();
        while (edges.hasAccess() && edges.getContent() != pEdge) {
            edges.next();
        }
        edges.remove();
    }

    public void setAllVertexMarks(boolean pMark) {
        vertices.toFirst();
        while (vertices.hasAccess()) {
            vertices.getContent().setMark(pMark);
            vertices.next();
        }
    }

    public void setAllEdgeMarks(boolean pMark) {
        edges.toFirst();
        while (edges.hasAccess()) {
            edges.getContent().setMark(pMark);
            edges.next();
        }
    }

    public boolean allVerticesMarked() {
        vertices.toFirst();
        while (vertices.hasAccess()) {
            if (!vertices.getContent().isMarked()) {
                return false;
            }
            vertices.next();
        }
        return true;
    }

    public boolean allEdgesMarked() {
        edges.toFirst();
        while (edges.hasAccess()) {
            if (!edges.getContent().isMarked()) {
                return false;
            }
            edges.next();
        }
        return true;
    }

    public List<Vertex> getNeighbours(Vertex pVertex) {
        List<Vertex> result = new List<Vertex>();
        edges.toFirst();
        while (edges.hasAccess()) {
            Vertex[] pair = edges.getContent().getVertices();
            if (pair[0] == pVertex) {
                result.append(pair[1]);
            } else if (pair[1] == pVertex) {
                result.append(pair[0]);
            }
            edges.next();
        }
        return result;
    }

    public List<Edge> getEdges(Vertex pVertex) {
        List<Edge> result = new List<Edge>();
        edges.toFirst();
        while (edges.hasAccess()) {
            Vertex[] pair = edges.getContent().getVertices();
            if (pair[0] == pVertex || pair[1] == pVertex) {
                result.append(edges.getContent());
            }
            edges.next();
        }
        return result;
    }

    public Edge getEdge(Vertex pVertex, Vertex pAnotherVertex) {
        edges.toFirst();
        while (edges.hasAccess()) {
            Vertex[] pair = edges.getContent().getVertices();
            if ((pair[0] == pVertex && pair[1] == pAnotherVertex) || (pair[0] == pAnotherVertex && pair[1] == pVertex)) {
                return edges.getContent();
            }
            edges.next();
        }
        return null;
    }

    public boolean isEmpty() {
        return vertices.isEmpty();
    }
}
