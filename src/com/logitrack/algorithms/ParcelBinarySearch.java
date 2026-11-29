package com.logitrack.algorithms;

import com.logitrack.model.Parcel;

/**
 * Algorithm 2 of 2: Iterative Binary Search over a manifest sorted ascending by {@code trackingId}.
 *
 * <p>Time Complexity: O(log n) worst/average case, O(1) best case.
 * Space Complexity: O(1) iterative interval halving using {@code mid = low + (high - low) / 2}.</p>
 */
public final class ParcelBinarySearch {

    private ParcelBinarySearch() {
        // Stateless utility class.
    }

    /**
     * Searches {@code sortedManifest} for {@code targetTrackingId}.
     *
     * @param sortedManifest parcel array sorted in ascending order by {@code trackingId}
     * @param targetTrackingId tracking key to locate
     * @return {@link SearchResult} holding index (-1 if absent), parcel, and comparison count
     */
    public static SearchResult search(Parcel[] sortedManifest, int targetTrackingId) {
        if (sortedManifest == null) {
            throw new IllegalArgumentException("Sorted manifest array must not be null.");
        }
        if (targetTrackingId <= 0 || sortedManifest.length == 0) {
            return new SearchResult(-1, null, 0, sortedManifest.length);
        }

        int low = 0;
        int high = sortedManifest.length - 1;
        int comparisons = 0;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            Parcel midParcel = sortedManifest[mid];
            if (midParcel == null) {
                throw new IllegalArgumentException("Sorted manifest contains null element at index " + mid);
            }

            comparisons++;
            int midId = midParcel.getTrackingId();

            if (midId == targetTrackingId) {
                return new SearchResult(mid, midParcel, comparisons, sortedManifest.length);
            }
            if (midId < targetTrackingId) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }

        return new SearchResult(-1, null, comparisons, sortedManifest.length);
    }
}
