
package com.citytracker.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum SourceType {

    AGENDA("agenda"),
    STAFF_REPORT("staff_report"),
    MINUTES("minutes"),
    OFFICIAL_DISCUSSION_RECORD("official_discussion_record"),
    OFFICIAL_ACTION_RECORD("official_action_record");

    private final String value;

    SourceType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static SourceType fromValue(String value) {

        for (SourceType sourceType : values()) {
            if (sourceType.value.equals(value)) {
                return sourceType;
            }
        }

        throw new IllegalArgumentException(
                "Invalid source type: " + value
        );
    }
}
