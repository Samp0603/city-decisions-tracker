package com.citytracker.dto;

public record DocumentPageResponse(

        int pageNumber,

        String text

) {

    public DocumentPageResponse {

        if (pageNumber < 1) {

            throw new IllegalArgumentException(
                    "Page number must be greater than zero."
            );
        }

        if (text == null) {

            throw new IllegalArgumentException(
                    "Page text must not be null."
            );
        }
    }
}