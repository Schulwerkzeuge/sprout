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

    private static final double NODE_RADIUS = 19;
    /** Höchstens so weit liegen zwei Knoten waagerecht bzw. zwei Ebenen senkrecht auseinander. */
    private static final double MAX_NODE_SPACING = 54;
    private static final double MAX_LEVEL_SPACING = 72;
    /** So viel Platz bleibt links und rechts bzw. oben und unten zusammen frei. */
    private static final double FREE_WIDTH = 80;
    private static final double FREE_HEIGHT = 120;
    private static final double TITLE_ABOVE_ROOT = 30;
    private static final double EMPTY_HINT_SIZE = 15;
    private static final double EDGE_WIDTH = 2;
    /** Längere Inhalte werden im Kreis gekürzt. */
    private static final int MAX_NODE_LABEL = 6;
    // leerer Teilbaum: kleines Quadrat schräg unter dem Knoten
    private static final double EMPTY_TREE_SIDEWAYS = 16;
    private static final double EMPTY_TREE_MAX_DROP = 34;
    private static final double EMPTY_TREE_DROP_SHARE = 0.55;
    private static final double EMPTY_TREE_SQUARE = 9;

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
        StringBuilder text = new StringBuilder();
        appendSignature(StructureReader.readTree(target, problem), text);
        return text.append(problem[0]).toString();
    }

    /** Der Baum als Klammerausdruck; ändert er sich, wird die Ansicht neu aufgebaut. */
    private static void appendSignature(StructureReader.TreeNode node, StringBuilder text) {
        if (node == null) {
            text.append('.');
            return;
        }
        text.append('(').append(node.label).append(node.leftEmptyTree ? 'e' : ' ').append(node.rightEmptyTree ? 'e' : ' ');
        appendSignature(node.left, text);
        appendSignature(node.right, text);
        text.append(')');
    }

    /** Ein Knoten mit seiner Lage in der Ansicht. */
    private static final class Placed {
        StructureReader.TreeNode node;
        double x;
        int depth;
        Placed left;
        Placed right;
    }

    /**
     * Jeder Knoten bekommt eine eigene Spalte in der Reihenfolge der Inorder-Traversierung; so steht jeder linke
     * Nachfolger links und jeder rechte rechts von seinem Vorgänger, und nichts überlappt.
     */
    @Override
    void build(Object target, boolean nodes) {
        String[] problem = new String[1];
        StructureReader.TreeNode root = StructureReader.readTree(target, problem);
        if (problem[0] != null) {
            problem(problem[0]);
            return;
        }
        if (root == null) {
            text(0, 0, target.getClass().getSimpleName() + " · leer (isEmpty() liefert true)", EMPTY_HINT_SIZE, MUTED);
            return;
        }
        List<Placed> inorder = new ArrayList<>();
        Placed placedRoot = place(root, 0, inorder);
        int maxDepth = 0;
        for (Placed placed : inorder) {
            maxDepth = Math.max(maxDepth, placed.depth);
        }
        double availableWidth = World.getActive().getWidth() - FREE_WIDTH;
        double availableHeight = World.getActive().getHeight() - FREE_HEIGHT;
        double nodeSpacing = Math.min(MAX_NODE_SPACING, availableWidth / Math.max(1, inorder.size()));
        double levelSpacing = Math.min(MAX_LEVEL_SPACING, availableHeight / Math.max(1, maxDepth + 1));
        double width = (inorder.size() - 1) * nodeSpacing;
        double height = maxDepth * levelSpacing;
        for (int i = 0; i < inorder.size(); i++) {
            inorder.get(i).x = -width / 2 + i * nodeSpacing;
        }
        text(0, -height / 2 - NODE_RADIUS - TITLE_ABOVE_ROOT, target.getClass().getSimpleName() + " · " + inorder.size()
            + " Knoten · Höhe " + (maxDepth + 1), TITLE_SIZE, TITLE_COLOR);
        drawEdges(placedRoot, height, levelSpacing, nodes);
        drawNodes(placedRoot, height, levelSpacing);
    }

    /** Hängt die Knoten in Inorder-Reihenfolge an die Liste an. */
    private Placed place(StructureReader.TreeNode node, int depth, List<Placed> inorder) {
        Placed placed = new Placed();
        placed.node = node;
        placed.depth = depth;
        if (node.left != null) {
            placed.left = place(node.left, depth + 1, inorder);
        }
        inorder.add(placed);
        if (node.right != null) {
            placed.right = place(node.right, depth + 1, inorder);
        }
        return placed;
    }

    private double y(Placed placed, double height, double levelSpacing) {
        return -height / 2 + placed.depth * levelSpacing;
    }

    /** Zuerst alle Kanten, damit die Kreise darüber liegen. */
    private void drawEdges(Placed placed, double height, double levelSpacing, boolean nodes) {
        double y = y(placed, height, levelSpacing);
        for (Placed child : new Placed[] {placed.left, placed.right}) {
            if (child != null) {
                Line edge = keep(new Line(placed.x, y, child.x, y(child, height, levelSpacing)));
                edge.setColor(BOX_BORDER);
                edge.setWidth(EDGE_WIDTH);
                drawEdges(child, height, levelSpacing, nodes);
            }
        }
        if (nodes) {
            if (placed.node.leftEmptyTree) {
                drawEmptyTree(placed.x, y, -1, levelSpacing);
            }
            if (placed.node.rightEmptyTree) {
                drawEmptyTree(placed.x, y, 1, levelSpacing);
            }
        }
    }

    /** Ein leerer Teilbaum als kleines Quadrat; side ist -1 für links, 1 für rechts. */
    private void drawEmptyTree(double x, double y, int side, double levelSpacing) {
        double squareX = x + side * EMPTY_TREE_SIDEWAYS;
        double squareY = y + Math.min(EMPTY_TREE_MAX_DROP, levelSpacing * EMPTY_TREE_DROP_SHARE);
        Line line = keep(new Line(x, y, squareX, squareY));
        line.setColor(MUTED);
        line.setWidth(1);
        Rectangle square = keep(new Rectangle(squareX, squareY, EMPTY_TREE_SQUARE, EMPTY_TREE_SQUARE));
        square.setColor("white");
        square.setBorderColor(MUTED);
    }

    private void drawNodes(Placed placed, double height, double levelSpacing) {
        if (placed == null) {
            return;
        }
        double y = y(placed, height, levelSpacing);
        Circle circle = keep(new Circle(placed.x, y, NODE_RADIUS));
        circle.setColor(BOX);
        circle.setBorderColor(BOX_BORDER);
        String label = placed.node.label;
        if (label.length() > MAX_NODE_LABEL) {
            label = label.substring(0, MAX_NODE_LABEL - 1) + "…";
        }
        text(placed.x, y, label, LABEL_SIZE, LABEL_COLOR);
        drawNodes(placed.left, height, levelSpacing);
        drawNodes(placed.right, height, levelSpacing);
    }
}
