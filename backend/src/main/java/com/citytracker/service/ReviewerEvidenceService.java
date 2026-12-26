
package com.citytracker.service;

import com.citytracker.dto.EvidenceRequest;
import com.citytracker.dto.EvidenceResponse;
import com.citytracker.entity.Document;
import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;
import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;
import com.citytracker.enums.SourceType;
import com.citytracker.exception.DocumentNotFoundException;
import com.citytracker.exception.EvidenceNotFoundException;
import com.citytracker.exception.InvalidEvidenceRequestException;
import com.citytracker.exception.ItemNotFoundException;
import com.citytracker.repository.DocumentRepository;
import com.citytracker.repository.EvidenceRepository;
import com.citytracker.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class ReviewerEvidenceService {


    private final ItemRepository itemRepository;
    private final DocumentRepository documentRepository;
    private final EvidenceRepository evidenceRepository;

    private final DecisionStatusValidationService
            decisionStatusValidationService;

    public ReviewerEvidenceService(
            ItemRepository itemRepository,
            DocumentRepository documentRepository,
            EvidenceRepository evidenceRepository,
            DecisionStatusValidationService
                    decisionStatusValidationService) {

        this.itemRepository = itemRepository;
        this.documentRepository = documentRepository;
        this.evidenceRepository = evidenceRepository;
        this.decisionStatusValidationService =
                decisionStatusValidationService;
    }


    // Add evidence to an existing item.
    public EvidenceResponse addEvidence(
            Long itemId,
            EvidenceRequest request) {

        Item item = findItem(itemId);
        Document document = findDocument(request.documentId());

        Evidence evidence = new Evidence();

        evidence.setItem(item);

        applyRequest(evidence, document, request);

        Evidence savedEvidence =
                evidenceRepository.saveAndFlush(evidence);

        handleEvidenceChange(item);

        return toEvidenceResponse(savedEvidence);
    }

    // Update evidence belonging to the specified item.
    public EvidenceResponse updateEvidence(
            Long itemId,
            Long evidenceId,
            EvidenceRequest request) {

        Item item = findItem(itemId);

        Evidence evidence = findEvidence(itemId, evidenceId);

        Document document = findDocument(request.documentId());

        boolean changed = hasChanges(
                evidence,
                document,
                request
        );

        if (!changed) {
            return toEvidenceResponse(evidence);
        }

        applyRequest(evidence, document, request);

        Evidence updatedEvidence =
                evidenceRepository.saveAndFlush(evidence);

        handleEvidenceChange(item);

        return toEvidenceResponse(updatedEvidence);
    }

    // Remove evidence belonging to the specified item.
    public void removeEvidence(
            Long itemId,
            Long evidenceId) {

        Item item = findItem(itemId);

        Evidence evidence = findEvidence(itemId, evidenceId);

        evidenceRepository.delete(evidence);

        evidenceRepository.flush();

        handleEvidenceChange(item);
    }

    // Retrieve an existing item.
    private Item findItem(Long itemId) {

        validateId(itemId, "Item ID");

        return itemRepository.findById(itemId)
                .orElseThrow(
                        () -> new ItemNotFoundException(itemId)
                );
    }

    // Retrieve an existing document.
    private Document findDocument(Long documentId) {

        validateId(documentId, "Document ID");

        return documentRepository.findById(documentId)
                .orElseThrow(
                        () -> new DocumentNotFoundException(documentId)
                );
    }

    // Retrieve evidence and enforce item ownership.
    private Evidence findEvidence(
            Long itemId,
            Long evidenceId) {

        validateId(evidenceId, "Evidence ID");

        return evidenceRepository
                .findEvidenceByIdAndItemId(evidenceId, itemId)
                .orElseThrow(
                        () -> new EvidenceNotFoundException(
                                itemId,
                                evidenceId
                        )
                );
    }

    // Apply validated request fields.
    private void applyRequest(
            Evidence evidence,
            Document document,
            EvidenceRequest request) {

        evidence.setDocument(document);
        evidence.setPageOrSection(request.pageOrSection());
        evidence.setExcerpt(request.excerpt());
        evidence.setSourceType(request.sourceType().getValue());
    }

    // Determine whether the request changes existing evidence.
    private boolean hasChanges(
            Evidence evidence,
            Document document,
            EvidenceRequest request) {

        return !Objects.equals(
                evidence.getDocument().getId(),
                document.getId()
        )
                || !Objects.equals(
                evidence.getPageOrSection(),
                request.pageOrSection()
        )
                || !Objects.equals(
                evidence.getExcerpt(),
                request.excerpt()
        )
                || !Objects.equals(
                evidence.getSourceType(),
                request.sourceType().getValue()
        );
    }

    // Protect publication and revalidate decision status.
    private void handleEvidenceChange(Item item) {

        if (PublicationState.PUBLISHED.getValue()
                .equals(item.getPublicationState())) {

            item.setPublicationState(
                    PublicationState.DRAFT.getValue()
            );
        }

        revalidateDecisionStatus(item);

        itemRepository.save(item);
    }


    // Revalidate the current decision status after
    // evidence has been added, updated or removed.
    private void revalidateDecisionStatus(Item item) {

        DecisionStatus currentStatus =
                DecisionStatus.fromValue(
                        item.getDecisionStatus()
                );

        // An unverified status does not require
        // a particular supporting evidence type.
        if (currentStatus == DecisionStatus.NOT_VERIFIED) {
            return;
        }

        List<Evidence> evidenceRecords =
                evidenceRepository.findEvidenceByItemId(
                        item.getId()
                );

        DecisionStatus validatedStatus =
                decisionStatusValidationService
                        .revalidateDecisionStatus(
                                currentStatus,
                                evidenceRecords
                        );

        item.setDecisionStatus(
                validatedStatus.getValue()
        );
    }

    // Source-type eligibility check, not semantic verification.
    private boolean supportsDecisionStatus(
            DecisionStatus decisionStatus,
            String sourceTypeValue) {

        SourceType sourceType =
                SourceType.fromValue(sourceTypeValue);

        return switch (decisionStatus) {

            case SCHEDULED ->
                    sourceType == SourceType.AGENDA;

            case RECOMMENDED ->
                    sourceType == SourceType.STAFF_REPORT;

            case DISCUSSED ->
                    sourceType == SourceType.MINUTES
                            || sourceType
                            == SourceType.OFFICIAL_DISCUSSION_RECORD;

            case APPROVED ->
                    sourceType == SourceType.MINUTES
                            || sourceType
                            == SourceType.OFFICIAL_ACTION_RECORD;

            case NOT_VERIFIED -> true;
        };
    }

    // Validate resource identifiers.
    private void validateId(Long id, String fieldName) {

        if (id == null || id <= 0) {

            throw new InvalidEvidenceRequestException(
                    fieldName + " must be positive."
            );
        }
    }

    // Convert the persisted entity to an API response.
    private EvidenceResponse toEvidenceResponse(
            Evidence evidence) {

        return new EvidenceResponse(
                evidence.getId(),
                evidence.getItem().getId(),
                evidence.getDocument().getId(),
                evidence.getDocument().getOfficialUrl(),
                evidence.getPageOrSection(),
                evidence.getExcerpt(),
                evidence.getSourceType()
        );
    }
}
