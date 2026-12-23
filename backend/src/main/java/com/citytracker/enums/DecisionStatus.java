
package com.citytracker.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DecisionStatus {

    SCHEDULED("scheduled"),
    RECOMMENDED("recommended"),
    DISCUSSED("discussed"),
    APPROVED("approved"),
    NOT_VERIFIED("not_verified");

    private final String value;

    DecisionStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static DecisionStatus fromValue(String value) {

        for (DecisionStatus status : values()) {
            if (status.value.equals(value)) {
                return status;
            }
        }

        throw new IllegalArgumentException(
                "Invalid decision status: " + value
        );
    }
}
