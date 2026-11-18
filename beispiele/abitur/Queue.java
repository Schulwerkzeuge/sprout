/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse Queue (NRW) zum Ausprobieren.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class Queue<ContentType> {

    private class QueueNode {
        private ContentType content;
        private QueueNode nextNode;

        QueueNode(ContentType content) {
            this.content = content;
        }
    }

    private QueueNode head;
    private QueueNode tail;

    public Queue() {
        head = null;
        tail = null;
    }

    public boolean isEmpty() {
        return head == null;
    }

    public void enqueue(ContentType pContent) {
        if (pContent != null) {
            QueueNode node = new QueueNode(pContent);
            if (isEmpty()) {
                head = node;
            } else {
                tail.nextNode = node;
            }
            tail = node;
        }
    }

    public void dequeue() {
        if (!isEmpty()) {
            head = head.nextNode;
            if (head == null) {
                tail = null;
            }
        }
    }

    public ContentType front() {
        return isEmpty() ? null : head.content;
    }
}
