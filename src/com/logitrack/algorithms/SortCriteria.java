package com.logitrack.algorithms;

/**
 * Sorting keys supported by {@link ParcelMergeSort}.
 */
public enum SortCriteria {
    TRACKING_ID("Tracking ID (Ascending)"),
    WEIGHT_ASC("Weight (Lightest First)"),
    WEIGHT_DESC("Weight (Heaviest First)"),
    DESTINATION_ZONE("Destination Zone (A-Z)"),
    PRIORITY_ORDER("Priority Tier (FIFO)");

    private final String label;

    SortCriteria(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
