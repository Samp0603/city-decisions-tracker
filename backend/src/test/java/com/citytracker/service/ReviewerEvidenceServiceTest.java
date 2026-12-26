
package com.citytracker.service;

import com.citytracker.dto.EvidenceRequest;
import com.citytracker.dto.EvidenceResponse;
import com.citytracker.entity.Document;
import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;
import com.citytracker.enums.SourceType;
import com.citytracker.exception.DocumentNotFoundException;
import com.citytracker.exception.EvidenceNotFoundException;
import com.citytracker.exception.InvalidEvidenceRequestException;
import com.citytracker.exception.ItemNotFoundException;
import com.citytracker.repository.DocumentRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewerEvidenceServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private EvidenceRepository evidenceRepository;

    @Spy
    private DecisionStatusValidationService
            decisionStatusValidationService =
            new DecisionStatusValidationService();

    @InjectMocks
    private ReviewerEvidenceService service;

    private Item item;
    private Document document;
    private Evidence evidence;
    private EvidenceRequest request;

    @BeforeEach
    void setUp() {

        item = new Item();

        ReflectionTestUtils.setField(item, "id", 1L);

        item.setDecisionStatus("not_verified");
        item.setPublicationState("draft");

        document = new Document();

        ReflectionTestUtils.setField(document, "id", 10L);
        ReflectionTestUtils.setField(
                document,
                "officialUrl",
                "https://example.com/agenda.pdf"
        );

        evidence = new Evidence();

        evidence.setId(100L);
        evidence.setItem(item);
        evidence.setDocument(document);
        evidence.setPageOrSection("Page 5");
        evidence.setExcerpt("Original evidence excerpt.");
        evidence.setSourceType("agenda");

        request = new EvidenceRequest(
                10L,
                "Page 5",
                "Original evidence excerpt.",
                SourceType.AGENDA
        );
    }

    // 1. Add valid evidence.
    @Test
    void shouldAddEvidenceSuccessfully() {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(documentRepository.findById(10L))
                .thenReturn(Optional.of(document));

        when(evidenceRepository.saveAndFlush(any(Evidence.class)))
                .thenAnswer(invocation -> {

                    Evidence saved = invocation.getArgument(0);

                    saved.setId(100L);

                    return saved;
                });

        EvidenceResponse response =
                service.addEvidence(1L, request);

        assertEquals(100L, response.id());
        assertEquals(1L, response.itemId());
        assertEquals(10L, response.documentId());
        assertEquals("Page 5", response.pageOrSection());
        assertEquals("agenda", response.sourceType());

        assertEquals(
                "https://example.com/agenda.pdf",
                response.officialUrl()
        );

        verify(evidenceRepository)
                .saveAndFlush(any(Evidence.class));
    }

    // 2. Reject a missing item.
    @Test
    void shouldRejectMissingItem() {

        when(itemRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> service.addEvidence(999L, request)
        );

        verifyNoInteractions(
                documentRepository,
                evidenceRepository
        );
    }

    // 3. Reject a missing document.
    @Test
    void shouldRejectMissingDocument() {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(documentRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                DocumentNotFoundException.class,
                () -> service.addEvidence(1L, request)
        );

        verifyNoInteractions(evidenceRepository);
    }

    // 4. Reject an invalid item ID.
    @Test
    void shouldRejectInvalidItemId() {

        assertThrows(
                InvalidEvidenceRequestException.class,
                () -> service.addEvidence(-1L, request)
        );

        verifyNoInteractions(
                itemRepository,
                documentRepository,
                evidenceRepository
        );
    }

    // 5. Update existing evidence.
    @Test
    void shouldUpdateEvidenceSuccessfully() {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.of(evidence));

        when(documentRepository.findById(10L))
                .thenReturn(Optional.of(document));

        when(evidenceRepository.saveAndFlush(evidence))
                .thenReturn(evidence);

        EvidenceRequest updatedRequest =
                new EvidenceRequest(
                        10L,
                        "Page 6",
                        "Updated evidence excerpt.",
                        SourceType.AGENDA
                );

        EvidenceResponse response =
                service.updateEvidence(
                        1L,
                        100L,
                        updatedRequest
                );

        assertEquals("Page 6", response.pageOrSection());

        assertEquals(
                "Updated evidence excerpt.",
                response.excerpt()
        );

        verify(evidenceRepository)
                .saveAndFlush(evidence);
    }

    // 6. Reject evidence belonging to another item.
    @Test
    void shouldRejectIncorrectEvidenceOwnership() {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(
                EvidenceNotFoundException.class,
                () -> service.updateEvidence(
                        1L,
                        100L,
                        request
                )
        );

        verifyNoInteractions(documentRepository);

        verify(evidenceRepository, never())
                .saveAndFlush(any(Evidence.class));
    }

    // 7. Remove existing evidence.
    @Test
    void shouldRemoveEvidenceSuccessfully() {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.of(evidence));

        service.removeEvidence(1L, 100L);

        verify(evidenceRepository).delete(evidence);
        verify(evidenceRepository).flush();
    }

    // 8. Reject deletion of missing evidence.
    @Test
    void shouldRejectDeletionOfMissingEvidence() {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(999L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(
                EvidenceNotFoundException.class,
                () -> service.removeEvidence(1L, 999L)
        );

        verify(evidenceRepository, never())
                .delete(any(Evidence.class));
    }

    // 9. Downgrade unsupported decision status.
    @Test
    void shouldDowngradeUnsupportedDecisionStatus() {

        item.setDecisionStatus("scheduled");

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.of(evidence));

        when(evidenceRepository.findEvidenceByItemId(1L))
                .thenReturn(List.of());

        service.removeEvidence(1L, 100L);

        assertEquals(
                "not_verified",
                item.getDecisionStatus()
        );

        verify(itemRepository).save(item);
    }

    // 10. Preserve status when qualifying evidence remains.
    @Test
    void shouldPreserveSupportedDecisionStatus() {

        item.setDecisionStatus("scheduled");

        Evidence remainingEvidence = new Evidence();

        remainingEvidence.setId(101L);
        remainingEvidence.setSourceType("agenda");

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.of(evidence));

        when(evidenceRepository.findEvidenceByItemId(1L))
                .thenReturn(List.of(remainingEvidence));

        service.removeEvidence(1L, 100L);

        assertEquals(
                "scheduled",
                item.getDecisionStatus()
        );
    }

    // 11. Return a published item to draft.
    @Test
    void shouldReturnPublishedItemToDraft() {

        item.setPublicationState("published");

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.of(evidence));

        service.removeEvidence(1L, 100L);

        assertEquals(
                "draft",
                item.getPublicationState()
        );

        verify(itemRepository).save(item);
    }

    // 12. Prevent automatic decision promotion.
    @Test
    void shouldNotAutomaticallyPromoteDecisionStatus() {

        EvidenceRequest minutesRequest =
                new EvidenceRequest(
                        10L,
                        "Page 2",
                        "Council approved the recommendation.",
                        SourceType.MINUTES
                );

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(documentRepository.findById(10L))
                .thenReturn(Optional.of(document));

        when(evidenceRepository.saveAndFlush(any(Evidence.class)))
                .thenAnswer(invocation -> {

                    Evidence saved = invocation.getArgument(0);

                    saved.setId(100L);

                    return saved;
                });

        service.addEvidence(1L, minutesRequest);

        assertEquals(
                "not_verified",
                item.getDecisionStatus()
        );
    }

    // 13. Preserve publication state for an unchanged update.
    @Test
    void shouldPreservePublicationStateForUnchangedUpdate() {

        item.setPublicationState("published");

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.of(evidence));

        when(documentRepository.findById(10L))
                .thenReturn(Optional.of(document));

        EvidenceResponse response =
                service.updateEvidence(
                        1L,
                        100L,
                        request
                );

        assertEquals(100L, response.id());

        assertEquals(
                "published",
                item.getPublicationState()
        );

        verify(evidenceRepository, never())
                .saveAndFlush(any(Evidence.class));

        verify(itemRepository, never())
                .save(any(Item.class));
    }

    // 14. An agenda alone cannot support approval.
    @Test
    void shouldDowngradeApprovalWhenOnlyAgendaRemains() {

        item.setDecisionStatus("approved");
        item.setPublicationState("published");

        Evidence remainingAgenda = new Evidence();

        remainingAgenda.setId(101L);
        remainingAgenda.setSourceType("agenda");

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(evidenceRepository
                .findEvidenceByIdAndItemId(100L, 1L))
                .thenReturn(Optional.of(evidence));

        when(evidenceRepository.findEvidenceByItemId(1L))
                .thenReturn(List.of(remainingAgenda));

        service.removeEvidence(1L, 100L);

        assertEquals(
                "not_verified",
                item.getDecisionStatus()
        );

        assertEquals(
                "draft",
                item.getPublicationState()
        );
    }
}
