
package com.citytracker.service;

import com.citytracker.dto.DocumentListResponse;
import com.citytracker.dto.DocumentResponse;
import com.citytracker.entity.Document;
import com.citytracker.entity.Meeting;
import com.citytracker.entity.PdfContent;
import com.citytracker.enums.DocumentType;
import com.citytracker.enums.ExtractionState;
import com.citytracker.exception.DocumentNotFoundException;
import com.citytracker.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DocumentQueryServiceTest {

    private DocumentRepository repository;
    private DocumentQueryService service;

    @BeforeEach
    void setUp() {
        repository = mock(DocumentRepository.class);
        service = new DocumentQueryService(repository);
    }

    @Test
    void shouldRetrieveAllDocuments() {

        Document first = createDocument(1L, 1L, "agenda");
        Document second = createDocument(2L, 2L, "minutes");

        when(repository.findAllByOrderByIdAsc())
                .thenReturn(List.of(first, second));

        DocumentListResponse response = service.getDocuments(null);

        assertEquals(2L, response.totalResults());
        assertEquals(2, response.documents().size());
        assertEquals(1L, response.documents().get(0).id());
        assertEquals(2L, response.documents().get(1).id());

        verify(repository).findAllByOrderByIdAsc();
    }

    @Test
    void shouldRetrieveDocumentsByMeetingId() {

        Document document = createDocument(1L, 10L, "agenda");

        when(repository.findAllByMeeting_IdOrderByIdAsc(10L))
                .thenReturn(List.of(document));

        DocumentListResponse response = service.getDocuments(10L);

        assertEquals(1L, response.totalResults());
        assertEquals(10L, response.documents().getFirst().meetingId());

        verify(repository).findAllByMeeting_IdOrderByIdAsc(10L);
        verify(repository, never()).findAllByOrderByIdAsc();
    }

    @Test
    void shouldReturnEmptyListWhenNoDocumentsExist() {

        when(repository.findAllByOrderByIdAsc())
                .thenReturn(List.of());

        DocumentListResponse response = service.getDocuments(null);

        assertEquals(0L, response.totalResults());
        assertTrue(response.documents().isEmpty());
    }

    @Test
    void shouldReturnEmptyListForUnknownMeeting() {

        when(repository.findAllByMeeting_IdOrderByIdAsc(99999L))
                .thenReturn(List.of());

        DocumentListResponse response = service.getDocuments(99999L);

        assertEquals(0L, response.totalResults());
        assertTrue(response.documents().isEmpty());
    }

    @Test
    void shouldRetrieveIndividualDocument() {

        Document document = createDocument(1L, 10L, "agenda");

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(document));

        DocumentResponse response = service.getDocument(1L);

        assertAll(
                () -> assertEquals(1L, response.id()),
                () -> assertEquals(10L, response.meetingId()),
                () -> assertEquals("Dublin", response.city()),
                () -> assertEquals(
                        LocalDate.of(2026, 12, 1),
                        response.meetingDate()
                ),
                () -> assertEquals(
                        "https://example.com/document.pdf",
                        response.officialUrl()
                ),
                () -> assertEquals(
                        DocumentType.fromValue("agenda"),
                        response.documentType()
                ),
                () -> assertEquals(
                        ExtractionState.EXTRACTED,
                        response.extractionState()
                )
        );

        verify(repository).findOneById(1L);
    }

    @Test
    void shouldThrowExceptionWhenDocumentDoesNotExist() {

        when(repository.findOneById(99999L))
                .thenReturn(Optional.empty());

        assertThrows(
                DocumentNotFoundException.class,
                () -> service.getDocument(99999L)
        );

        verify(repository).findOneById(99999L);
    }

    private Document createDocument(
            Long documentId,
            Long meetingId,
            String documentType) {

        Meeting meeting = mock(Meeting.class);

        when(meeting.getId()).thenReturn(meetingId);
        when(meeting.getCity()).thenReturn("Dublin");
        when(meeting.getMeetingDate())
                .thenReturn(LocalDate.of(2026, 12, 1));

        PdfContent pdfContent = mock(PdfContent.class);

        when(pdfContent.getExtractionState())
                .thenReturn("extracted");

        Document document = mock(Document.class);

        when(document.getId()).thenReturn(documentId);
        when(document.getMeeting()).thenReturn(meeting);
        when(document.getOfficialUrl())
                .thenReturn("https://example.com/document.pdf");
        when(document.getDocumentType()).thenReturn(documentType);
        when(document.getPdfContent()).thenReturn(pdfContent);

        return document;
    }
}
