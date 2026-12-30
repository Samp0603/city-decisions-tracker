
package com.citytracker.dto;

import com.citytracker.enums.SourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EvidenceRequest(

        @NotNull(message = "Document ID is required")
        @Positive(message = "Document ID must be positive")
        Long documentId,

        @NotBlank(message = "Page or section is required")
        @Size(
                max = 50,
                message = "Page or section must not exceed 50 characters"
        )
        String pageOrSection,

        @NotBlank(message = "Evidence excerpt is required")
        String excerpt,

        @NotNull(message = "Source type is required")
        SourceType sourceType

) {

    public EvidenceRequest {
        pageOrSection = normalize(pageOrSection);
        excerpt = normalize(excerpt);
    }

    private static String normalize(String value) {

        if (value == null) {
            return null;
        }

        String normalized = value.strip();

        return normalized.isEmpty() ? null : normalized;
    }
}
