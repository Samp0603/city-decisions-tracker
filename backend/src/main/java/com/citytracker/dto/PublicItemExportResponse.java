package com.citytracker.dto;

import java.util.List;
import java.util.Objects;

public record PublicItemExportResponse(

        long totalResults,

        List<PublicItemDetailResponse> items

) {

    public PublicItemExportResponse {

        Objects.requireNonNull(
                items,
                "Items must not be null."
        );

        items = List.copyOf(items);

        if (totalResults != items.size()) {

            throw new IllegalArgumentException(
                    "Total results must match the number of items."
            );
        }
    }

    public static PublicItemExportResponse of(
            List<PublicItemDetailResponse> items
    ) {

        Objects.requireNonNull(
                items,
                "Items must not be null."
        );

        return new PublicItemExportResponse(
                items.size(),
                items
        );
    }
}
