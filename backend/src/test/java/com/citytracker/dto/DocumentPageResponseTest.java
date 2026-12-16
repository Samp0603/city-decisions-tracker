package com.citytracker.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentPageResponseTest {

    @Test
    void shouldCreateValidDocumentPage() {

        DocumentPageResponse response =
                new DocumentPageResponse(
                        5,
                        "Winter Storm Season Preparation"
                );

        assertEquals(5, response.pageNumber());

        assertEquals(
                "Winter Storm Season Preparation",
                response.text()
        );
    }

    @Test
    void shouldRejectZeroPageNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPageResponse(
                        0,
                        "Page text"
                )
        );
    }

    @Test
    void shouldRejectNegativePageNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPageResponse(
                        -1,
                        "Page text"
                )
        );
    }

    @Test
    void shouldRejectNullPageText() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPageResponse(1, null)
        );
    }

    @Test
    void shouldAcceptEmptyPageText() {

        DocumentPageResponse response =
                new DocumentPageResponse(1, "");

        assertEquals("", response.text());
    }

    @Test
    void shouldPreserveOriginalPageText() {

        String text = "Meeting Agenda\n\nItem 8.2\n"
                + "Winter Storm Season Preparation";

        DocumentPageResponse response =
                new DocumentPageResponse(5, text);

        assertEquals(text, response.text());
    }
}