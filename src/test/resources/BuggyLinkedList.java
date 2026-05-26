/**
 * BuggyLinkedList — A singly linked list with intentional bugs.
 * This file is designed for testing SmartCLI's bug detection capabilities.
 */
public class BuggyLinkedList {

    private Node head;
    private int size;

    static class Node {
        int data;
        Node next;

        Node(int data) {
            this.data = data;
            this.next = null;
        }
    }

    /**
     * Adds a new node to the end of the list.
     * BUG: does not update `size` counter.
     */
    public void add(int data) {
        Node newNode = new Node(data);
        if (head == null) {
            head = newNode;
            return;  // BUG: forgot to increment size
        }
        Node current = head;
        while (current.next != null) {
            current = current.next;
        }
        current.next = newNode;
        // BUG: forgot to increment size here too
    }

    /**
     * Removes the first occurrence of the given value.
     * BUG: does not handle removal of the head node correctly.
     */
    public void remove(int data) {
        // BUG: doesn't check if head is null
        Node current = head;
        Node previous = null;

        while (current != null) {
            if (current.data == data) {
                if (previous == null) {
                    // Removing head — but forgot to update head reference!
                    // BUG: should be: head = current.next;
                    current = null;  // <-- this just nulls the local variable
                } else {
                    previous.next = current.next;
                }
                size--;  // BUG: size was never incremented, so this goes negative
                return;
            }
            previous = current;
            current = current.next;
        }
    }

    /**
     * Returns the element at the given index.
     * BUG: no bounds checking.
     */
    public int get(int index) {
        // BUG: no check for negative index or index >= size
        Node current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;  // BUG: will throw NullPointerException if index > actual size
        }
        return current.data;  // BUG: will throw NullPointerException if list is empty
    }

    /**
     * Checks if the list contains a cycle.
     * This method is correct (Floyd's algorithm).
     */
    public boolean hasCycle() {
        if (head == null) return false;
        Node slow = head;
        Node fast = head;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
            if (slow == fast) return true;
        }
        return false;
    }

    /**
     * Returns the size of the list.
     * BUG: returns the (broken) size field instead of counting nodes.
     */
    public int size() {
        return size;  // Always wrong because add() never increments size
    }

    public static void main(String[] args) {
        BuggyLinkedList list = new BuggyLinkedList();
        list.add(10);
        list.add(20);
        list.add(30);
        System.out.println("Size: " + list.size());  // Prints 0 instead of 3
        System.out.println("Element at index 1: " + list.get(1));
    }
}
