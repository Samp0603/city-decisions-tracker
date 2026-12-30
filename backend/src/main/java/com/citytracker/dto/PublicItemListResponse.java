
package com.citytracker.dto;

import java.util.List;

public record PublicItemListResponse(

        long totalResults,

        List<PublicItemSummaryResponse> items

) {

    public PublicItemListResponse {

        items = List.copyOf(items);

        if (totalResults != items.size()) {

            throw new IllegalArgumentException(
                    "Total results must match the number of items."
            );
        }
    }

    public static PublicItemListResponse of(
            List<PublicItemSummaryResponse> items) {

        return new PublicItemListResponse(
                items.size(),
                items
        );
    }
}
