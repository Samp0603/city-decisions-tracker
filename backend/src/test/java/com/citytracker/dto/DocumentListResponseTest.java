package com.citytracker.dto;

import com.citytracker.enums.DocumentType;
import com.citytracker.enums.ExtractionState;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentListResponseTest {

    @Test
    void shouldCreateResponseWithDocuments() {

        DocumentResponse document = createDocument();

        DocumentListResponse response =
                DocumentListResponse.of(List.of(document));

        assertEquals(1, response.totalResults());
        assertEquals(List.of(document), response.documents());
    }

    @Test
    void shouldCreateEmptyResponse() {

        DocumentListResponse response =
                DocumentListResponse.of(List.of());

        assertEquals(0, response.totalResults());
        assertTrue(response.documents().isEmpty());
    }

    @Test
    void shouldRejectIncorrectTotalResults() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentListResponse(
                        2,
                        List.of(createDocument())
                )
        );
    }

    @Test
    void shouldRejectNegativeTotalResults() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentListResponse(
                        -1,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectNullDocumentCollection() {

        assertThrows(
                NullPointerException.class,
                () -> new DocumentListResponse(0, null)
        );
    }

    @Test
    void shouldCreateDefensiveCopyOfDocuments() {

        List<DocumentResponse> documents =
                new ArrayList<>();

        documents.add(createDocument());

        DocumentListResponse response =
                DocumentListResponse.of(documents);

        documents.clear();

        assertEquals(1, response.documents().size());
        assertEquals(1, response.totalResults());
    }

    @Test
    void shouldPreventModificationOfDocuments() {

        DocumentListResponse response =
                DocumentListResponse.of(
                        List.of(createDocument())
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.documents().clear()
        );
    }

    private DocumentResponse createDocument() {

        return new DocumentResponse(
                1L,
                1L,
                "Dublin",
                LocalDate.of(2026, 12, 1),
                "https://www.dublin.ca.gov/agenda.pdf",
                DocumentType.AGENDA,
                ExtractionState.EXTRACTED
        );
    }
}