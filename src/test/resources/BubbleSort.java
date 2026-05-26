/**
 * BubbleSort — A classic O(N^2) sorting implementation.
 * This file is intentionally imperfect for demo purposes.
 */
public class BubbleSort {

    /**
     * Sorts an integer array in ascending order using Bubble Sort.
     * Contains a deliberate off-by-one bug on the inner loop boundary.
     */
    public static void bubbleSort(int[] arr) {
        int n = arr.length;
        // BUG: inner loop should use `j < n - i - 1` to avoid ArrayIndexOutOfBoundsException
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {  // <-- off-by-one: should be j < n - i - 1
                if (arr[j] > arr[j + 1]) {  // <-- will throw ArrayIndexOutOfBoundsException
                    int temp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = temp;
                }
            }
        }
    }

    /**
     * Linear search — returns the index of target, or -1 if not found.
     */
    public static int linearSearch(int[] arr, int target) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == target) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Finds the maximum value in an array.
     * Contains a bug: does not handle empty arrays.
     */
    public static int findMax(int[] arr) {
        // BUG: no check for empty array — will throw ArrayIndexOutOfBoundsException
        int max = arr[0];
        for (int i = 1; i < arr.length; i++) {
            if (arr[i] > max) {
                max = arr[i];
            }
        }
        return max;
    }

    public static void main(String[] args) {
        int[] data = {64, 34, 25, 12, 22, 11, 90};
        bubbleSort(data);
        System.out.println("Sorted array:");
        for (int val : data) {
            System.out.print(val + " ");
        }
    }
}
