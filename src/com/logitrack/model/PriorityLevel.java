package com.logitrack.model;

/**
 * Urgency tier assigned to incoming parcels.
 * Lower numeric rank corresponds to higher dispatch priority in the Min-Heap.
 */
public enum PriorityLevel {
    CRITICAL(1, "CRITICAL", "URGENT"),
    EXPRESS(2, "EXPRESS", "EXPRESS"),
    STANDARD(3, "STANDARD", "STANDARD");

    private final int rank;
    private final String label;
    private final String friendlyLabel;

    PriorityLevel(int rank, String label, String friendlyLabel) {
        this.rank = rank;
        this.label = label;
        this.friendlyLabel = friendlyLabel;
    }

    /**
     * Returns the numeric heap rank (1 = highest urgency, 3 = lowest urgency).
     */
    public int getRank() {
        return rank;
    }

    public String getLabel() {
        return label;
    }

    public String getFriendlyLabel() {
        return friendlyLabel;
    }

    public String getDisplayLabel(boolean dsaMode) {
        return dsaMode ? label : friendlyLabel;
    }

    @Override
    public String toString() {
        return label;
    }
}
