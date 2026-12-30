
package com.citytracker.service;

import com.citytracker.entity.Document;
import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;
import com.citytracker.entity.Meeting;
import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;
import com.citytracker.exception.InsufficientEvidenceException;
import com.citytracker.exception.InvalidItemRequestException;
import com.citytracker.exception.ItemNotFoundException;
import com.citytracker.repository.EvidenceRepository;
import com.citytracker.repository.ItemRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemPublicationServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private EvidenceRepository evidenceRepository;

    @Spy
    private DecisionStatusValidationService
            decisionStatusValidationService =
            new DecisionStatusValidationService();

    @InjectMocks
    private ItemPublicationService publicationService;

    private Item item;
    private Meeting meeting;
    private Document document;
    private Evidence evidence;

    @BeforeEach
    void setUp() {

        meeting = new Meeting();
        ReflectionTestUtils.setField(meeting, "id", 1L);

        item = new Item();
        ReflectionTestUtils.setField(item, "id", 1L);

        item.setMeeting(meeting);
        item.setOfficialItemNumber("8.2");
        item.setTitle("Winter Storm Preparation");
        item.setTopic("Emergency Management");

        item.setDecisionStatus(
                DecisionStatus.NOT_VERIFIED.getValue()
        );

        item.setPublicationState(
                PublicationState.DRAFT.getValue()
        );

        document = new Document();
        ReflectionTestUtils.setField(document, "id", 10L);

        document.setMeeting(meeting);
        document.setOfficialUrl(
                "https://example.com/council-agenda.pdf"
        );

        evidence = new Evidence();
        evidence.setId(100L);
        evidence.setItem(item);
        evidence.setDocument(document);
        evidence.setPageOrSection("5");
        evidence.setExcerpt("Council will receive the report.");
        evidence.setSourceType("agenda");
    }

    private void mockExistingItem() {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
    }

    private void mockEvidenceRecords() {

        when(evidenceRepository.findEvidenceByItemId(1L))
                .thenReturn(List.of(evidence));
    }

    private void mockSuccessfulSave() {

        when(itemRepository.saveAndFlush(item))
                .thenReturn(item);
    }

    @Test
    void shouldPublishValidNotVerifiedItem() {

        mockExistingItem();
        mockEvidenceRecords();
        mockSuccessfulSave();

        Item result = publicationService.publishItem(1L);

        assertEquals(
                PublicationState.PUBLISHED.getValue(),
                result.getPublicationState()
        );

        assertEquals(
                DecisionStatus.NOT_VERIFIED.getValue(),
                result.getDecisionStatus()
        );

        verify(itemRepository).saveAndFlush(item);
    }

    @Test
    void shouldPublishScheduledItemWithAgenda() {

        item.setDecisionStatus("scheduled");

        mockExistingItem();
        mockEvidenceRecords();
        mockSuccessfulSave();

        Item result = publicationService.publishItem(1L);

        assertEquals("published", result.getPublicationState());
        assertEquals("scheduled", result.getDecisionStatus());

        verify(itemRepository).saveAndFlush(item);
    }

    @Test
    void shouldPublishApprovedItemWithMinutes() {

        item.setDecisionStatus("approved");

        evidence.setSourceType("minutes");
        evidence.setExcerpt(
                "Council adopted the resolution unanimously."
        );

        mockExistingItem();
        mockEvidenceRecords();
        mockSuccessfulSave();

        Item result = publicationService.publishItem(1L);

        assertEquals("published", result.getPublicationState());
        assertEquals("approved", result.getDecisionStatus());

        verify(itemRepository).saveAndFlush(item);
    }

    @Test
    void shouldRejectApprovalWithAgendaOnly() {

        item.setDecisionStatus("approved");

        mockExistingItem();
        mockEvidenceRecords();

        assertThrows(
                InsufficientEvidenceException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());

        verify(itemRepository, never())
                .saveAndFlush(any(Item.class));
    }

    @Test
    void shouldRejectPublicationWithoutEvidence() {

        mockExistingItem();

        when(evidenceRepository.findEvidenceByItemId(1L))
                .thenReturn(List.of());

        assertThrows(
                InsufficientEvidenceException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());

        verify(itemRepository, never())
                .saveAndFlush(any(Item.class));
    }

    @Test
    void shouldRejectMissingItem() {

        when(itemRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> publicationService.publishItem(999L)
        );

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldRejectInvalidItemId() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(0L)
        );

        verifyNoInteractions(
                itemRepository,
                evidenceRepository
        );
    }

    @Test
    void shouldRejectMissingTitle() {

        item.setTitle(" ");

        mockExistingItem();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());

        verifyNoInteractions(evidenceRepository);
    }

    @Test
    void shouldRejectMissingMeeting() {

        item.setMeeting(null);

        mockExistingItem();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());
    }

    @Test
    void shouldRejectExcessiveSummaryLength() {

        item.setDecisionSummary("A".repeat(2001));

        mockExistingItem();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());
    }

    @Test
    void shouldRejectInvalidEvidenceOwnership() {

        Item anotherItem = new Item();

        ReflectionTestUtils.setField(
                anotherItem, "id", 2L
        );

        evidence.setItem(anotherItem);

        mockExistingItem();
        mockEvidenceRecords();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());

        verify(itemRepository, never())
                .saveAndFlush(any(Item.class));
    }

    @Test
    void shouldRejectMissingEvidenceDocument() {

        evidence.setDocument(null);

        mockExistingItem();
        mockEvidenceRecords();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());
    }

    @Test
    void shouldRejectBlankEvidenceExcerpt() {

        evidence.setExcerpt(" ");

        mockExistingItem();
        mockEvidenceRecords();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());
    }

    @Test
    void shouldRejectInvalidEvidenceSourceType() {

        evidence.setSourceType("invalid_source");

        mockExistingItem();
        mockEvidenceRecords();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());
    }

    @Test
    void shouldRejectInvalidResidentGuidanceUrl() {

        item.setResidentGuidanceUrl("ftp://example.com");

        mockExistingItem();

        assertThrows(
                InvalidItemRequestException.class,
                () -> publicationService.publishItem(1L)
        );

        assertEquals("draft", item.getPublicationState());
    }

    @Test
    void shouldAllowRepeatedValidPublication() {

        item.setPublicationState("published");

        mockExistingItem();
        mockEvidenceRecords();

        Item result = publicationService.publishItem(1L);

        assertEquals("published", result.getPublicationState());

        verify(itemRepository, never())
                .saveAndFlush(any(Item.class));
    }

    @Test
    void shouldAllowValidCrossMeetingEvidence() {

        Meeting anotherMeeting = new Meeting();

        ReflectionTestUtils.setField(
                anotherMeeting, "id", 2L
        );

        document.setMeeting(anotherMeeting);

        mockExistingItem();
        mockEvidenceRecords();
        mockSuccessfulSave();

        Item result = publicationService.publishItem(1L);

        assertEquals("published", result.getPublicationState());

        verify(itemRepository).saveAndFlush(item);
    }
}
