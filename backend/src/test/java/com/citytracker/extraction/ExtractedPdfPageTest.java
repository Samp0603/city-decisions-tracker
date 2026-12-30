package com.citytracker.extraction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExtractedPdfPageTest {

    @Test
    void shouldCreateValidExtractedPage() {

        ExtractedPdfPage page = new ExtractedPdfPage(
                1,
                "Dublin City Council Meeting Agenda"
        );

        assertEquals(1, page.pageNumber());

        assertEquals(
                "Dublin City Council Meeting Agenda",
                page.text()
        );
    }

    @Test
    void shouldRejectZeroPageNumber() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ExtractedPdfPage(0, "Page text")
        );

        assertEquals(
                "Page number must be greater than zero.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNegativePageNumber() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ExtractedPdfPage(-1, "Page text")
        );

        assertEquals(
                "Page number must be greater than zero.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullPageText() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ExtractedPdfPage(1, null)
        );

        assertEquals(
                "Page text must not be null.",
                exception.getMessage()
        );
    }

    @Test
    void shouldAcceptEmptyPageText() {

        ExtractedPdfPage page =
                new ExtractedPdfPage(2, "");

        assertEquals(2, page.pageNumber());

        assertTrue(page.text().isEmpty());
    }

    @Test
    void shouldPreserveOriginalPageText() {

        String originalText =
                "Council Meeting\nWinter Storm Preparation";

        ExtractedPdfPage page =
                new ExtractedPdfPage(1, originalText);

        assertEquals(originalText, page.text());
    }
}