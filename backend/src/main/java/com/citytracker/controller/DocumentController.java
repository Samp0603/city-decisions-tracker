
package com.citytracker.controller;

import com.citytracker.dto.DocumentListResponse;
import com.citytracker.dto.DocumentResponse;
import com.citytracker.dto.DocumentPagesResponse;
import com.citytracker.dto.DocumentUploadRequest;
import com.citytracker.dto.DocumentUploadResponse;
import com.citytracker.service.DocumentPageService;
import com.citytracker.service.DocumentQueryService;
import com.citytracker.service.DocumentUploadService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentUploadService uploads;
    private final DocumentPageService pages;
    private final DocumentQueryService queries;

    public DocumentController(
            DocumentUploadService uploads,
            DocumentPageService pages,
            DocumentQueryService queries) {

        this.uploads = uploads;
        this.pages = pages;
        this.queries = queries;
    }

    // Upload a PDF document.
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentUploadResponse> upload(
            @Valid @ModelAttribute DocumentUploadRequest request) {

        var result = uploads.upload(request);

        return ResponseEntity.status(result.status())
                .body(result.body());
    }

    // Retrieve all documents or filter by meeting ID.
    @GetMapping
    public DocumentListResponse getDocuments(
            @RequestParam(name = "meetingId", required = false)
            Long meetingId) {

        return queries.getDocuments(meetingId);
    }

    // Retrieve an individual document's metadata.
    @GetMapping("/{documentId}")
    public DocumentResponse getDocument(
            @PathVariable Long documentId) {

        return queries.getDocument(documentId);
    }

    // Retrieve extracted PDF pages.
    @GetMapping("/{documentId}/pages")
    public DocumentPagesResponse getPages(
            @PathVariable Long documentId) {

        return pages.getPages(documentId);
    }
}
