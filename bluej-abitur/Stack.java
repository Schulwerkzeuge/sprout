/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Stack (NRW) zum Ausprobieren.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class Stack<ContentType> {

    private class StackNode {
        private ContentType content;
        private StackNode nextNode;

        StackNode(ContentType content) {
            this.content = content;
        }
    }

    private StackNode head;

    public Stack() {
        head = null;
    }

    public boolean isEmpty() {
        return head == null;
    }

    public void push(ContentType pContent) {
        if (pContent != null) {
            StackNode node = new StackNode(pContent);
            node.nextNode = head;
            head = node;
        }
    }

    public void pop() {
        if (!isEmpty()) {
            head = head.nextNode;
        }
    }

    public ContentType top() {
        return isEmpty() ? null : head.content;
    }
}
