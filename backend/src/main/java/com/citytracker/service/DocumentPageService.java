package com.citytracker.service;

import com.citytracker.dto.DocumentPageResponse;
import com.citytracker.dto.DocumentPagesResponse;
import com.citytracker.entity.Document;
import com.citytracker.enums.ExtractionState;
import com.citytracker.exception.DocumentNotFoundException;
import com.citytracker.repository.DocumentRepository;
import com.citytracker.repository.PdfContentPageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentPageService {
    private final DocumentRepository documents;
    private final PdfContentPageRepository pages;

    public DocumentPageService(DocumentRepository documents, PdfContentPageRepository pages) {
        this.documents = documents;
        this.pages = pages;
    }

    @Transactional(readOnly = true)
    public DocumentPagesResponse getPages(Long documentId) {
        Document document = documents.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(documentId));
        ExtractionState state = ExtractionState.fromValue(document.getPdfContent().getExtractionState());
        var responsePages = state == ExtractionState.EXTRACTED
                ? pages.findAllByDocumentIdOrderByPageNumber(documentId).stream()
                    .map(p -> new DocumentPageResponse(p.getPageNumber(), p.getText())).toList()
                : java.util.List.<DocumentPageResponse>of();
        return new DocumentPagesResponse(documentId, state, responsePages);
    }
}
