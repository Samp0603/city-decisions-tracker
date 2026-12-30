package com.citytracker.service;

import com.citytracker.dto.DocumentUploadResponse;
import com.citytracker.entity.Document;
import com.citytracker.entity.Meeting;
import com.citytracker.entity.PdfContent;
import com.citytracker.entity.PdfContentPage;
import com.citytracker.enums.ExtractionState;
import com.citytracker.exception.DocumentContentConflictException;
import com.citytracker.extraction.ExtractedPdfPage;
import com.citytracker.extraction.PdfExtractionResult;
import com.citytracker.extraction.PdfTextExtractionService;
import com.citytracker.repository.DocumentRepository;
import com.citytracker.repository.PdfContentPageRepository;
import com.citytracker.repository.PdfContentRepository;
import com.citytracker.storage.PdfStorageService;
import com.citytracker.storage.StoredPdfResult;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Database transaction boundary for immutable content and association writes. */
@Service
public class DocumentUploadPersistenceService {
    private final DocumentRepository documents;
    private final PdfContentRepository contents;
    private final PdfContentPageRepository pages;
    private final MeetingIdentityResolver meetings;
    private final PdfStorageService storage;
    private final PdfTextExtractionService extractor;

    public DocumentUploadPersistenceService(DocumentRepository documents,
            PdfContentRepository contents, PdfContentPageRepository pages,
            MeetingIdentityResolver meetings, PdfStorageService storage,
            PdfTextExtractionService extractor) {
        this.documents = documents;
        this.contents = contents;
        this.pages = pages;
        this.meetings = meetings;
        this.storage = storage;
        this.extractor = extractor;
    }

    @Transactional
    public PersistOutcome persist(String city, java.time.LocalDate meetingDate,
            String stableSourceId, String meetingSourceUrl, String officialUrl,
            String documentType, StoredPdfResult stored, boolean storageReused,
            boolean retry) {
        Meeting meeting = meetings.resolve(city, meetingDate, stableSourceId, meetingSourceUrl);
        String normalized = com.citytracker.util.OfficialUrlNormalizer.normalize(officialUrl);
        Document association = documents.findByMeeting_IdAndNormalizedOfficialUrlAndDocumentType(
                meeting.getId(), normalized, documentType).orElse(null);
        if (association != null && !association.getPdfContent().getSha256().equals(stored.fileHash())) {
            throw new DocumentContentConflictException();
        }
        boolean duplicateAssociation = association != null;
        PdfContent content = duplicateAssociation
                ? contents.findByIdForUpdate(association.getPdfContent().getId()).orElseThrow()
                : contents.findBySha256ForUpdate(stored.fileHash()).orElse(null);
        boolean existingContent = content != null;
        if (!existingContent) {
            content = new PdfContent();
            content.setSha256(stored.fileHash());
            content.setByteSize(stored.fileSizeBytes());
            content.setStorageKey(stored.storageKey());
            content.setStorageState("available");
            content.setExtractionState(ExtractionState.PENDING.getValue());
            content = contents.saveAndFlush(content);
        } else {
            if (!Objects.equals(content.getStorageKey(), stored.storageKey())) {
                throw new DataIntegrityViolationException("Content hash has an unexpected storage key.");
            }
            content.setByteSize(stored.fileSizeBytes());
            content.setStorageState("available");
        }

        if (!duplicateAssociation) {
            association = new Document();
            association.setMeeting(meeting);
            association.setOfficialUrl(officialUrl);
            association.setDocumentType(documentType);
            association.setPdfContent(content);
            association = documents.saveAndFlush(association);
        }

        ExtractionState state = extractOnce(content, retry);
        DocumentUploadResponse response = new DocumentUploadResponse(true, association.getId(), meeting.getId(), state,
                duplicateAssociation || existingContent || storageReused,
                state == ExtractionState.EXTRACTED ? "PDF uploaded and pages extracted."
                        : state == ExtractionState.MANUAL_REQUIRED
                        ? "PDF is stored; page text requires manual review."
                        : "PDF is stored; extraction is pending.");
        return new PersistOutcome(response, duplicateAssociation);
    }

    @Transactional
    public void markStorageCorrupt(String sha256) {
        contents.findBySha256(sha256).ifPresent(content -> {
            content.setStorageState("corrupt");
            contents.saveAndFlush(content);
        });
    }

    public record PersistOutcome(DocumentUploadResponse response, boolean associationReused) { }

    private ExtractionState extractOnce(PdfContent content, boolean retry) {
        ExtractionState current = ExtractionState.fromValue(content.getExtractionState());
        if (current != ExtractionState.PENDING) return current;
        Path path = storage.retrieve(content.getStorageKey());
        PdfExtractionResult result = extractor.extract(path);
        if (result.extractionState() == ExtractionState.EXTRACTED) {
            List<PdfContentPage> existing = pages.findAllByContentIdOrderByPageNumber(content.getId());
            if (!existing.isEmpty()) {
                if (!samePages(existing, result.pages())) {
                    throw new IllegalStateException("Stored canonical pages differ from extraction output.");
                }
            } else {
                for (ExtractedPdfPage page : result.pages()) {
                    pages.save(new PdfContentPage(content, page.pageNumber(), page.text()));
                }
            }
        }
        content.setExtractionState(result.extractionState().getValue());
        return result.extractionState();
    }

    private boolean samePages(List<PdfContentPage> existing, List<ExtractedPdfPage> extracted) {
        if (existing.size() != extracted.size()) return false;
        for (int i = 0; i < existing.size(); i++) {
            if (!Objects.equals(existing.get(i).getPageNumber(), extracted.get(i).pageNumber())
                    || !Objects.equals(existing.get(i).getText(), extracted.get(i).text())) return false;
        }
        return true;
    }
}
