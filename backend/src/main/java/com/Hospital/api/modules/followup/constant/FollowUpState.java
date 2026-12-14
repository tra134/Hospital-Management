package com.Hospital.api.modules.followup.constant;

public enum FollowUpState {
    /** Waiting for the day before the visit. */
    PENDING,
    /** The patient has been reminded. */
    SENT,
    /** The doctor removed the date. */
    CANCELLED
}
