package com.logitrack.model;

/**
 * Domain model representing a single parcel processed by the LogiTrack courier hub.
 * Tracks identity, cargo description, recipient, destination, physical weight,
 * priority rank, FIFO arrival sequence, and lifecycle state.
 */
public class Parcel {

    public static final String DEFAULT_CARGO_ITEM = "General Cargo";

    private static long nextArrivalSequence = 0L;

    private final int trackingId;
    private final String recipientName;
    private final String cargoItem;
    private final String destinationZone;
    private final double weightKg;
    private final PriorityLevel priority;
    private final long arrivalSequence;
    private ParcelStatus status;

    /**
     * Creates a parcel with default cargo description and auto-assigned arrival sequence.
     */
    public Parcel(int trackingId, String recipientName, String destinationZone,
                  double weightKg, PriorityLevel priority) {
        this(trackingId, recipientName, DEFAULT_CARGO_ITEM, destinationZone, weightKg,
                priority, allocateNextSequence());
    }

    /**
     * Creates a parcel with an explicit cargo item and auto-assigned arrival sequence.
     */
    public Parcel(int trackingId, String recipientName, String cargoItem, String destinationZone,
                  double weightKg, PriorityLevel priority) {
        this(trackingId, recipientName, cargoItem, destinationZone, weightKg,
                priority, allocateNextSequence());
    }

    /**
     * Creates a parcel with an explicit arrival sequence (useful for deterministic testing).
     */
    public Parcel(int trackingId, String recipientName, String destinationZone,
                  double weightKg, PriorityLevel priority, long arrivalSequence) {
        this(trackingId, recipientName, DEFAULT_CARGO_ITEM, destinationZone, weightKg,
                priority, arrivalSequence);
    }

    /**
     * Full constructor specifying all domain fields and explicit arrival sequence.
     */
    public Parcel(int trackingId, String recipientName, String cargoItem, String destinationZone,
                  double weightKg, PriorityLevel priority, long arrivalSequence) {
        if (trackingId <= 0) {
            throw new IllegalArgumentException("Tracking ID must be a positive integer: " + trackingId);
        }
        if (recipientName == null || recipientName.trim().isEmpty()) {
            throw new IllegalArgumentException("Recipient name must not be empty.");
        }
        if (destinationZone == null || destinationZone.trim().isEmpty()) {
            throw new IllegalArgumentException("Destination zone must not be empty.");
        }
        if (Double.isNaN(weightKg) || Double.isInfinite(weightKg) || weightKg <= 0.0) {
            throw new IllegalArgumentException("Parcel weight must be a finite positive number: " + weightKg);
        }
        if (priority == null) {
            throw new IllegalArgumentException("Priority level must not be null.");
        }
        if (arrivalSequence <= 0L) {
            throw new IllegalArgumentException("Arrival sequence must be positive: " + arrivalSequence);
        }

        this.trackingId = trackingId;
        this.recipientName = recipientName.trim();
        this.cargoItem = (cargoItem == null || cargoItem.trim().isEmpty())
                ? DEFAULT_CARGO_ITEM
                : cargoItem.trim();
        this.destinationZone = destinationZone.trim();
        this.weightKg = weightKg;
        this.priority = priority;
        this.arrivalSequence = arrivalSequence;
        this.status = ParcelStatus.IN_QUEUE;
    }

    private static synchronized long allocateNextSequence() {
        return ++nextArrivalSequence;
    }

    /**
     * Resets the internal arrival sequence counter (intended for test isolation).
     */
    public static synchronized void resetSequenceCounter() {
        nextArrivalSequence = 0L;
    }

    /**
     * Determines whether this parcel should be dispatched ahead of {@code other}.
     * Compares urgency rank first (lower rank = higher priority), then falls back
     * to {@code arrivalSequence} so parcels of equal urgency maintain strict FIFO order.
     */
    public boolean hasHigherPriorityThan(Parcel other) {
        if (other == null) {
            throw new IllegalArgumentException("Cannot compare priority against a null parcel.");
        }
        int rankDiff = Integer.compare(this.priority.getRank(), other.priority.getRank());
        if (rankDiff != 0) {
            return rankDiff < 0;
        }
        return this.arrivalSequence < other.arrivalSequence;
    }

    public int getTrackingId() {
        return trackingId;
    }

    public String getFormattedId() {
        return "PKG-" + trackingId;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getCargoItem() {
        return cargoItem;
    }

    public String getDestinationZone() {
        return destinationZone;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public PriorityLevel getPriority() {
        return priority;
    }

    public long getArrivalSequence() {
        return arrivalSequence;
    }

    public ParcelStatus getStatus() {
        return status;
    }

    public void setStatus(ParcelStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Parcel status must not be null.");
        }
        this.status = status;
    }

    @Override
    public String toString() {
        return String.format("%s [%s | %s | %s | %.2f kg | seq=%d | %s | %s]",
                getFormattedId(), priority.getLabel(), cargoItem, destinationZone, weightKg,
                arrivalSequence, recipientName, status.name());
    }
}
