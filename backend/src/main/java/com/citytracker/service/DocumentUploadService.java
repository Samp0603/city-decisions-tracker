package com.citytracker.service;

import com.citytracker.dto.DocumentUploadRequest;
import com.citytracker.dto.DocumentUploadResponse;
import com.citytracker.entity.Meeting;
import com.citytracker.exception.DocumentContentConflictException;
import com.citytracker.repository.DocumentRepository;
import com.citytracker.entity.Meeting;
import com.citytracker.storage.PdfStorageService;
import com.citytracker.storage.StoredPdfResult;
import com.citytracker.exception.PdfStorageException;
import com.citytracker.util.OfficialUrlNormalizer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class DocumentUploadService {
    private final PdfValidationService validation;
    private final MeetingIdentityResolver meetings;
    private final DocumentRepository documents;
    private final PdfStorageService storage;
    private final DocumentUploadPersistenceService persistence;

    public DocumentUploadService(PdfValidationService validation, MeetingIdentityResolver meetings,
            DocumentRepository documents, PdfStorageService storage,
            DocumentUploadPersistenceService persistence) {
        this.validation = validation;
        this.meetings = meetings;
        this.documents = documents;
        this.storage = storage;
        this.persistence = persistence;
    }

    public UploadResult upload(DocumentUploadRequest request) {
        validation.validate(request.getFile());
        Meeting meeting = resolveMeeting(request);
        String normalized = OfficialUrlNormalizer.normalize(request.getOfficialUrl());
        String hash = com.citytracker.util.FileHashUtil.calculateSha256(request.getFile());
        var existingHash = documents.findContentHashByAssociation(
                meeting.getId(), normalized, request.getDocumentType());
        if (existingHash.isPresent() && !existingHash.get().equals(hash)) {
            throw new DocumentContentConflictException();
        }

        StoredPdfResult stored;
        try {
            stored = storage.store(request.getFile());
        } catch (PdfStorageException failure) {
            persistence.markStorageCorrupt(hash);
            throw failure;
        }
        DocumentUploadPersistenceService.PersistOutcome outcome;
        try {
            outcome = persistence.persist(request.getCity(), request.getMeetingDate(),
                    request.getStableSourceId(), request.getMeetingSourceUrl(),
                    request.getOfficialUrl(), request.getDocumentType(), stored,
                    stored.reused(), false);
        } catch (DataIntegrityViolationException race) {
            // A fresh proxied transaction re-reads the row which won the unique-key race.
            outcome = persistence.persist(request.getCity(), request.getMeetingDate(),
                    request.getStableSourceId(), request.getMeetingSourceUrl(),
                    request.getOfficialUrl(), request.getDocumentType(), stored,
                    stored.reused(), true);
        }
        return new UploadResult(outcome.response(), outcome.associationReused() ? 200 : 201);
    }

    private Meeting resolveMeeting(DocumentUploadRequest request) {
        try {
            return meetings.resolve(request.getCity(), request.getMeetingDate(),
                    request.getStableSourceId(), request.getMeetingSourceUrl());
        } catch (DataIntegrityViolationException concurrentInsert) {
            // A concurrent request may have inserted the meeting identity first.
            return meetings.resolve(request.getCity(), request.getMeetingDate(),
                    request.getStableSourceId(), request.getMeetingSourceUrl());
        }
    }

    public record UploadResult(DocumentUploadResponse body, int status) { }
}
