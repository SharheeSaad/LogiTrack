package com.logitrack.engine;

import com.logitrack.algorithms.SortCriteria;
import com.logitrack.model.Parcel;

/**
 * Sorted dispatch manifest paired with the {@link SortCriteria} applied and measured sort time.
 */
public class ManifestResult {

    private final Parcel[] parcels;
    private final SortCriteria criteria;
    private final long elapsedNanos;

    public ManifestResult(Parcel[] parcels, SortCriteria criteria, long elapsedNanos) {
        this.parcels = parcels;
        this.criteria = criteria;
        this.elapsedNanos = elapsedNanos;
    }

    public Parcel[] getParcels() {
        return parcels;
    }

    public SortCriteria getCriteria() {
        return criteria;
    }

    public long getElapsedNanos() {
        return elapsedNanos;
    }

    public double getElapsedMillis() {
        return elapsedNanos / 1_000_000.0;
    }
}
