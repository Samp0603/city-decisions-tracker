
package com.citytracker.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum PublicationState {

    DRAFT("draft"),
    PUBLISHED("published");

    private final String value;

    PublicationState(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static PublicationState fromValue(String value) {

        for (PublicationState state : values()) {
            if (state.value.equals(value)) {
                return state;
            }
        }

        throw new IllegalArgumentException(
                "Invalid publication state: " + value
        );
    }
}
