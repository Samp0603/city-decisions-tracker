
package com.citytracker.dto;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.exception.InvalidItemRequestException;

import java.time.LocalDate;
import java.util.Locale;

public record PublicSearchFilter(

        String keyword,

        String city,

        String topic,

        LocalDate meetingDate,

        DecisionStatus decisionStatus

) {

    public PublicSearchFilter {

        keyword = normalize(keyword);
        city = normalize(city);
        topic = normalize(topic);

        validateLength(keyword, 500, "keyword");
        validateLength(city, 100, "city");
        validateLength(topic, 100, "topic");
    }

    private static String normalize(String value) {

        if (value == null) {
            return null;
        }

        String normalized = value.strip();

        return normalized.isEmpty() ? null : normalized;
    }

    private static void validateLength(
            String value,
            int maximumLength,
            String fieldName) {

        if (value != null && value.length() > maximumLength) {

            throw new InvalidItemRequestException(
                    fieldName + " must not exceed "
                            + maximumLength + " characters."
            );
        }
    }

    public String keywordPattern() {

        if (keyword == null) {
            return null;
        }

        String escapedKeyword = keyword
                .toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");

        return "%" + escapedKeyword + "%";
    }

    public String decisionStatusValue() {

        return decisionStatus == null
                ? null
                : decisionStatus.getValue();
    }
}
