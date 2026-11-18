/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse BinaryTree (NRW) zum Ausprobieren.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class BinaryTree<ContentType> {

    private class BTNode<CT> {
        private CT content;
        private BinaryTree<CT> left;
        private BinaryTree<CT> right;

        BTNode(CT content) {
            this.content = content;
            left = new BinaryTree<>();
            right = new BinaryTree<>();
        }
    }

    private BTNode<ContentType> node;

    public BinaryTree() {
        node = null;
    }

    public BinaryTree(ContentType pContent) {
        node = pContent == null ? null : new BTNode<>(pContent);
    }

    public BinaryTree(ContentType pContent, BinaryTree<ContentType> pLeftTree, BinaryTree<ContentType> pRightTree) {
        if (pContent == null) {
            node = null;
            return;
        }
        node = new BTNode<>(pContent);
        node.left = pLeftTree != null ? pLeftTree : new BinaryTree<>();
        node.right = pRightTree != null ? pRightTree : new BinaryTree<>();
    }

    public boolean isEmpty() {
        return node == null;
    }

    public void setContent(ContentType pContent) {
        if (pContent != null) {
            if (isEmpty()) {
                node = new BTNode<>(pContent);
            }
            node.content = pContent;
        }
    }

    public ContentType getContent() {
        return isEmpty() ? null : node.content;
    }

    public void setLeftTree(BinaryTree<ContentType> pTree) {
        if (!isEmpty() && pTree != null) {
            node.left = pTree;
        }
    }

    public void setRightTree(BinaryTree<ContentType> pTree) {
        if (!isEmpty() && pTree != null) {
            node.right = pTree;
        }
    }

    public BinaryTree<ContentType> getLeftTree() {
        return isEmpty() ? null : node.left;
    }

    public BinaryTree<ContentType> getRightTree() {
        return isEmpty() ? null : node.right;
    }
}
