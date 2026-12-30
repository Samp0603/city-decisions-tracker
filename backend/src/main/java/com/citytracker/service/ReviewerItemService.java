
package com.citytracker.service;

import com.citytracker.dto.EvidenceResponse;
import com.citytracker.dto.ItemListResponse;
import com.citytracker.dto.ItemRequest;
import com.citytracker.dto.ItemResponse;
import com.citytracker.dto.ItemSummaryResponse;
import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;
import com.citytracker.entity.Meeting;
import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;
import com.citytracker.exception.InvalidItemRequestException;
import com.citytracker.exception.ItemConflictException;
import com.citytracker.exception.ItemNotFoundException;
import com.citytracker.exception.MeetingNotFoundException;
import com.citytracker.repository.EvidenceRepository;
import com.citytracker.repository.ItemRepository;
import com.citytracker.repository.MeetingRepository;
import com.citytracker.exception.InsufficientEvidenceException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class ReviewerItemService {


    private final ItemRepository itemRepository;
    private final MeetingRepository meetingRepository;
    private final EvidenceRepository evidenceRepository;

    private final DecisionStatusValidationService
            decisionStatusValidationService;

    public ReviewerItemService(
            ItemRepository itemRepository,
            MeetingRepository meetingRepository,
            EvidenceRepository evidenceRepository,
            DecisionStatusValidationService
                    decisionStatusValidationService) {

        this.itemRepository = itemRepository;
        this.meetingRepository = meetingRepository;
        this.evidenceRepository = evidenceRepository;
        this.decisionStatusValidationService =
                decisionStatusValidationService;
    }

    // Retrieve all reviewer items with optional filters.
    public ItemListResponse getItems(
            Long meetingId,
            String publicationState) {

        if (meetingId != null && meetingId <= 0) {
            throw new InvalidItemRequestException(
                    "Meeting ID must be positive."
            );
        }

        String validatedState =
                validatePublicationState(publicationState);

        List<ItemSummaryResponse> items =
                itemRepository.findReviewerItems(
                                meetingId,
                                validatedState
                        )
                        .stream()
                        .map(this::toSummaryResponse)
                        .toList();

        return ItemListResponse.of(items);
    }

    // Retrieve an individual item with linked evidence.
    public ItemResponse getItem(Long itemId) {

        Item item = findItem(itemId);

        return toResponse(item);
    }

    // Create a new draft item.
    @Transactional
    public ItemResponse createItem(ItemRequest request) {

        Meeting meeting = findMeeting(request.meetingId());

        if (itemRepository
                .existsByMeeting_IdAndOfficialItemNumber(
                        request.meetingId(),
                        request.officialItemNumber())) {

            throw new ItemConflictException(
                    request.meetingId(),
                    request.officialItemNumber()
            );
        }

        // A new item has no supporting evidence yet.
        validateDecisionStatus(
                request.decisionStatus(),
                List.of()
        );

        Item item = new Item();

        applyRequest(item, meeting, request);

        item.setPublicationState(
                PublicationState.DRAFT.getValue()
        );

        Item savedItem = itemRepository.saveAndFlush(item);

        return toResponse(savedItem);
    }


    // Update an existing reviewer item.
    @Transactional
    public ItemResponse updateItem(
            Long itemId,
            ItemRequest request) {

        Item item = findItem(itemId);

        Meeting meeting = findMeeting(request.meetingId());

        if (itemRepository
                .existsByMeeting_IdAndOfficialItemNumberAndIdNot(
                        request.meetingId(),
                        request.officialItemNumber(),
                        itemId)) {

            throw new ItemConflictException(
                    request.meetingId(),
                    request.officialItemNumber()
            );
        }

        // Validate the requested decision status against
        // the item's existing evidence records.
        List<Evidence> evidenceRecords =
                evidenceRepository.findEvidenceByItemId(itemId);

        validateDecisionStatus(
                request.decisionStatus(),
                evidenceRecords
        );

        boolean modified = hasChanges(item, request);

        applyRequest(item, meeting, request);

        // Modified published records require revalidation.
        if (modified && PublicationState.PUBLISHED.getValue()
                .equals(item.getPublicationState())) {

            item.setPublicationState(
                    PublicationState.DRAFT.getValue()
            );
        }

        Item updatedItem = itemRepository.saveAndFlush(item);

        return toResponse(updatedItem);
    }

    // Validate whether the requested decision status
    // has potentially qualifying supporting evidence.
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

    // Find an item or return a standardized 404 error.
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

    // Ensure the associated meeting exists.
    private Meeting findMeeting(Long meetingId) {

        return meetingRepository.findById(meetingId)
                .orElseThrow(
                        () -> new MeetingNotFoundException(meetingId)
                );
    }

    // Validate the optional publication-state filter.
    private String validatePublicationState(String value) {

        if (value == null) {
            return null;
        }

        try {
            return PublicationState.fromValue(value).getValue();

        } catch (IllegalArgumentException exception) {

            throw new InvalidItemRequestException(
                    "Publication state must be draft or published."
            );
        }
    }

    // Apply request values to the database entity.
    private void applyRequest(
            Item item,
            Meeting meeting,
            ItemRequest request) {

        item.setMeeting(meeting);

        item.setOfficialItemNumber(
                request.officialItemNumber()
        );

        item.setTitle(request.title());

        item.setTopic(request.topic());

        item.setDecisionStatus(
                request.decisionStatus().getValue()
        );

        item.setDecisionSummary(
                request.decisionSummary()
        );

        item.setResidentGuidanceUrl(
                request.residentGuidanceUrl()
        );
    }

    // Determine whether existing item information changed.
    private boolean hasChanges(
            Item item,
            ItemRequest request) {

        return !Objects.equals(
                item.getMeeting().getId(),
                request.meetingId())

                || !Objects.equals(
                item.getOfficialItemNumber(),
                request.officialItemNumber())

                || !Objects.equals(
                item.getTitle(),
                request.title())

                || !Objects.equals(
                item.getTopic(),
                request.topic())

                || !Objects.equals(
                item.getDecisionStatus(),
                request.decisionStatus().getValue())

                || !Objects.equals(
                item.getDecisionSummary(),
                request.decisionSummary())

                || !Objects.equals(
                item.getResidentGuidanceUrl(),
                request.residentGuidanceUrl());
    }

    // Convert an item to a lightweight list response.
    private ItemSummaryResponse toSummaryResponse(Item item) {

        Meeting meeting = item.getMeeting();

        return new ItemSummaryResponse(
                item.getId(),
                meeting.getId(),
                meeting.getCity(),
                meeting.getMeetingDate(),
                item.getOfficialItemNumber(),
                item.getTitle(),
                item.getTopic(),
                DecisionStatus.fromValue(
                        item.getDecisionStatus()),
                PublicationState.fromValue(
                        item.getPublicationState())
        );
    }

    // Convert an item to a complete detail response.
    private ItemResponse toResponse(Item item) {

        Meeting meeting = item.getMeeting();

        List<EvidenceResponse> evidence =
                evidenceRepository
                        .findEvidenceByItemId(item.getId())
                        .stream()
                        .map(this::toEvidenceResponse)
                        .toList();

        return new ItemResponse(
                item.getId(),
                meeting.getId(),
                meeting.getCity(),
                meeting.getMeetingDate(),
                item.getOfficialItemNumber(),
                item.getTitle(),
                item.getTopic(),
                DecisionStatus.fromValue(
                        item.getDecisionStatus()),
                PublicationState.fromValue(
                        item.getPublicationState()),
                item.getDecisionSummary(),
                item.getResidentGuidanceUrl(),
                evidence
        );
    }

    // Convert linked evidence to its API response.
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
