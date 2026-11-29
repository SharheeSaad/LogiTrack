package com.logitrack.engine;

import com.logitrack.model.Parcel;

/**
 * Result of dispatching the highest-priority parcel from the intake queue into the
 * active loading bay (including optional circular bay rotation metadata when full).
 */
public class DispatchResult {

    private final boolean dispatched;
    private final Parcel parcel;
    private final int bayNumber;
    private final String vanId;
    private final int bayLoadAfter;
    private final int bayCapacity;
    private final boolean bayRotated;
    private final String replacementVanId;
    private final Parcel[] dispatchedBatch;
    private final String message;

    public DispatchResult(boolean dispatched, Parcel parcel, int bayNumber, String vanId,
                          int bayLoadAfter, int bayCapacity, boolean bayRotated,
                          String replacementVanId, Parcel[] dispatchedBatch, String message) {
        this.dispatched = dispatched;
        this.parcel = parcel;
        this.bayNumber = bayNumber;
        this.vanId = vanId;
        this.bayLoadAfter = bayLoadAfter;
        this.bayCapacity = bayCapacity;
        this.bayRotated = bayRotated;
        this.replacementVanId = replacementVanId;
        this.dispatchedBatch = dispatchedBatch;
        this.message = message;
    }

    public boolean isDispatched() {
        return dispatched;
    }

    public Parcel getParcel() {
        return parcel;
    }

    public int getBayNumber() {
        return bayNumber;
    }

    public String getVanId() {
        return vanId;
    }

    public int getBayLoadAfter() {
        return bayLoadAfter;
    }

    public int getBayCapacity() {
        return bayCapacity;
    }

    public boolean isBayRotated() {
        return bayRotated;
    }

    public String getReplacementVanId() {
        return replacementVanId;
    }

    public Parcel[] getDispatchedBatch() {
        return dispatchedBatch;
    }

    public String getMessage() {
        return message;
    }
}
