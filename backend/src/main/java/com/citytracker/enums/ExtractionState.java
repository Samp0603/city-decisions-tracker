package com.citytracker.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ExtractionState {

    PENDING("pending"),
    EXTRACTED("extracted"),
    MANUAL_REQUIRED("manual_required");

    private final String value;

    ExtractionState(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static ExtractionState fromValue(String value) {

        for (ExtractionState state : values()) {
            if (state.value.equals(value)) {
                return state;
            }
        }

        throw new IllegalArgumentException(
                "Invalid extraction state: " + value
        );
    }
}