
package com.citytracker.service;

import com.citytracker.dto.PublicEvidenceResponse;
import com.citytracker.dto.PublicItemDetailResponse;
import com.citytracker.dto.PublicItemListResponse;
import com.citytracker.dto.PublicItemSummaryResponse;
import com.citytracker.dto.PublicSearchFilter;
import com.citytracker.dto.PublicItemExportResponse;
import com.citytracker.specification.PublicItemSpecification;

import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;

import com.citytracker.exception.InvalidItemRequestException;
import com.citytracker.exception.ItemNotFoundException;

import com.citytracker.repository.EvidenceRepository;
import com.citytracker.repository.ItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class PublicItemService {

    private final ItemRepository itemRepository;
    private final EvidenceRepository evidenceRepository;

    public PublicItemService(
            ItemRepository itemRepository,
            EvidenceRepository evidenceRepository) {

        this.itemRepository = itemRepository;
        this.evidenceRepository = evidenceRepository;
    }

    // Search published items using optional filters.
    public PublicItemListResponse searchItems(
            PublicSearchFilter filter) {

        List<PublicItemSummaryResponse> items =
                findPublishedItems(filter)
                        .stream()
                        .map(this::toSummaryResponse)
                        .toList();

        return PublicItemListResponse.of(items);
    }

    public PublicItemExportResponse exportItems(
            PublicSearchFilter filter
    ) {

        List<PublicItemDetailResponse> items =
                findPublishedItems(filter)
                        .stream()
                        .map(this::toDetailResponse)
                        .toList();

        return PublicItemExportResponse.of(items);
    }

    // Retrieve details of a published item.
    public PublicItemDetailResponse getItemById(Long itemId) {

        if (itemId == null || itemId <= 0) {

            throw new InvalidItemRequestException(
                    "Item ID must be a positive number."
            );
        }

        Item item = itemRepository
                .findPublishedItemById(itemId)
                .orElseThrow(
                        () -> new ItemNotFoundException(itemId)
                );

        return toDetailResponse(item);
    }

    // Shared published-item retrieval for search
    // and future JSON export.
    private List<Item> findPublishedItems(PublicSearchFilter filter) {
    Objects.requireNonNull(filter, "filter must not be null");

    return itemRepository.findAll(
            PublicItemSpecification.withFilters(filter)
    );
}

    // Map an item to a public search result.
    private PublicItemSummaryResponse toSummaryResponse(
            Item item) {

        return new PublicItemSummaryResponse(
                item.getId(),
                item.getMeeting().getCity(),
                item.getMeeting().getMeetingDate(),
                item.getOfficialItemNumber(),
                item.getTitle(),
                item.getTopic(),
                DecisionStatus.fromValue(
                        item.getDecisionStatus()
                ),
                PublicationState.fromValue(
                        item.getPublicationState()
                )
        );
    }

    // Map an item to its complete public details.
    private PublicItemDetailResponse toDetailResponse(
            Item item) {

        List<PublicEvidenceResponse> evidence =
                evidenceRepository
                        .findEvidenceByItemId(item.getId())
                        .stream()
                        .map(this::toEvidenceResponse)
                        .toList();

        return new PublicItemDetailResponse(
                item.getId(),
                item.getMeeting().getId(),
                item.getMeeting().getCity(),
                item.getMeeting().getMeetingDate(),
                item.getOfficialItemNumber(),
                item.getTitle(),
                item.getTopic(),
                DecisionStatus.fromValue(
                        item.getDecisionStatus()
                ),
                PublicationState.fromValue(
                        item.getPublicationState()
                ),
                item.getDecisionSummary(),
                item.getResidentGuidanceUrl(),
                evidence
        );
    }

    // Expose only public evidence information.
    private PublicEvidenceResponse toEvidenceResponse(
            Evidence evidence) {

        return new PublicEvidenceResponse(
                evidence.getId(),
                evidence.getDocument().getId(),
                evidence.getDocument().getOfficialUrl(),
                evidence.getPageOrSection(),
                evidence.getExcerpt(),
                evidence.getSourceType()
        );
    }
}
