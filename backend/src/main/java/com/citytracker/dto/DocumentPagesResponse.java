package com.citytracker.dto;

import com.citytracker.enums.ExtractionState;

import java.util.List;

public record DocumentPagesResponse(

        Long documentId,

        ExtractionState extractionState,

        List<DocumentPageResponse> pages

) {

    public DocumentPagesResponse {

        if (documentId == null || documentId < 1) {

            throw new IllegalArgumentException(
                    "Document ID must be greater than zero."
            );
        }

        if (extractionState == null) {

            throw new IllegalArgumentException(
                    "Extraction state must not be null."
            );
        }

        pages = List.copyOf(pages);

        if (extractionState == ExtractionState.EXTRACTED) {

            if (pages.isEmpty()) {

                throw new IllegalArgumentException(
                        "Extracted documents must contain pages."
                );
            }

            for (int i = 0; i < pages.size(); i++) {

                if (pages.get(i).pageNumber() != i + 1) {

                    throw new IllegalArgumentException(
                            "Document pages must be sequential."
                    );
                }
            }

        } else if (!pages.isEmpty()) {

            throw new IllegalArgumentException(
                    "Pending or manual-required documents must not contain extracted pages."
            );
        }
    }
}