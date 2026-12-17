package com.citytracker.dto;

import com.citytracker.enums.ExtractionState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentPagesResponseTest {

    @Test
    void shouldCreateExtractedDocumentResponse() {

        List<DocumentPageResponse> pages = List.of(
                new DocumentPageResponse(1, "Meeting Agenda"),
                new DocumentPageResponse(2, "Agenda Items")
        );

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        pages
                );

        assertEquals(1L, response.documentId());

        assertEquals(
                ExtractionState.EXTRACTED,
                response.extractionState()
        );

        assertEquals(pages, response.pages());
    }

    @Test
    void shouldCreatePendingDocumentResponse() {

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.PENDING,
                        List.of()
                );

        assertEquals(
                ExtractionState.PENDING,
                response.extractionState()
        );

        assertTrue(response.pages().isEmpty());
    }

    @Test
    void shouldCreateManualRequiredResponse() {

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.MANUAL_REQUIRED,
                        List.of()
                );

        assertEquals(
                ExtractionState.MANUAL_REQUIRED,
                response.extractionState()
        );

        assertTrue(response.pages().isEmpty());
    }

    @Test
    void shouldRejectNullDocumentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        null,
                        ExtractionState.PENDING,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectZeroDocumentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        0L,
                        ExtractionState.PENDING,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectNegativeDocumentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        -1L,
                        ExtractionState.PENDING,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectNullExtractionState() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        null,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectNullPages() {

        assertThrows(
                NullPointerException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.PENDING,
                        null
                )
        );
    }

    @Test
    void shouldRejectExtractedStateWithoutPages() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectPendingStateWithPages() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.PENDING,
                        List.of(
                                new DocumentPageResponse(
                                        1,
                                        "Page text"
                                )
                        )
                )
        );
    }

    @Test
    void shouldRejectManualRequiredStateWithPages() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.MANUAL_REQUIRED,
                        List.of(
                                new DocumentPageResponse(
                                        1,
                                        "Page text"
                                )
                        )
                )
        );
    }

    @Test
    void shouldRejectPagesNotStartingAtOne() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of(
                                new DocumentPageResponse(
                                        2,
                                        "Page two"
                                )
                        )
                )
        );
    }

    @Test
    void shouldRejectMissingPageNumbers() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of(
                                new DocumentPageResponse(1, "Page one"),
                                new DocumentPageResponse(3, "Page three")
                        )
                )
        );
    }

    @Test
    void shouldRejectDuplicatePageNumbers() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of(
                                new DocumentPageResponse(1, "Page one"),
                                new DocumentPageResponse(1, "Duplicate")
                        )
                )
        );
    }

    @Test
    void shouldRejectOutOfOrderPages() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of(
                                new DocumentPageResponse(1, "Page one"),
                                new DocumentPageResponse(3, "Page three"),
                                new DocumentPageResponse(2, "Page two")
                        )
                )
        );
    }

    @Test
    void shouldPreserveBlankIntermediatePages() {

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of(
                                new DocumentPageResponse(1, "Page one"),
                                new DocumentPageResponse(2, ""),
                                new DocumentPageResponse(3, "Page three")
                        )
                );

        assertEquals(3, response.pages().size());

        assertEquals(
                "",
                response.pages().get(1).text()
        );

        assertEquals(
                2,
                response.pages().get(1).pageNumber()
        );
    }

    @Test
    void shouldCreateDefensiveCopyOfPages() {

        List<DocumentPageResponse> pages =
                new ArrayList<>();

        pages.add(
                new DocumentPageResponse(1, "Page one")
        );

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        pages
                );

        pages.clear();

        assertEquals(1, response.pages().size());
    }

    @Test
    void shouldPreventModificationOfPages() {

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of(
                                new DocumentPageResponse(
                                        1,
                                        "Page one"
                                )
                        )
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.pages().clear()
        );
    }
}