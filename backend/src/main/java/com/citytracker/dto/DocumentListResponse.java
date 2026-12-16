package com.citytracker.dto;

import java.util.List;

public record DocumentListResponse(

        long totalResults,

        List<DocumentResponse> documents

) {

    public DocumentListResponse {

        documents = List.copyOf(documents);

        if (totalResults != documents.size()) {

            throw new IllegalArgumentException(
                    "Total results must match the number of documents."
            );
        }
    }

    public static DocumentListResponse of(
            List<DocumentResponse> documents) {

        return new DocumentListResponse(
                documents.size(),
                documents
        );
    }
}