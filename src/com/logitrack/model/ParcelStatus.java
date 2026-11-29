package com.logitrack.model;

/**
 * Represents the lifecycle state of a parcel inside the LogiTrack sorting hub.
 */
public enum ParcelStatus {
    IN_QUEUE("In Priority Queue", "Waiting at Dock"),
    LOADED_IN_BAY("Loaded in Delivery Bay", "Loaded in Van"),
    DISPATCHED("Dispatched", "Dispatched");

    private final String label;
    private final String friendlyLabel;

    ParcelStatus(String label, String friendlyLabel) {
        this.label = label;
        this.friendlyLabel = friendlyLabel;
    }

    public String getLabel() {
        return label;
    }

    public String getFriendlyLabel() {
        return friendlyLabel;
    }

    @Override
    public String toString() {
        return label;
    }
}
