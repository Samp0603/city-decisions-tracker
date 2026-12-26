
package com.citytracker.dto;

import com.citytracker.enums.PublicationState;

public record ItemPublicationResponse(

        boolean success,

        Long itemId,

        PublicationState publicationState,

        String message

) {

    public static ItemPublicationResponse published(
            Long itemId) {

        return new ItemPublicationResponse(
                true,
                itemId,
                PublicationState.PUBLISHED,
                "Item published successfully."
        );
    }
}
