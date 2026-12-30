package com.citytracker.extraction;

public record ExtractedPdfPage(

        int pageNumber,

        String text

) {

    public ExtractedPdfPage {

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