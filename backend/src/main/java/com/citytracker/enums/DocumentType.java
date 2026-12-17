package com.citytracker.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DocumentType {

    AGENDA("agenda"),
    STAFF_REPORT("staff_report"),
    MINUTES("minutes"),
    OFFICIAL_DISCUSSION_RECORD("official_discussion_record"),
    OFFICIAL_ACTION_RECORD("official_action_record");

    private final String value;

    DocumentType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static DocumentType fromValue(String value) {

        for (DocumentType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }

        throw new IllegalArgumentException(
                "Invalid document type: " + value
        );
    }
}