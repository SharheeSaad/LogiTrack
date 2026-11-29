package com.logitrack.algorithms;

import com.logitrack.model.Parcel;

/**
 * Algorithm 1 of 2: Stable Recursive MergeSort on raw {@code Parcel[]} arrays.
 *
 * <p>Time Complexity: O(n log n) in best, average, and worst cases.
 * Space Complexity: O(n) auxiliary buffer allocated once per sort invocation.
 * Stability: Uses {@code <=} during merging so elements with equal keys preserve
 * their relative incoming order (such as priority/FIFO order).</p>
 */
public final class ParcelMergeSort {

    private ParcelMergeSort() {
        // Stateless utility class.
    }

    /**
     * Sorts the given {@code parcels} array in-place according to {@code criteria}.
     *
     * @param parcels  array of parcels to sort (must not be null; empty or size-1 arrays are no-ops)
     * @param criteria sorting key (must not be null)
     */
    public static void sort(Parcel[] parcels, SortCriteria criteria) {
        if (parcels == null) {
            throw new IllegalArgumentException("Parcel array to sort must not be null.");
        }
        if (criteria == null) {
            throw new IllegalArgumentException("Sort criteria must not be null.");
        }
        if (parcels.length <= 1) {
            return;
        }
        for (int i = 0; i < parcels.length; i++) {
            if (parcels[i] == null) {
                throw new IllegalArgumentException("Parcel array contains null element at index " + i);
            }
        }

        Parcel[] temp = new Parcel[parcels.length];
        mergeSort(parcels, temp, 0, parcels.length - 1, criteria);
    }

    private static void mergeSort(Parcel[] parcels, Parcel[] temp, int left, int right, SortCriteria criteria) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSort(parcels, temp, left, mid, criteria);
        mergeSort(parcels, temp, mid + 1, right, criteria);
        merge(parcels, temp, left, mid, right, criteria);
    }

    private static void merge(Parcel[] parcels, Parcel[] temp, int left, int mid, int right, SortCriteria criteria) {
        for (int i = left; i <= right; i++) {
            temp[i] = parcels[i];
        }

        int i = left;
        int j = mid + 1;
        int k = left;

        while (i <= mid && j <= right) {
            // Using <= preserves stability: left element wins when keys are equal.
            if (compare(temp[i], temp[j], criteria) <= 0) {
                parcels[k++] = temp[i++];
            } else {
                parcels[k++] = temp[j++];
            }
        }

        while (i <= mid) {
            parcels[k++] = temp[i++];
        }
        while (j <= right) {
            parcels[k++] = temp[j++];
        }
    }

    private static int compare(Parcel a, Parcel b, SortCriteria criteria) {
        switch (criteria) {
            case TRACKING_ID:
                return Integer.compare(a.getTrackingId(), b.getTrackingId());
            case WEIGHT_ASC:
                return Double.compare(a.getWeightKg(), b.getWeightKg());
            case WEIGHT_DESC:
                return Double.compare(b.getWeightKg(), a.getWeightKg());
            case DESTINATION_ZONE:
                return a.getDestinationZone().compareToIgnoreCase(b.getDestinationZone());
            case PRIORITY_ORDER:
                int rankDiff = Integer.compare(a.getPriority().getRank(), b.getPriority().getRank());
                if (rankDiff != 0) {
                    return rankDiff;
                }
                return Long.compare(a.getArrivalSequence(), b.getArrivalSequence());
            default:
                throw new IllegalArgumentException("Unsupported sort criteria: " + criteria);
        }
    }
}
