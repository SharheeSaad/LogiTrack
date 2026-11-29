package com.logitrack.algorithms;

import com.logitrack.model.Parcel;

/**
 * Immutable result returned by {@link ParcelBinarySearch}, encapsulating the matched
 * array index (or -1), matched {@link Parcel}, exact comparison count, and dataset size.
 */
public class SearchResult {

    private final int index;
    private final Parcel parcel;
    private final int comparisons;
    private final int totalRecords;

    public SearchResult(int index, Parcel parcel, int comparisons, int totalRecords) {
        this.index = index;
        this.parcel = parcel;
        this.comparisons = comparisons;
        this.totalRecords = totalRecords;
    }

    public int getIndex() {
        return index;
    }

    public Parcel getParcel() {
        return parcel;
    }

    public boolean isFound() {
        return index >= 0 && parcel != null;
    }

    public int getComparisons() {
        return comparisons;
    }

    public int getTotalRecords() {
        return totalRecords;
    }

    public String getSummary(int targetTrackingId) {
        if (isFound()) {
            return String.format("Located PKG-%d at index %d in %d step(s) out of %,d records",
                    targetTrackingId, index, comparisons, totalRecords);
        }
        return String.format("PKG-%d not found after %d step(s) out of %,d records",
                targetTrackingId, comparisons, totalRecords);
    }
}
