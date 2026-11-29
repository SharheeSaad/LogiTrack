package com.logitrack.datastructures;

import com.logitrack.model.Parcel;

/**
 * Data Structure 1 of 3: Custom Array-Backed Min-Heap Priority Queue.
 *
 * <p>Stages incoming parcels by urgency tier ({@code CRITICAL} &lt; {@code EXPRESS} &lt;
 * {@code STANDARD}) and resolves equal priorities in strict FIFO arrival order using
 * {@link Parcel#hasHigherPriorityThan(Parcel)}. Built completely from scratch over a raw
 * {@code Parcel[]} array without any {@code java.util} collections.</p>
 */
public class ParcelPriorityQueue {

    private static final int DEFAULT_CAPACITY = 16;

    private Parcel[] heap;
    private int size;
    private int capacity;

    public ParcelPriorityQueue() {
        this(DEFAULT_CAPACITY);
    }

    public ParcelPriorityQueue(int initialCapacity) {
        if (initialCapacity <= 0) {
            throw new IllegalArgumentException("Initial heap capacity must be positive: " + initialCapacity);
        }
        this.capacity = initialCapacity;
        this.heap = new Parcel[this.capacity];
        this.size = 0;
    }

    /**
     * Inserts a parcel into the min-heap in O(log n) amortized time.
     * Dynamically doubles backing array capacity via manual array copy when full.
     *
     * @param parcel non-null parcel to stage
     */
    public void enqueue(Parcel parcel) {
        if (parcel == null) {
            throw new IllegalArgumentException("Cannot enqueue a null parcel.");
        }
        if (size == capacity) {
            resize();
        }
        heap[size] = parcel;
        size++;
        siftUp(size - 1);
    }

    /**
     * Removes and returns the highest-priority parcel from the root in O(log n) time.
     *
     * @return highest-priority parcel, or {@code null} if the queue is empty
     */
    public Parcel dequeue() {
        if (size == 0) {
            return null;
        }
        Parcel root = heap[0];
        heap[0] = heap[size - 1];
        heap[size - 1] = null;
        size--;
        if (size > 0) {
            siftDown(0);
        }
        return root;
    }

    /**
     * Returns the highest-priority parcel without removing it in O(1) time.
     *
     * @return root parcel, or {@code null} if empty
     */
    public Parcel peek() {
        if (size == 0) {
            return null;
        }
        return heap[0];
    }

    /**
     * Cancels and removes a queued parcel matching {@code trackingId} while preserving
     * the min-heap invariant in O(n) search + O(log n) heap repair time.
     *
     * @param trackingId tracking key to cancel
     * @return true if the parcel was present and removed; false otherwise
     */
    public boolean removeByTrackingId(int trackingId) {
        int targetIndex = -1;
        for (int i = 0; i < size; i++) {
            if (heap[i].getTrackingId() == trackingId) {
                targetIndex = i;
                break;
            }
        }
        if (targetIndex == -1) {
            return false;
        }

        int lastIndex = size - 1;
        if (targetIndex == lastIndex) {
            heap[lastIndex] = null;
            size--;
            return true;
        }

        heap[targetIndex] = heap[lastIndex];
        heap[lastIndex] = null;
        size--;

        // Replacement node from the end of the heap may belong higher or lower in the tree.
        siftUp(targetIndex);
        siftDown(targetIndex);
        return true;
    }

    /**
     * Returns a non-mutating snapshot of all queued parcels in exact dispatch priority order.
     * Copies internal array manually and extracts sequentially from the clone.
     */
    public Parcel[] getOrderedSnapshot() {
        if (size == 0) {
            return new Parcel[0];
        }
        ParcelPriorityQueue clone = new ParcelPriorityQueue(size);
        for (int i = 0; i < size; i++) {
            clone.heap[i] = this.heap[i];
        }
        clone.size = this.size;

        Parcel[] ordered = new Parcel[size];
        for (int i = 0; i < ordered.length; i++) {
            ordered[i] = clone.dequeue();
        }
        return ordered;
    }

    public int getSize() {
        return size;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Removes all staged parcels from the heap in O(n) time.
     */
    public void clear() {
        for (int i = 0; i < size; i++) {
            heap[i] = null;
        }
        size = 0;
    }

    private void resize() {
        int newCapacity = capacity * 2;
        Parcel[] expanded = new Parcel[newCapacity];
        for (int i = 0; i < size; i++) {
            expanded[i] = heap[i];
        }
        this.heap = expanded;
        this.capacity = newCapacity;
    }

    private void siftUp(int index) {
        int current = index;
        while (current > 0) {
            int parent = (current - 1) / 2;
            if (heap[current].hasHigherPriorityThan(heap[parent])) {
                swap(current, parent);
                current = parent;
            } else {
                break;
            }
        }
    }

    private void siftDown(int index) {
        int current = index;
        while (true) {
            int left = 2 * current + 1;
            int right = 2 * current + 2;
            int best = current;

            if (left < size && heap[left].hasHigherPriorityThan(heap[best])) {
                best = left;
            }
            if (right < size && heap[right].hasHigherPriorityThan(heap[best])) {
                best = right;
            }
            if (best == current) {
                break;
            }
            swap(current, best);
            current = best;
        }
    }

    private void swap(int i, int j) {
        Parcel temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
    }
}
