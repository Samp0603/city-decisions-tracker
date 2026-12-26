package com.citytracker.service;

import com.citytracker.dto.PublicItemExportResponse;
import com.citytracker.dto.PublicItemDetailResponse;
import com.citytracker.dto.PublicEvidenceResponse;
import com.citytracker.dto.PublicSearchFilter;

import com.citytracker.entity.Document;
import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;
import com.citytracker.entity.Meeting;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;

import com.citytracker.repository.ItemRepository;
import com.citytracker.repository.EvidenceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicItemExportServiceTest {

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
        evidence.setExcerpt("Winter storm preparation report.");
        evidence.setSourceType("agenda");
    }

    @Test
    void shouldExportPublishedItemsWithFullDetails() {

        PublicSearchFilter filter = new PublicSearchFilter(
                null, null, null, null, null
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of(publishedItem));

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of(evidence));

        PublicItemExportResponse response =
                publicItemService.exportItems(filter);

        assertEquals(1, response.totalResults());
        assertEquals(1, response.items().size());

        PublicItemDetailResponse item =
                response.items().getFirst();

        assertEquals(10L, item.id());
        assertEquals(1L, item.meetingId());
        assertEquals("Dublin", item.city());
        assertEquals(meetingDate, item.meetingDate());
        assertEquals("8.2", item.officialItemNumber());
        assertEquals("Winter Storm Preparation", item.title());
        assertEquals("Emergency Preparedness", item.topic());

        assertEquals(
                DecisionStatus.SCHEDULED,
                item.decisionStatus()
        );

        assertEquals(
                PublicationState.PUBLISHED,
                item.publicationState()
        );

        assertEquals(
                "The council will receive a report.",
                item.decisionSummary()
        );

        assertEquals(
                "https://dublin.ca.gov/1597",
                item.residentGuidanceUrl()
        );

        assertEquals(1, item.evidence().size());

        PublicEvidenceResponse exportedEvidence =
                item.evidence().getFirst();

        assertEquals(30L, exportedEvidence.id());
        assertEquals(20L, exportedEvidence.documentId());

        assertEquals(
                "https://example.com/agenda.pdf",
                exportedEvidence.officialUrl()
        );

        assertEquals("Page 5", exportedEvidence.pageOrSection());

        assertEquals(
                "Winter storm preparation report.",
                exportedEvidence.excerpt()
        );

        assertEquals("agenda", exportedEvidence.sourceType());
    }

    @Test
    void shouldUseSpecificationForFilteredExport() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "storm",
                "Dublin",
                "Emergency Preparedness",
                meetingDate,
                DecisionStatus.SCHEDULED
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of(publishedItem));

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of(evidence));

        PublicItemExportResponse response =
                publicItemService.exportItems(filter);

        assertEquals(1, response.totalResults());
        assertEquals(10L, response.items().getFirst().id());

        verify(itemRepository).findAll(
                ArgumentMatchers.<Specification<Item>>any()
        );

        verify(evidenceRepository)
                .findEvidenceByItemId(10L);
    }

    @Test
    void shouldReturnEmptyExportWhenNoItemsMatch() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "nonexistent", null, null, null, null
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of());

        PublicItemExportResponse response =
                publicItemService.exportItems(filter);

        assertEquals(0, response.totalResults());
        assertTrue(response.items().isEmpty());

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldPreserveOptionalNullFields() {

        publishedItem.setDecisionSummary(null);
        publishedItem.setResidentGuidanceUrl(null);

        PublicSearchFilter filter = new PublicSearchFilter(
                null, null, null, null, null
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of(publishedItem));

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of(evidence));

        PublicItemExportResponse response =
                publicItemService.exportItems(filter);

        PublicItemDetailResponse item =
                response.items().getFirst();

        assertNull(item.decisionSummary());
        assertNull(item.residentGuidanceUrl());
        assertEquals(1, item.evidence().size());
    }

    @Test
    void shouldExportMultipleEvidenceRecords() {

        Evidence secondEvidence = new Evidence();

        ReflectionTestUtils.setField(
                secondEvidence, "id", 31L
        );

        secondEvidence.setItem(publishedItem);
        secondEvidence.setDocument(evidence.getDocument());
        secondEvidence.setPageOrSection("Page 6");
        secondEvidence.setExcerpt("Additional supporting evidence.");
        secondEvidence.setSourceType("agenda");

        PublicSearchFilter filter = new PublicSearchFilter(
                null, null, null, null, null
        );

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<Item>>any()
        )).thenReturn(List.of(publishedItem));

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of(evidence, secondEvidence));

        PublicItemExportResponse response =
                publicItemService.exportItems(filter);

        assertEquals(1, response.totalResults());

        assertEquals(
                2,
                response.items().getFirst().evidence().size()
        );

        assertEquals(
                31L,
                response.items().getFirst().evidence().get(1).id()
        );
    }

    @Test
    void shouldRejectNullSearchFilter() {

        assertThrows(
                NullPointerException.class,
                () -> publicItemService.exportItems(null)
        );

        verifyNoInteractions(
                itemRepository,
                evidenceRepository
        );
    }

    @Test
    void shouldReturnImmutableExportList() {

        PublicItemExportResponse response =
                PublicItemExportResponse.of(List.of());

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.items().add(null)
        );
    }

    @Test
    void shouldRejectInconsistentTotalResults() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PublicItemExportResponse(
                        1,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectNullExportItems() {

        assertThrows(
                NullPointerException.class,
                () -> PublicItemExportResponse.of(null)
        );
    }
}
