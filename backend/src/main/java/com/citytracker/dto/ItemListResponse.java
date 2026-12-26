
package com.citytracker.dto;

import java.util.List;

public record ItemListResponse(

        long totalResults,

        List<ItemSummaryResponse> items

) {

    public ItemListResponse {

        items = List.copyOf(items);

        if (totalResults != items.size()) {

            throw new IllegalArgumentException(
                    "Total results must match the number of items."
            );
        }
    }

    public static ItemListResponse of(
            List<ItemSummaryResponse> items) {

        return new ItemListResponse(
                items.size(),
                items
        );
    }
}
