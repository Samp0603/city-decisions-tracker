

package com.citytracker.service;

import com.citytracker.dto.ItemListResponse;
import com.citytracker.dto.ItemRequest;
import com.citytracker.dto.ItemResponse;
import com.citytracker.entity.Document;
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
import org.mockito.InjectMocks;
import org.springframework.test.util.ReflectionTestUtils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Spy;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewerItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private MeetingRepository meetingRepository;

    @Mock
    private EvidenceRepository evidenceRepository;

    @Spy
    private DecisionStatusValidationService
            decisionStatusValidationService =
            new DecisionStatusValidationService();

    @InjectMocks
    private ReviewerItemService service;

    @BeforeEach
    void setUp() {

        service = new ReviewerItemService(
                itemRepository,
                meetingRepository,
                evidenceRepository,
                decisionStatusValidationService
        );
    }

    // Create a valid item request.
    private ItemRequest validRequest() {

        return new ItemRequest(
                1L,
                "8.2",
                "Winter Storm Preparation",
                "Emergency Preparedness",
                DecisionStatus.NOT_VERIFIED,
                "The final outcome has not been verified.",
                null
        );
    }

    // Create and configure a meeting mock.
    private Meeting mockMeeting() {

        Meeting meeting = mock(Meeting.class);

        lenient().when(meeting.getId())
                .thenReturn(1L);

        lenient().when(meeting.getCity())
                .thenReturn("Dublin");

        lenient().when(meeting.getMeetingDate())
                .thenReturn(LocalDate.of(2026, 12, 1));

        return meeting;
    }

    // Create and configure an item mock.
    private Item mockItem(String publicationState) {

        Item item = mock(Item.class);

        Meeting meeting = mockMeeting();

        lenient().when(item.getId())
                .thenReturn(10L);

        lenient().when(item.getMeeting())
                .thenReturn(meeting);

        lenient().when(item.getOfficialItemNumber())
                .thenReturn("8.2");

        lenient().when(item.getTitle())
                .thenReturn("Winter Storm Preparation");

        lenient().when(item.getTopic())
                .thenReturn("Emergency Preparedness");

        lenient().when(item.getDecisionStatus())
                .thenReturn("not_verified");

        lenient().when(item.getPublicationState())
                .thenReturn(publicationState);

        lenient().when(item.getDecisionSummary())
                .thenReturn(
                        "The final outcome has not been verified."
                );

        return item;
    }

    // Test 1: Retrieve all items.
    @Test
    void shouldRetrieveAllItems() {

        Item item = mockItem("draft");

        when(itemRepository.findReviewerItems(null, null))
                .thenReturn(List.of(item));

        ItemListResponse response =
                service.getItems(null, null);

        assertEquals(1L, response.totalResults());

        assertEquals(
                10L,
                response.items().getFirst().id()
        );

        assertEquals(
                "Dublin",
                response.items().getFirst().city()
        );

        verifyNoInteractions(evidenceRepository);
    }

    // Test 2: Filter by meeting and publication state.
    @Test
    void shouldFilterItemsByMeetingAndPublicationState() {

        Item item = mockItem("draft");

        when(itemRepository.findReviewerItems(1L, "draft"))
                .thenReturn(List.of(item));

        ItemListResponse response =
                service.getItems(1L, "draft");

        assertEquals(1L, response.totalResults());

        assertEquals(
                PublicationState.DRAFT,
                response.items().getFirst().publicationState()
        );

        verify(itemRepository)
                .findReviewerItems(1L, "draft");
    }

    // Test 3: Return an empty item list.
    @Test
    void shouldReturnEmptyListWhenNoItemsExist() {

        when(itemRepository.findReviewerItems(null, null))
                .thenReturn(List.of());

        ItemListResponse response =
                service.getItems(null, null);

        assertEquals(0L, response.totalResults());

        assertTrue(response.items().isEmpty());
    }

    // Test 4: Reject invalid publication state.
    @Test
    void shouldRejectInvalidPublicationState() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> service.getItems(null, "invalid")
        );

        verifyNoInteractions(itemRepository);
    }

    // Test 5: Reject negative meeting ID.
    @Test
    void shouldRejectNegativeMeetingId() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> service.getItems(-1L, null)
        );

        verifyNoInteractions(itemRepository);
    }

    // Test 6: Retrieve an item with linked evidence.
    @Test
    void shouldRetrieveItemWithLinkedEvidence() {

        Item item = mockItem("draft");

        Document document = mock(Document.class);

        when(document.getId())
                .thenReturn(5L);

        when(document.getOfficialUrl())
                .thenReturn("https://example.com/agenda.pdf");

        Evidence evidence = new Evidence();

        evidence.setId(20L);
        evidence.setItem(item);
        evidence.setDocument(document);
        evidence.setPageOrSection("Page 5");
        evidence.setExcerpt("Official council report.");
        evidence.setSourceType("agenda");

        when(itemRepository.findById(10L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of(evidence));

        ItemResponse response = service.getItem(10L);

        assertEquals(10L, response.id());

        assertEquals(1, response.evidence().size());

        assertEquals(
                20L,
                response.evidence().getFirst().id()
        );

        assertEquals(
                10L,
                response.evidence().getFirst().itemId()
        );

        assertEquals(
                5L,
                response.evidence().getFirst().documentId()
        );

        assertEquals(
                "https://example.com/agenda.pdf",
                response.evidence().getFirst().officialUrl()
        );

        assertEquals(
                "Page 5",
                response.evidence().getFirst().pageOrSection()
        );

        assertEquals(
                "Official council report.",
                response.evidence().getFirst().excerpt()
        );

        assertEquals(
                "agenda",
                response.evidence().getFirst().sourceType()
        );
    }

    // Test 7: Reject retrieval of a nonexistent item.
    @Test
    void shouldThrowExceptionWhenItemDoesNotExist() {

        when(itemRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> service.getItem(999L)
        );
    }

    // Test 8: Create a new draft item.
    @Test
    void shouldCreateNewDraftItem() {

        Meeting meeting = mockMeeting();

        when(meetingRepository.findById(1L))
                .thenReturn(Optional.of(meeting));

        when(itemRepository
                .existsByMeeting_IdAndOfficialItemNumber(
                        1L, "8.2"))
                .thenReturn(false);

        when(itemRepository.saveAndFlush(any(Item.class)))
                .thenAnswer(invocation -> {

                    Item submitted = invocation.getArgument(0);

                    assertEquals(
                            "draft",
                            submitted.getPublicationState()
                    );

                    assertEquals(
                            "not_verified",
                            submitted.getDecisionStatus()
                    );

                    assertEquals(
                            "8.2",
                            submitted.getOfficialItemNumber()
                    );

                    assertEquals(
                            "Winter Storm Preparation",
                            submitted.getTitle()
                    );

                    assertSame(
                            meeting,
                            submitted.getMeeting()
                    );

                    ReflectionTestUtils.setField(submitted, "id", 10L);

                    return submitted;
                });

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of());

        ItemResponse response =
                service.createItem(validRequest());

        assertEquals(10L, response.id());

        assertEquals(
                PublicationState.DRAFT,
                response.publicationState()
        );

        assertEquals(
                DecisionStatus.NOT_VERIFIED,
                response.decisionStatus()
        );

        assertTrue(response.evidence().isEmpty());

        verify(itemRepository)
                .saveAndFlush(any(Item.class));
    }

    // Test 9: Reject duplicate item creation.
    @Test
    void shouldRejectDuplicateItemCreation() {

        Meeting meeting = mockMeeting();

        when(meetingRepository.findById(1L))
                .thenReturn(Optional.of(meeting));

        when(itemRepository
                .existsByMeeting_IdAndOfficialItemNumber(
                        1L, "8.2"))
                .thenReturn(true);

        assertThrows(
                ItemConflictException.class,
                () -> service.createItem(validRequest())
        );

        verify(itemRepository, never())
                .saveAndFlush(any(Item.class));
    }

    // Test 10: Reject creation for a nonexistent meeting.
    @Test
    void shouldRejectCreationForNonexistentMeeting() {

        when(meetingRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                MeetingNotFoundException.class,
                () -> service.createItem(validRequest())
        );

        verifyNoInteractions(itemRepository);
    }

    // Test 11: Update an existing draft item.
    @Test
    void shouldUpdateExistingDraftItem() {

        Item item = mockItem("draft");

        Meeting meeting = mockMeeting();

        when(itemRepository.findById(10L))
                .thenReturn(Optional.of(item));

        when(meetingRepository.findById(1L))
                .thenReturn(Optional.of(meeting));

        when(itemRepository.saveAndFlush(item))
                .thenReturn(item);

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of());

        ItemResponse response =
                service.updateItem(10L, validRequest());

        verify(item)
                .setTitle("Winter Storm Preparation");

        verify(item)
                .setMeeting(meeting);

        verify(itemRepository)
                .saveAndFlush(item);

        verify(item, never())
                .setPublicationState("published");

        assertEquals(
                PublicationState.DRAFT,
                response.publicationState()
        );
    }

    // Test 12: Reject duplicate item during update.
    @Test
    void shouldRejectDuplicateItemDuringUpdate() {

        Item item = mockItem("draft");

        Meeting meeting = mockMeeting();

        when(itemRepository.findById(10L))
                .thenReturn(Optional.of(item));

        when(meetingRepository.findById(1L))
                .thenReturn(Optional.of(meeting));

        when(itemRepository
                .existsByMeeting_IdAndOfficialItemNumberAndIdNot(
                        1L, "8.2", 10L))
                .thenReturn(true);

        assertThrows(
                ItemConflictException.class,
                () -> service.updateItem(10L, validRequest())
        );

        verify(itemRepository, never())
                .saveAndFlush(any(Item.class));
    }

    // Test 13: Return a modified published item to draft.
    @Test
    void shouldReturnModifiedPublishedItemToDraft() {

        Meeting meeting = mockMeeting();

        Item item = new Item();

        ReflectionTestUtils.setField(item, "id", 10L);
        item.setMeeting(meeting);
        item.setOfficialItemNumber("8.2");
        item.setTitle("Winter Storm Preparation");
        item.setTopic("Emergency Preparedness");
        item.setDecisionStatus("not_verified");
        item.setPublicationState("published");
        item.setDecisionSummary(
                "The final outcome has not been verified."
        );

        when(itemRepository.findById(10L))
                .thenReturn(Optional.of(item));

        when(meetingRepository.findById(1L))
                .thenReturn(Optional.of(meeting));

        when(itemRepository.saveAndFlush(item))
                .thenReturn(item);

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of());

        ItemRequest updatedRequest = new ItemRequest(
                1L,
                "8.2",
                "Updated Winter Storm Preparation",
                "Emergency Preparedness",
                DecisionStatus.NOT_VERIFIED,
                null,
                null
        );

        ItemResponse response =
                service.updateItem(10L, updatedRequest);

        assertEquals(
                "draft",
                item.getPublicationState()
        );

        assertEquals(
                PublicationState.DRAFT,
                response.publicationState()
        );

        assertEquals(
                "Updated Winter Storm Preparation",
                response.title()
        );

        verify(itemRepository)
                .saveAndFlush(item);
    }

    // Test 14: Preserve an unchanged published item.
    @Test
    void shouldPreservePublicationStateWhenItemIsUnchanged() {

        Item item = mockItem("published");

        Meeting meeting = mockMeeting();

        when(itemRepository.findById(10L))
                .thenReturn(Optional.of(item));

        when(meetingRepository.findById(1L))
                .thenReturn(Optional.of(meeting));

        when(itemRepository.saveAndFlush(item))
                .thenReturn(item);

        when(evidenceRepository.findEvidenceByItemId(10L))
                .thenReturn(List.of());

        ItemResponse response =
                service.updateItem(10L, validRequest());

        verify(item, never())
                .setPublicationState(anyString());

        assertEquals(
                PublicationState.PUBLISHED,
                response.publicationState()
        );
    }
}
