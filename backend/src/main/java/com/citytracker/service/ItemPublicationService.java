
package com.citytracker.service;

import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;
import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;
import com.citytracker.enums.SourceType;
import com.citytracker.exception.InsufficientEvidenceException;
import com.citytracker.exception.InvalidItemRequestException;
import com.citytracker.exception.ItemNotFoundException;
import com.citytracker.repository.EvidenceRepository;
import com.citytracker.repository.ItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.List;

@Service
public class ItemPublicationService {

    private final ItemRepository itemRepository;
    private final EvidenceRepository evidenceRepository;

    private final DecisionStatusValidationService
            decisionStatusValidationService;

    public ItemPublicationService(
            ItemRepository itemRepository,
            EvidenceRepository evidenceRepository,
            DecisionStatusValidationService
                    decisionStatusValidationService) {

        this.itemRepository = itemRepository;
        this.evidenceRepository = evidenceRepository;
        this.decisionStatusValidationService =
                decisionStatusValidationService;
    }

    // Validate and publish an existing reviewer item.
    @Transactional
    public Item publishItem(Long itemId) {

        Item item = findItem(itemId);

        validateItemInformation(item);

        List<Evidence> evidenceRecords =
                evidenceRepository.findEvidenceByItemId(itemId);

        DecisionStatus decisionStatus =
                DecisionStatus.fromValue(
                        item.getDecisionStatus()
                );

        validateEvidenceRecords(
                item,
                decisionStatus,
                evidenceRecords
        );

        validateDecisionStatus(
                decisionStatus,
                evidenceRecords
        );

        // Repeated publication requests are safe.
        if (PublicationState.PUBLISHED.getValue()
                .equals(item.getPublicationState())) {

            return item;
        }

        item.setPublicationState(
                PublicationState.PUBLISHED.getValue()
        );

        return itemRepository.saveAndFlush(item);
    }

    // Retrieve the requested item.
    private Item findItem(Long itemId) {

        if (itemId == null || itemId <= 0) {

            throw new InvalidItemRequestException(
                    "Item ID must be positive."
            );
        }

        return itemRepository.findById(itemId)
                .orElseThrow(
                        () -> new ItemNotFoundException(itemId)
                );
    }

    // Validate mandatory item information.
    private void validateItemInformation(Item item) {

        if (item.getMeeting() == null
                || item.getMeeting().getId() == null) {

            throw new InvalidItemRequestException(
                    "An associated meeting is required."
            );
        }

        validateRequiredField(
                item.getOfficialItemNumber(),
                "Official item number",
                50
        );

        validateRequiredField(
                item.getTitle(),
                "Title",
                500
        );

        validateRequiredField(
                item.getTopic(),
                "Topic",
                100
        );

        if (item.getDecisionSummary() != null
                && item.getDecisionSummary().length() > 2000) {

            throw new InvalidItemRequestException(
                    "Decision summary must not exceed "
                            + "2000 characters."
            );
        }

        try {

            DecisionStatus.fromValue(
                    item.getDecisionStatus()
            );

            PublicationState.fromValue(
                    item.getPublicationState()
            );

        } catch (IllegalArgumentException exception) {

            throw new InvalidItemRequestException(
                    "The item contains an invalid decision "
                            + "status or publication state."
            );
        }

        if (item.getResidentGuidanceUrl() != null) {

            validateHttpUrl(
                    item.getResidentGuidanceUrl(),
                    "Resident guidance URL"
            );
        }
    }

    // Validate evidence existence and relationships.
    private void validateEvidenceRecords(
            Item item,
            DecisionStatus decisionStatus,
            List<Evidence> evidenceRecords) {

        if (evidenceRecords == null
                || evidenceRecords.isEmpty()) {

            throw new InsufficientEvidenceException(
                    decisionStatus
            );
        }

        for (Evidence evidence : evidenceRecords) {

            if (evidence == null
                    || evidence.getItem() == null
                    || !item.getId().equals(
                    evidence.getItem().getId())) {

                throw new InvalidItemRequestException(
                        "Invalid evidence ownership."
                );
            }

            if (evidence.getDocument() == null
                    || evidence.getDocument().getId() == null) {

                throw new InvalidItemRequestException(
                        "Evidence must reference an existing "
                                + "document."
                );
            }

            validateRequiredField(
                    evidence.getPageOrSection(),
                    "Evidence page or section",
                    50
            );

            if (evidence.getExcerpt() == null
                    || evidence.getExcerpt().isBlank()) {

                throw new InvalidItemRequestException(
                        "Evidence excerpt is required."
                );
            }

            try {

                SourceType.fromValue(
                        evidence.getSourceType()
                );

            } catch (IllegalArgumentException exception) {

                throw new InvalidItemRequestException(
                        "Evidence contains an invalid source type."
                );
            }

            validateHttpUrl(
                    evidence.getDocument().getOfficialUrl(),
                    "Evidence official URL"
            );
        }
    }

    // Apply centralized decision status validation.
    private void validateDecisionStatus(
            DecisionStatus decisionStatus,
            List<Evidence> evidenceRecords) {

        if (!decisionStatusValidationService
                .hasSupportingEvidence(
                        decisionStatus,
                        evidenceRecords)) {

            throw new InsufficientEvidenceException(
                    decisionStatus
            );
        }
    }

    // Validate mandatory text fields.
    private void validateRequiredField(
            String value,
            String fieldName,
            int maximumLength) {

        if (value == null || value.isBlank()) {

            throw new InvalidItemRequestException(
                    fieldName + " is required."
            );
        }

        if (value.length() > maximumLength) {

            throw new InvalidItemRequestException(
                    fieldName + " must not exceed "
                            + maximumLength + " characters."
            );
        }
    }

    // Validate HTTP and HTTPS URLs.
    private void validateHttpUrl(
            String value,
            String fieldName) {

        if (value == null
                || value.isBlank()
                || value.length() > 2048) {

            throw new InvalidItemRequestException(
                    fieldName + " must be a valid HTTP or HTTPS URL."
            );
        }

        try {

            URI uri = URI.create(value);

            String scheme = uri.getScheme();

            boolean validScheme =
                    "http".equalsIgnoreCase(scheme)
                            || "https".equalsIgnoreCase(scheme);

            if (!validScheme
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {

                throw new IllegalArgumentException();
            }

        } catch (IllegalArgumentException exception) {

            throw new InvalidItemRequestException(
                    fieldName + " must be a valid HTTP or HTTPS URL."
            );
        }
    }
}
