package com.logitrack.model;

/**
 * Represents a physical courier loading bay serving an assigned delivery van.
 * Uses a fixed-size raw array to hold parcels up to its van capacity (default 3)
 * before dispatching and rotating to the rear of the circular bay queue.
 */
public class DeliveryBay {

    public static final int DEFAULT_CAPACITY = 3;

    private final int bayNumber;
    private String vanId;
    private final int capacity;
    private final Parcel[] loadedParcels;
    private int currentLoad;

    /**
     * Constructs a loading bay with the default van capacity of 3 parcels.
     */
    public DeliveryBay(int bayNumber, String vanId) {
        this(bayNumber, vanId, DEFAULT_CAPACITY);
    }

    /**
     * Constructs a loading bay with a custom capacity.
     */
    public DeliveryBay(int bayNumber, String vanId, int capacity) {
        if (bayNumber <= 0) {
            throw new IllegalArgumentException("Bay number must be positive: " + bayNumber);
        }
        if (vanId == null || vanId.trim().isEmpty()) {
            throw new IllegalArgumentException("Van ID must not be empty.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Bay capacity must be positive: " + capacity);
        }
        this.bayNumber = bayNumber;
        this.vanId = vanId.trim();
        this.capacity = capacity;
        this.loadedParcels = new Parcel[capacity];
        this.currentLoad = 0;
    }

    /**
     * Loads a parcel into the bay and transitions its status to {@link ParcelStatus#LOADED_IN_BAY}.
     *
     * @param parcel parcel to load into the van
     * @throws IllegalArgumentException if parcel is null
     * @throws IllegalStateException    if the bay is already at full capacity
     */
    public void loadParcel(Parcel parcel) {
        if (parcel == null) {
            throw new IllegalArgumentException("Cannot load a null parcel into bay " + bayNumber);
        }
        if (isFull()) {
            throw new IllegalStateException("DeliveryBay " + bayNumber + " (" + vanId + ") is full.");
        }
        loadedParcels[currentLoad++] = parcel;
        parcel.setStatus(ParcelStatus.LOADED_IN_BAY);
    }

    /**
     * Returns true when the bay has reached its maximum parcel capacity.
     */
    public boolean isFull() {
        return currentLoad >= capacity;
    }

    /**
     * Returns true when zero parcels are currently loaded in the bay.
     */
    public boolean isEmpty() {
        return currentLoad == 0;
    }

    /**
     * Marks all currently loaded parcels as {@link ParcelStatus#DISPATCHED},
     * clears the loading bay slots, and assigns the incoming replacement van ID.
     *
     * @param nextVanId identifier of the next van docking at this bay
     * @return snapshot array of the parcels dispatched in this batch
     */
    public Parcel[] dispatchAndReset(String nextVanId) {
        if (nextVanId == null || nextVanId.trim().isEmpty()) {
            throw new IllegalArgumentException("Next van ID must not be empty.");
        }
        Parcel[] dispatched = new Parcel[currentLoad];
        for (int i = 0; i < currentLoad; i++) {
            Parcel parcel = loadedParcels[i];
            parcel.setStatus(ParcelStatus.DISPATCHED);
            dispatched[i] = parcel;
            loadedParcels[i] = null;
        }
        currentLoad = 0;
        this.vanId = nextVanId.trim();
        return dispatched;
    }

    public int getBayNumber() {
        return bayNumber;
    }

    public String getVanId() {
        return vanId;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getCurrentLoad() {
        return currentLoad;
    }

    /**
     * Returns a defensive copy of the currently loaded parcels in load order.
     */
    public Parcel[] getLoadedParcelsSnapshot() {
        Parcel[] copy = new Parcel[currentLoad];
        for (int i = 0; i < currentLoad; i++) {
            copy[i] = loadedParcels[i];
        }
        return copy;
    }

    @Override
    public String toString() {
        return String.format("Bay-%d (%s) [%d/%d]", bayNumber, vanId, currentLoad, capacity);
    }
}
