package com.logitrack.engine;

import com.logitrack.model.Parcel;

/**
 * Comparative lookup report capturing both BST pointer search and Binary Search
 * over the sorted in-order manifest, including step counts and nanosecond latencies.
 */
public class LookupResult {

    private final int trackingId;
    private final Parcel parcel;
    private final int bstComparisons;
    private final long bstLatencyNanos;
    private final int binarySearchIndex;
    private final int binarySearchComparisons;
    private final long binarySearchLatencyNanos;
    private final int totalIndexedRecords;

    public LookupResult(int trackingId, Parcel parcel, int bstComparisons, long bstLatencyNanos,
                        int binarySearchIndex, int binarySearchComparisons,
                        long binarySearchLatencyNanos, int totalIndexedRecords) {
        this.trackingId = trackingId;
        this.parcel = parcel;
        this.bstComparisons = bstComparisons;
        this.bstLatencyNanos = bstLatencyNanos;
        this.binarySearchIndex = binarySearchIndex;
        this.binarySearchComparisons = binarySearchComparisons;
        this.binarySearchLatencyNanos = binarySearchLatencyNanos;
        this.totalIndexedRecords = totalIndexedRecords;
    }

    public int getTrackingId() {
        return trackingId;
    }

    public Parcel getParcel() {
        return parcel;
    }

    public boolean isFound() {
        return parcel != null;
    }

    public int getBstComparisons() {
        return bstComparisons;
    }

    public long getBstLatencyNanos() {
        return bstLatencyNanos;
    }

    public int getBinarySearchIndex() {
        return binarySearchIndex;
    }

    public int getBinarySearchComparisons() {
        return binarySearchComparisons;
    }

    public long getBinarySearchLatencyNanos() {
        return binarySearchLatencyNanos;
    }

    public int getTotalIndexedRecords() {
        return totalIndexedRecords;
    }

    public String getSummary() {
        if (isFound()) {
            return String.format(
                    "Found PKG-%d (%s) | BST: %d steps (%,d ns) | BinarySearch: index %d, %d steps (%,d ns) out of %d records",
                    trackingId, parcel.getStatus().name(), bstComparisons, bstLatencyNanos,
                    binarySearchIndex, binarySearchComparisons, binarySearchLatencyNanos, totalIndexedRecords);
        }
        return String.format(
                "PKG-%d not found | BST: %d steps (%,d ns) | BinarySearch: %d steps (%,d ns) out of %d records",
                trackingId, bstComparisons, bstLatencyNanos,
                binarySearchComparisons, binarySearchLatencyNanos, totalIndexedRecords);
    }
}
