package com.logitrack.engine;

import com.logitrack.model.Parcel;

/**
 * Generic operation response returned by {@link LogiTrackEngine} for intake and removal calls.
 */
public class OperationResult {

    private final boolean success;
    private final String message;
    private final Parcel parcel;

    public OperationResult(boolean success, String message, Parcel parcel) {
        this.success = success;
        this.message = message;
        this.parcel = parcel;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Parcel getParcel() {
        return parcel;
    }
}
