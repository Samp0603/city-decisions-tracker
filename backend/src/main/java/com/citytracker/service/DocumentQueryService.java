
package com.citytracker.service;

import com.citytracker.dto.DocumentListResponse;
import com.citytracker.dto.DocumentResponse;
import com.citytracker.entity.Document;
import com.citytracker.entity.Meeting;
import com.citytracker.enums.DocumentType;
import com.citytracker.enums.ExtractionState;
import com.citytracker.exception.DocumentNotFoundException;
import com.citytracker.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DocumentQueryService {

    private final DocumentRepository documents;

    public DocumentQueryService(DocumentRepository documents) {
        this.documents = documents;
    }

    // Retrieve all documents or filter by meeting ID.
    public DocumentListResponse getDocuments(Long meetingId) {

        List<Document> results = meetingId == null
                ? documents.findAllByOrderByIdAsc()
                : documents.findAllByMeeting_IdOrderByIdAsc(meetingId);

        List<DocumentResponse> responses = results.stream()
                .map(this::toResponse)
                .toList();

        return DocumentListResponse.of(responses);
    }

    // Retrieve an individual document.
    public DocumentResponse getDocument(Long documentId) {

        Document document = documents.findOneById(documentId)
                .orElseThrow(() ->
                        new DocumentNotFoundException(documentId));

        return toResponse(document);
    }

    // Convert the database entity into an API response.
    private DocumentResponse toResponse(Document document) {

        Meeting meeting = document.getMeeting();

        return new DocumentResponse(
                document.getId(),
                meeting.getId(),
                meeting.getCity(),
                meeting.getMeetingDate(),
                document.getOfficialUrl(),
                DocumentType.fromValue(document.getDocumentType()),
                ExtractionState.fromValue(
                        document.getPdfContent().getExtractionState()
                )
        );
    }
}
