package com.citytracker.extraction;

import com.citytracker.enums.ExtractionState;

import java.util.List;

public record PdfExtractionResult(

        ExtractionState extractionState,

        List<ExtractedPdfPage> pages

) {

    public PdfExtractionResult {

        if (extractionState == null) {
            throw new IllegalArgumentException(
                    "Extraction state must not be null."
            );
        }

        if (pages == null) {
            throw new IllegalArgumentException(
                    "Extracted pages must not be null."
            );
        }

        // Create an immutable copy of the extracted pages.
        pages = List.copyOf(pages);

        if (extractionState == ExtractionState.EXTRACTED) {

            if (pages.isEmpty()) {
                throw new IllegalArgumentException(
                        "Successful extraction must contain pages."
                );
            }

            boolean containsReadableText = pages.stream()
                    .anyMatch(page -> !page.text().isBlank());

            if (!containsReadableText) {
                throw new IllegalArgumentException(
                        "Successful extraction must contain readable text."
                );
            }

            for (int i = 0; i < pages.size(); i++) {

                if (pages.get(i).pageNumber() != i + 1) {
                    throw new IllegalArgumentException(
                            "Extracted pages must be sequential."
                    );
                }
            }

        } else if (!pages.isEmpty()) {

            throw new IllegalArgumentException(
                    "Unsuccessful or pending extraction must not contain pages."
            );
        }
    }

    public static PdfExtractionResult extracted(
            List<ExtractedPdfPage> pages) {

        return new PdfExtractionResult(
                ExtractionState.EXTRACTED,
                pages
        );
    }

    public static PdfExtractionResult manualRequired() {

        return new PdfExtractionResult(
                ExtractionState.MANUAL_REQUIRED,
                List.of()
        );
    }

    public static PdfExtractionResult pending() {

        return new PdfExtractionResult(
                ExtractionState.PENDING,
                List.of()
        );
    }
}