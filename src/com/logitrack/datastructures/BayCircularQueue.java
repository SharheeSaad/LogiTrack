package com.logitrack.datastructures;

import com.logitrack.model.DeliveryBay;
import com.logitrack.model.Parcel;

/**
 * Data Structure 2 of 3: Fixed-Capacity Circular Queue for Loading Bays.
 *
 * <p>Cycles delivery vans through a fixed ring of loading bays in strict O(1) time
 * using modulo arithmetic ({@code (index + 1) % capacity}) without shifting array
 * elements. Exposes front and rear pointer indices for live status monitoring.</p>
 */
public class BayCircularQueue {

    public static final int DEFAULT_BAY_COUNT = 4;

    private final DeliveryBay[] bays;
    private int front;
    private int rear;
    private int count;
    private final int capacity;

    public BayCircularQueue() {
        this(DEFAULT_BAY_COUNT);
    }

    public BayCircularQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Circular queue capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
        this.bays = new DeliveryBay[capacity];
        this.front = 0;
        this.rear = -1;
        this.count = 0;
    }

    /**
     * Enqueues a delivery bay at the rear of the circular buffer in O(1) time.
     *
     * @param bay non-null delivery bay
     * @throws IllegalArgumentException if {@code bay} is null
     * @throws IllegalStateException    if the circular queue is full
     */
    public void enqueue(DeliveryBay bay) {
        if (bay == null) {
            throw new IllegalArgumentException("Cannot enqueue a null delivery bay.");
        }
        if (isFull()) {
            throw new IllegalStateException("BayCircularQueue is at full capacity (" + capacity + ").");
        }
        rear = (rear + 1) % capacity;
        bays[rear] = bay;
        count++;
    }

    /**
     * Dequeues and returns the active front delivery bay in O(1) time.
     *
     * @return front {@link DeliveryBay}, or {@code null} if empty
     */
    public DeliveryBay dequeue() {
        if (isEmpty()) {
            return null;
        }
        DeliveryBay bay = bays[front];
        bays[front] = null;
        front = (front + 1) % capacity;
        count--;
        return bay;
    }

    /**
     * Returns the current front bay without removing it in O(1) time.
     *
     * @return active front {@link DeliveryBay}, or {@code null} if empty
     */
    public DeliveryBay peekFront() {
        if (isEmpty()) {
            return null;
        }
        return bays[front];
    }

    /**
     * Dequeues the completed front bay, dispatches and resets its parcels with
     * {@code nextVanId}, and re-enqueues it at the rear in O(1) time.
     *
     * @param nextVanId replacement van identifier assigned to the rotated bay
     * @return parcels dispatched during this bay rotation
     * @throws IllegalStateException if the circular queue is empty
     */
    public Parcel[] rotateActiveBay(String nextVanId) {
        if (isEmpty()) {
            throw new IllegalStateException("Cannot rotate an empty BayCircularQueue.");
        }
        DeliveryBay activeBay = dequeue();
        Parcel[] dispatched = activeBay.dispatchAndReset(nextVanId);
        enqueue(activeBay);
        return dispatched;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public boolean isFull() {
        return count == capacity;
    }

    /**
     * Clears all bay references and resets circular pointers to empty state.
     */
    public void clear() {
        for (int i = 0; i < capacity; i++) {
            bays[i] = null;
        }
        front = 0;
        rear = -1;
        count = 0;
    }

    public int getCount() {
        return count;
    }

    public int getCapacity() {
        return capacity;
    }

    /**
     * Returns the current front array index, or {@code -1} when empty.
     */
    public int getFrontIndex() {
        return isEmpty() ? -1 : front;
    }

    /**
     * Returns the current rear array index, or {@code -1} when empty.
     */
    public int getRearIndex() {
        return isEmpty() ? -1 : rear;
    }

    /**
     * Returns a slot-by-slot copy of the underlying circular buffer (indices 0 to capacity - 1)
     * so callers can inspect physical array slots alongside front/rear pointers.
     */
    public DeliveryBay[] getSlotSnapshot() {
        DeliveryBay[] snapshot = new DeliveryBay[capacity];
        for (int i = 0; i < capacity; i++) {
            snapshot[i] = bays[i];
        }
        return snapshot;
    }

    /**
     * Returns bays ordered logically from front to rear without modifying queue state.
     */
    public DeliveryBay[] getLogicalOrderSnapshot() {
        DeliveryBay[] ordered = new DeliveryBay[count];
        for (int i = 0; i < count; i++) {
            ordered[i] = bays[(front + i) % capacity];
        }
        return ordered;
    }
}
