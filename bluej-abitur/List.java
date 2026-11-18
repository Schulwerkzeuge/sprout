/**
 * Nachbau der dokumentierten Schnittstelle der Abiturklasse List (NRW) zum Ausprobieren.
 * Im Unterricht bitte die Originalklassen des Ministeriums verwenden.
 */
public class List<ContentType> {

    private class ListNode {
        private ContentType contentObject;
        private ListNode next;

        ListNode(ContentType content) {
            this.contentObject = content;
        }
    }

    private ListNode first;
    private ListNode last;
    private ListNode current;

    public List() {
        first = null;
        last = null;
        current = null;
    }

    public boolean isEmpty() {
        return first == null;
    }

    public boolean hasAccess() {
        return current != null;
    }

    public void next() {
        if (hasAccess()) {
            current = current.next;
        }
    }

    public void toFirst() {
        current = first;
    }

    public void toLast() {
        current = last;
    }

    public ContentType getContent() {
        return hasAccess() ? current.contentObject : null;
    }

    public void setContent(ContentType pContent) {
        if (pContent != null && hasAccess()) {
            current.contentObject = pContent;
        }
    }

    public void append(ContentType pContent) {
        if (pContent != null) {
            ListNode node = new ListNode(pContent);
            if (isEmpty()) {
                first = node;
            } else {
                last.next = node;
            }
            last = node;
        }
    }

    public void insert(ContentType pContent) {
        if (pContent == null) {
            return;
        }
        if (hasAccess()) {
            ListNode node = new ListNode(pContent);
            if (current == first) {
                node.next = first;
                first = node;
            } else {
                ListNode before = previous(current);
                node.next = current;
                before.next = node;
            }
        } else if (isEmpty()) {
            append(pContent);
        }
    }

    public void concat(List<ContentType> pList) {
        if (pList != null && pList != this && !pList.isEmpty()) {
            if (isEmpty()) {
                first = pList.first;
            } else {
                last.next = pList.first;
            }
            last = pList.last;
            pList.first = null;
            pList.last = null;
            pList.current = null;
        }
    }

    public void remove() {
        if (hasAccess() && !isEmpty()) {
            if (current == first) {
                first = first.next;
            } else {
                ListNode before = previous(current);
                if (current == last) {
                    last = before;
                }
                before.next = current.next;
            }
            ListNode after = current.next;
            current.contentObject = null;
            current.next = null;
            current = after;
            if (isEmpty()) {
                last = null;
            }
        }
    }

    private ListNode previous(ListNode node) {
        ListNode p = first;
        while (p != null && p.next != node) {
            p = p.next;
        }
        return p;
    }
}
