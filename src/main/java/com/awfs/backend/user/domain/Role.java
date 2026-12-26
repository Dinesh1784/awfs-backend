package com.awfs.backend.user.domain;

/** User role. The label is prefixed to person_code for display (e.g. MEM-26A001). */
public enum Role {
    MEMBER("MEM"),
    STAFF("STF"),
    TRAINER("TRA");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String display(String personCode) {
        return label + "-" + personCode;
    }
}
