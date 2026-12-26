package com.awfs.backend.program.domain;

/** Allowed plan lengths. Only 1, 3, 6 or 12 months. */
public enum DurationType {
    MONTHLY(1), QUARTERLY(3), HALF_YEARLY(6), ANNUAL(12);

    private final int months;

    DurationType(int months) {
        this.months = months;
    }

    public int getMonths() {
        return months;
    }
}
