/** Binärbaum im Abiturstil: Zahlen werden sortiert eingefügt (links kleiner, rechts größer). Kein Sprout. */
public class Zahlenbaum {

    private BinaryTree<Integer> baum;

    public Zahlenbaum() {
        baum = new BinaryTree<Integer>();
    }

    public void einfuegen(int pZahl) {
        einfuegen(baum, pZahl);
    }

    private void einfuegen(BinaryTree<Integer> pBaum, int pZahl) {
        if (pBaum.isEmpty()) {
            pBaum.setContent(pZahl);
            pBaum.setLeftTree(new BinaryTree<Integer>());
            pBaum.setRightTree(new BinaryTree<Integer>());
        } else if (pZahl < pBaum.getContent()) {
            einfuegen(pBaum.getLeftTree(), pZahl);
        } else {
            einfuegen(pBaum.getRightTree(), pZahl);
        }
    }

    public boolean enthaelt(int pZahl) {
        BinaryTree<Integer> b = baum;
        while (!b.isEmpty()) {
            if (pZahl == b.getContent()) {
                return true;
            }
            b = pZahl < b.getContent() ? b.getLeftTree() : b.getRightTree();
        }
        return false;
    }
}
