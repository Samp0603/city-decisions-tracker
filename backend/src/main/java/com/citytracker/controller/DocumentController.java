package com.citytracker.controller;

import com.citytracker.dto.DocumentPagesResponse;
import com.citytracker.dto.DocumentUploadRequest;
import com.citytracker.dto.DocumentUploadResponse;
import com.citytracker.service.DocumentPageService;
import com.citytracker.service.DocumentUploadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final DocumentUploadService uploads;
    private final DocumentPageService pages;

    public DocumentController(DocumentUploadService uploads, DocumentPageService pages) {
        this.uploads = uploads;
        this.pages = pages;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentUploadResponse> upload(@Valid @ModelAttribute DocumentUploadRequest request) {
        var result = uploads.upload(request);
        return ResponseEntity.status(result.status()).body(result.body());
    }

    @GetMapping("/{documentId}/pages")
    public DocumentPagesResponse getPages(@PathVariable Long documentId) {
        return pages.getPages(documentId);
    }
}
