package com.citytracker.extraction;

import com.citytracker.enums.ExtractionState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PdfExtractionResultTest {

    @Test
    void shouldCreateSuccessfulExtractionResult() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, "Council Agenda"),
                new ExtractedPdfPage(2, "Winter Storm Preparation")
        );

        PdfExtractionResult result =
                PdfExtractionResult.extracted(pages);

        assertEquals(
                ExtractionState.EXTRACTED,
                result.extractionState()
        );

        assertEquals(2, result.pages().size());
        assertEquals(pages, result.pages());
    }

    @Test
    void shouldCreatePendingExtractionResult() {

        PdfExtractionResult result =
                PdfExtractionResult.pending();

        assertEquals(
                ExtractionState.PENDING,
                result.extractionState()
        );

        assertTrue(result.pages().isEmpty());
    }

    @Test
    void shouldCreateManualRequiredExtractionResult() {

        PdfExtractionResult result =
                PdfExtractionResult.manualRequired();

        assertEquals(
                ExtractionState.MANUAL_REQUIRED,
                result.extractionState()
        );

        assertTrue(result.pages().isEmpty());
    }

    @Test
    void shouldRejectNullExtractionState() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PdfExtractionResult(
                        null,
                        List.of()
                )
        );

        assertEquals(
                "Extraction state must not be null.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullPageCollection() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PdfExtractionResult(
                        ExtractionState.EXTRACTED,
                        null
                )
        );

        assertEquals(
                "Extracted pages must not be null.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectEmptySuccessfulExtraction() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> PdfExtractionResult.extracted(
                        List.of()
                )
        );

        assertEquals(
                "Successful extraction must contain pages.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectSuccessfulExtractionWithOnlyBlankPages() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, ""),
                new ExtractedPdfPage(2, "   "),
                new ExtractedPdfPage(3, "\n\t")
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> PdfExtractionResult.extracted(pages)
        );

        assertEquals(
                "Successful extraction must contain readable text.",
                exception.getMessage()
        );
    }

    @Test
    void shouldAcceptBlankPagesAlongsideReadablePages() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, "First Page"),
                new ExtractedPdfPage(2, ""),
                new ExtractedPdfPage(3, "Third Page")
        );

        PdfExtractionResult result =
                PdfExtractionResult.extracted(pages);

        assertEquals(
                ExtractionState.EXTRACTED,
                result.extractionState()
        );

        assertEquals(3, result.pages().size());

        assertEquals(
                new ExtractedPdfPage(2, ""),
                result.pages().get(1)
        );
    }

    @Test
    void shouldRejectPageNumbersNotStartingAtOne() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(2, "Second Page")
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> PdfExtractionResult.extracted(pages)
        );

        assertEquals(
                "Extracted pages must be sequential.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectMissingPageNumbers() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, "First Page"),
                new ExtractedPdfPage(3, "Third Page")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> PdfExtractionResult.extracted(pages)
        );
    }

    @Test
    void shouldRejectDuplicatePageNumbers() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, "First Page"),
                new ExtractedPdfPage(1, "Duplicate Page")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> PdfExtractionResult.extracted(pages)
        );
    }

    @Test
    void shouldRejectOutOfOrderPageNumbers() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, "First Page"),
                new ExtractedPdfPage(3, "Third Page"),
                new ExtractedPdfPage(2, "Second Page")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> PdfExtractionResult.extracted(pages)
        );
    }

    @Test
    void shouldRejectPagesForPendingExtraction() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, "Council Agenda")
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PdfExtractionResult(
                        ExtractionState.PENDING,
                        pages
                )
        );

        assertEquals(
                "Unsuccessful or pending extraction must not contain pages.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectPagesForManualRequiredExtraction() {

        List<ExtractedPdfPage> pages = List.of(
                new ExtractedPdfPage(1, "Council Agenda")
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PdfExtractionResult(
                        ExtractionState.MANUAL_REQUIRED,
                        pages
                )
        );

        assertEquals(
                "Unsuccessful or pending extraction must not contain pages.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullPageElements() {

        List<ExtractedPdfPage> pages = Arrays.asList(
                new ExtractedPdfPage(1, "First Page"),
                null
        );

        assertThrows(
                NullPointerException.class,
                () -> PdfExtractionResult.extracted(pages)
        );
    }

    @Test
    void shouldCreateDefensiveCopyOfOriginalPages() {

        List<ExtractedPdfPage> originalPages =
                new ArrayList<>();

        originalPages.add(
                new ExtractedPdfPage(1, "Original Page")
        );

        PdfExtractionResult result =
                PdfExtractionResult.extracted(originalPages);

        originalPages.set(
                0,
                new ExtractedPdfPage(1, "Modified Page")
        );

        originalPages.add(
                new ExtractedPdfPage(2, "Additional Page")
        );

        assertEquals(1, result.pages().size());

        assertEquals(
                "Original Page",
                result.pages().getFirst().text()
        );
    }

    @Test
    void shouldPreventModificationOfReturnedPages() {

        PdfExtractionResult result =
                PdfExtractionResult.extracted(
                        List.of(
                                new ExtractedPdfPage(
                                        1,
                                        "Council Agenda"
                                )
                        )
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.pages().add(
                        new ExtractedPdfPage(2, "Additional Page")
                )
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.pages().set(
                        0,
                        new ExtractedPdfPage(1, "Modified Page")
                )
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.pages().clear()
        );

        assertEquals(1, result.pages().size());

        assertEquals(
                "Council Agenda",
                result.pages().getFirst().text()
        );
    }
}