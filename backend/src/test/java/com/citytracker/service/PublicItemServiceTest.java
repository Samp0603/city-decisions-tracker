package com.citytracker.service;

import com.citytracker.dto.PublicEvidenceResponse;
import com.citytracker.dto.PublicItemDetailResponse;
import com.citytracker.dto.PublicItemListResponse;
import com.citytracker.dto.PublicItemSummaryResponse;
import com.citytracker.dto.PublicSearchFilter;

import com.citytracker.entity.Document;
import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;
import com.citytracker.entity.Meeting;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;

import com.citytracker.exception.InvalidItemRequestException;
import com.citytracker.exception.ItemNotFoundException;

import com.citytracker.repository.EvidenceRepository;
import com.citytracker.repository.ItemRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentMatchers;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private EvidenceRepository evidenceRepository;

    @InjectMocks
    private PublicItemService publicItemService;

    private Item publishedItem;
    private Evidence evidence;
    private LocalDate meetingDate;

    @BeforeEach
    void setUp() {

        meetingDate = LocalDate.of(2026, 12, 1);

        Meeting meeting = new Meeting();

        ReflectionTestUtils.setField(
                meeting, "id", 1L
        );

        meeting.setCity("Dublin");
        meeting.setMeetingDate(meetingDate);

        publishedItem = new Item();

        ReflectionTestUtils.setField(
                publishedItem, "id", 10L
        );

        publishedItem.setMeeting(meeting);
        publishedItem.setOfficialItemNumber("8.2");
        publishedItem.setTitle("Winter Storm Preparation");
        publishedItem.setTopic("Emergency Preparedness");
        publishedItem.setDecisionStatus("scheduled");
        publishedItem.setPublicationState("published");

        publishedItem.setDecisionSummary(
                "The council will receive a report."
        );

        publishedItem.setResidentGuidanceUrl(
                "https://dublin.ca.gov/1597"
        );

        Document document = new Document();

        ReflectionTestUtils.setField(
                document, "id", 20L
        );

        document.setOfficialUrl(
                "https://example.com/agenda.pdf"
        );

        evidence = new Evidence();

        ReflectionTestUtils.setField(
                evidence, "id", 30L
        );

        evidence.setItem(publishedItem);
        evidence.setDocument(document);
        evidence.setPageOrSection("Page 5");

        evidence.setExcerpt(
                "The council will receive a report "
                        + "on winter storm preparation."
        );

        evidence.setSourceType("agenda");
    }

    @Test
    void shouldReturnAllPublishedItemsWithoutFilters() {

        PublicSearchFilter filter = new PublicSearchFilter(
                null, null, null, null, null
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of(publishedItem));

        PublicItemListResponse response =
                publicItemService.searchItems(filter);

        assertEquals(1, response.totalResults());
        assertEquals(1, response.items().size());

        PublicItemSummaryResponse item =
                response.items().getFirst();

        assertEquals(10L, item.id());
        assertEquals("Dublin", item.city());
        assertEquals(meetingDate, item.meetingDate());
        assertEquals("8.2", item.officialItemNumber());

        assertEquals(
                "Winter Storm Preparation",
                item.title()
        );

        assertEquals(
                "Emergency Preparedness",
                item.topic()
        );

        assertEquals(
                DecisionStatus.SCHEDULED,
                item.decisionStatus()
        );

        assertEquals(
                PublicationState.PUBLISHED,
                item.publicationState()
        );

        verify(itemRepository).findAll(
                ArgumentMatchers.<Specification<Item>>any()
        );

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldExecuteSpecificationWhenAllFiltersProvided() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "Storm",
                "Dublin",
                "Emergency Preparedness",
                meetingDate,
                DecisionStatus.SCHEDULED
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of(publishedItem));

        PublicItemListResponse response =
                publicItemService.searchItems(filter);

        assertEquals(1, response.totalResults());
        assertEquals(10L, response.items().getFirst().id());

        verify(itemRepository).findAll(
                ArgumentMatchers.<Specification<Item>>any()
        );

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldReturnEmptyListWhenNoItemsMatch() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "unknown", null, null, null, null
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of());

        PublicItemListResponse response =
                publicItemService.searchItems(filter);

        assertEquals(0, response.totalResults());
        assertTrue(response.items().isEmpty());

        verify(itemRepository).findAll(
                ArgumentMatchers.<Specification<Item>>any()
        );

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldReturnPublishedItemDetailsWithEvidence() {

        when(itemRepository.findPublishedItemById(10L))
                .thenReturn(Optional.of(publishedItem));

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of(evidence));

        PublicItemDetailResponse response =
                publicItemService.getItemById(10L);

        assertEquals(10L, response.id());
        assertEquals(1L, response.meetingId());
        assertEquals("Dublin", response.city());
        assertEquals(meetingDate, response.meetingDate());

        assertEquals(
                PublicationState.PUBLISHED,
                response.publicationState()
        );

        assertEquals(
                DecisionStatus.SCHEDULED,
                response.decisionStatus()
        );

        assertEquals(
                "The council will receive a report.",
                response.decisionSummary()
        );

        assertEquals(
                "https://dublin.ca.gov/1597",
                response.residentGuidanceUrl()
        );

        assertEquals(1, response.evidence().size());

        PublicEvidenceResponse result =
                response.evidence().getFirst();

        assertEquals(30L, result.id());
        assertEquals(20L, result.documentId());

        assertEquals(
                "https://example.com/agenda.pdf",
                result.officialUrl()
        );

        assertEquals("Page 5", result.pageOrSection());
        assertEquals(evidence.getExcerpt(), result.excerpt());
        assertEquals("agenda", result.sourceType());
    }

    @Test
    void shouldRejectMissingPublishedItem() {

        when(itemRepository.findPublishedItemById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> publicItemService.getItemById(999L)
        );

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldRejectDraftItemNotReturnedByRepository() {

        when(itemRepository.findPublishedItemById(11L))
                .thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> publicItemService.getItemById(11L)
        );

        verify(itemRepository)
                .findPublishedItemById(11L);

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldRejectZeroItemId() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicItemService.getItemById(0L)
        );

        verifyNoInteractions(
                itemRepository,
                evidenceRepository
        );
    }

    @Test
    void shouldRejectNegativeItemId() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicItemService.getItemById(-1L)
        );

        verifyNoInteractions(
                itemRepository,
                evidenceRepository
        );
    }

    @Test
    void shouldRejectNullItemId() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicItemService.getItemById(null)
        );

        verifyNoInteractions(
                itemRepository,
                evidenceRepository
        );
    }

    @Test
    void shouldPreserveOptionalNullDetailFields() {

        publishedItem.setDecisionSummary(null);
        publishedItem.setResidentGuidanceUrl(null);

        when(itemRepository.findPublishedItemById(10L))
                .thenReturn(Optional.of(publishedItem));

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of(evidence));

        PublicItemDetailResponse response =
                publicItemService.getItemById(10L);

        assertNull(response.decisionSummary());
        assertNull(response.residentGuidanceUrl());

        assertEquals(1, response.evidence().size());
    }

    @Test
    void shouldRejectNullSearchFilter() {

        assertThrows(
                NullPointerException.class,
                () -> publicItemService.searchItems(null)
        );

        verifyNoInteractions(
                itemRepository,
                evidenceRepository
        );
    }
}
