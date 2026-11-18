package sprout.viz;

import java.util.ArrayList;
import java.util.List;

import sprout.Circle;
import sprout.Line;
import sprout.Rectangle;
import sprout.World;

/**
 * Zeigt einen Binärbaum (z. B. die Abiturklasse BinaryTree) und aktualisiert sich vor jedem Zeichnen selbst.
 * Der Baum wird nur gelesen, nie verändert. In der Knotendarstellung erscheinen zusätzlich die leeren
 * Teilbäume als kleine Quadrate – bei der Abiturklasse hat jedes Blatt zwei davon.
 */
public class TreeView extends StructureView {

    private static final double R = 19;

    /** Der Konstruktor zeigt den Baum in der Mitte der aktiven Welt. */
    public TreeView(Object tree) {
        this(tree, cx(), cy());
    }

    /** Der Konstruktor zeigt den Baum mit Mittelpunkt (x|y). */
    public TreeView(Object tree, double x, double y) {
        super(tree, x, y);
        done();
    }

    /**
     * Der Konstruktor zeigt den Baum, die im Attribut attributName des Objekts steht, z. B.
     * {@code new TreeView(praxis, "wartende")}. Das Attribut darf privat sein und wird laufend neu gelesen.
     */
    public TreeView(Object objekt, String attributName) {
        this(objekt, attributName, cx(), cy());
    }

    /** Wie oben, mit Mittelpunkt (x|y). */
    public TreeView(Object objekt, String attributName, double x, double y) {
        super(objekt, attributName, x, y);
        done();
    }

    @Override
    String signature(Object target) {
        String[] problem = new String[1];
        StringBuilder sb = new StringBuilder();
        sig(StructureReader.readTree(target, problem), sb);
        return sb.append(problem[0]).toString();
    }

    private static void sig(StructureReader.TreeNode t, StringBuilder sb) {
        if (t == null) {
            sb.append('.');
            return;
        }
        sb.append('(').append(t.label).append(t.leftEmptyTree ? 'e' : ' ').append(t.rightEmptyTree ? 'e' : ' ');
        sig(t.left, sb);
        sig(t.right, sb);
        sb.append(')');
    }

    private static final class Placed {
        StructureReader.TreeNode node;
        double x;
        int depth;
        Placed left;
        Placed right;
    }

    @Override
    void build(Object target, boolean nodes) {
        String[] problem = new String[1];
        StructureReader.TreeNode root = StructureReader.readTree(target, problem);
        if (problem[0] != null) {
            problem(problem[0]);
            return;
        }
        if (root == null) {
            text(0, 0, target.getClass().getSimpleName() + " · leer (isEmpty() liefert true)", 15, MUTED);
            return;
        }
        List<Placed> order = new ArrayList<>();
        Placed p = place(root, 0, order);
        int maxDepth = 0;
        for (Placed q : order) {
            maxDepth = Math.max(maxDepth, q.depth);
        }
        double avail = World.getActive().getWidth() - 80;
        double dx = Math.min(54, avail / Math.max(1, order.size()));
        double dy = Math.min(72, (World.getActive().getHeight() - 120) / Math.max(1, maxDepth + 1));
        double width = (order.size() - 1) * dx;
        double height = maxDepth * dy;
        for (int i = 0; i < order.size(); i++) {
            order.get(i).x = -width / 2 + i * dx;
        }
        text(0, -height / 2 - R - 30, target.getClass().getSimpleName() + " · " + order.size()
            + (order.size() == 1 ? " Knoten" : " Knoten") + " · Höhe " + (maxDepth + 1), 16, "#263238");
        edges(p, height, dy, nodes);
        circles(p, height, dy, nodes);
    }

    private Placed place(StructureReader.TreeNode t, int depth, List<Placed> order) {
        Placed p = new Placed();
        p.node = t;
        p.depth = depth;
        if (t.left != null) {
            p.left = place(t.left, depth + 1, order);
        }
        order.add(p);
        if (t.right != null) {
            p.right = place(t.right, depth + 1, order);
        }
        return p;
    }

    private double y(Placed p, double height, double dy) {
        return -height / 2 + p.depth * dy;
    }

    private void edges(Placed p, double height, double dy, boolean nodes) {
        double py = y(p, height, dy);
        for (Placed c : new Placed[] {p.left, p.right}) {
            if (c != null) {
                Line l = keep(new Line(p.x, py, c.x, y(c, height, dy)));
                l.setColor(BOX_BORDER);
                l.setWidth(2);
                edges(c, height, dy, nodes);
            }
        }
        if (nodes) {
            if (p.node.leftEmptyTree) {
                emptyTree(p.x, py, -1, dy);
            }
            if (p.node.rightEmptyTree) {
                emptyTree(p.x, py, 1, dy);
            }
        }
    }

    private void emptyTree(double x, double y, int side, double dy) {
        double ex = x + side * 16;
        double ey = y + Math.min(34, dy * 0.55);
        Line l = keep(new Line(x, y, ex, ey));
        l.setColor(MUTED);
        l.setWidth(1);
        Rectangle r = keep(new Rectangle(ex, ey, 9, 9));
        r.setColor("white");
        r.setBorderColor(MUTED);
    }

    private void circles(Placed p, double height, double dy, boolean nodes) {
        if (p == null) {
            return;
        }
        double py = y(p, height, dy);
        Circle c = keep(new Circle(p.x, py, R));
        c.setColor(BOX);
        c.setBorderColor(BOX_BORDER);
        String label = p.node.label.length() > 6 ? p.node.label.substring(0, 5) + "…" : p.node.label;
        text(p.x, py, label, 13, "#0d2a4a");
        circles(p.left, height, dy, nodes);
        circles(p.right, height, dy, nodes);
    }
}
