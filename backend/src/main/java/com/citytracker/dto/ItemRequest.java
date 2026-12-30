
package com.citytracker.dto;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.validation.ValidHttpUrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ItemRequest(

        @NotNull(message = "Meeting ID is required.")
        @Positive(message = "Meeting ID must be positive.")
        Long meetingId,

        @NotBlank(message = "Official item number is required.")
        @Size(max = 50,
                message = "Official item number must not exceed 50 characters.")
        String officialItemNumber,

        @NotBlank(message = "Title is required.")
        @Size(max = 500,
                message = "Title must not exceed 500 characters.")
        String title,

        @NotBlank(message = "Topic is required.")
        @Size(max = 100,
                message = "Topic must not exceed 100 characters.")
        String topic,

        DecisionStatus decisionStatus,

        @Size(max = 2000,
                message = "Decision summary must not exceed 2000 characters.")
        String decisionSummary,

        @Size(max = 2048,
                message = "Resident guidance URL must not exceed 2048 characters.")
        @ValidHttpUrl
        String residentGuidanceUrl

) {

    public ItemRequest {

        officialItemNumber = normalize(officialItemNumber);
        title = normalize(title);
        topic = normalize(topic);
        decisionSummary = normalize(decisionSummary);
        residentGuidanceUrl = normalize(residentGuidanceUrl);

        if (decisionStatus == null) {
            decisionStatus = DecisionStatus.NOT_VERIFIED;
        }
    }

    private static String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }
}
