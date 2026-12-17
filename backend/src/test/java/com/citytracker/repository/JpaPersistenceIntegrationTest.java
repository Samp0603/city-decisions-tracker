
package com.citytracker.repository;

import com.citytracker.entity.*;
import com.citytracker.repository.PdfContentPageRepository;
import com.citytracker.repository.PdfContentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class JpaPersistenceIntegrationTest {

    @Autowired
    private MeetingRepository meetingRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private EvidenceRepository evidenceRepository;

    @Autowired
    private PdfContentRepository pdfContentRepository;

    @Autowired
    private PdfContentPageRepository pdfContentPageRepository;

    @Test
    void shouldPersistAndRetrieveRelatedRecords() {

        // 1. Create and save a meeting
        Meeting meeting = new Meeting(
                "Dublin",
                LocalDate.of(2026, 12, 14),
                "TEST-DUB-2026-12-14"
        );

        meeting = meetingRepository.saveAndFlush(meeting);

        assertNotNull(meeting.getId());

        Meeting otherMeeting = meetingRepository.saveAndFlush(new Meeting(
                "Dublin", LocalDate.of(2026, 12, 15), "TEST-DUB-OTHER",
                "https://example.com/meetings/other"
        ));

        PdfContent content = new PdfContent();
        content.setSha256("f".repeat(64));
        content.setStorageKey("pdfs/ff/" + "f".repeat(64) + ".pdf");
        content.setStorageState("unverified");
        content.setExtractionState("extracted");
        content = pdfContentRepository.saveAndFlush(content);

        // 2. Create and save a document
        Document document = new Document();
        document.setMeeting(meeting);
        document.setOfficialUrl("https://example.com/test-report.pdf");
        document.setDocumentType("staff_report");
        document.setPdfContent(content);

        document = documentRepository.saveAndFlush(document);

        assertNotNull(document.getId());

        // 3. Create and save an item
        Item item = new Item();
        item.setMeeting(meeting);
        item.setOfficialItemNumber("TEST-ITEM-01");
        item.setTitle("Test Development Proposal");
        item.setTopic("Urban Planning");

        item = itemRepository.saveAndFlush(item);

        assertNotNull(item.getId());

        // 4. Create and save evidence
        Evidence evidence = new Evidence();
        evidence.setItem(item);
        // Cross-meeting evidence keeps its document FK and remains allowed.
        Document crossMeetingDocument = new Document();
        crossMeetingDocument.setMeeting(otherMeeting);
        crossMeetingDocument.setOfficialUrl("https://example.com/cross-meeting.pdf");
        crossMeetingDocument.setDocumentType("staff_report");
        crossMeetingDocument.setPdfContent(content);
        crossMeetingDocument = documentRepository.saveAndFlush(crossMeetingDocument);
        evidence.setDocument(crossMeetingDocument);
        evidence.setPageOrSection("Page 12");
        evidence.setExcerpt("Test evidence excerpt.");
        evidence.setSourceType("staff_report");

        evidence = evidenceRepository.saveAndFlush(evidence);

        assertNotNull(evidence.getId());

        // Distinct meeting-specific associations can share the canonical content.
        Document sharedDocument = new Document();
        sharedDocument.setMeeting(otherMeeting);
        sharedDocument.setOfficialUrl("https://example.com/other-meeting-report.pdf");
        sharedDocument.setDocumentType("staff_report");
        sharedDocument.setPdfContent(content);
        sharedDocument = documentRepository.saveAndFlush(sharedDocument);

        pdfContentPageRepository.saveAndFlush(new PdfContentPage(
                content, 1, "Test extracted PDF page content."));

        // 6. Verify records can be retrieved
        assertTrue(meetingRepository.findById(meeting.getId()).isPresent());
        assertTrue(documentRepository.findById(document.getId()).isPresent());
        assertTrue(documentRepository.findById(sharedDocument.getId()).isPresent());
        assertTrue(itemRepository.findById(item.getId()).isPresent());
        assertTrue(evidenceRepository.findById(evidence.getId()).isPresent());
        assertEquals(content.getId(), document.getPdfContent().getId());
        assertEquals(content.getId(), sharedDocument.getPdfContent().getId());
        assertTrue(pdfContentRepository.findBySha256("f".repeat(64)).isPresent());
        assertEquals(1,
                pdfContentPageRepository.findAllByDocumentIdOrderByPageNumber(
                        sharedDocument.getId()).size());
        assertEquals(1,
                pdfContentPageRepository.findAllByDocumentIdOrderByPageNumber(
                        document.getId()).size());
        assertTrue(documentRepository
                .findByMeeting_IdAndNormalizedOfficialUrlAndDocumentType(
                        meeting.getId(), "https://example.com/test-report.pdf",
                        "staff_report")
                .isPresent());
        assertEquals(crossMeetingDocument.getId(),
                evidenceRepository.findById(evidence.getId()).orElseThrow()
                        .getDocument().getId());
    }

    @Test
    void shouldEnforceUniqueSharedContentHash() {
        PdfContent first = newContent("c");
        pdfContentRepository.saveAndFlush(first);

        PdfContent duplicate = newContent("c");
        assertThrows(DataIntegrityViolationException.class,
                () -> pdfContentRepository.saveAndFlush(duplicate));
    }

    @Test
    void shouldEnforceDocumentAssociationIdentity() {
        Meeting meeting = meetingRepository.saveAndFlush(new Meeting(
                "Dublin", LocalDate.of(2026, 12, 16), "TEST-DUPLICATE-ASSOC"));
        PdfContent firstContent = pdfContentRepository.saveAndFlush(newContent("d"));
        PdfContent secondContent = pdfContentRepository.saveAndFlush(newContent("e"));

        Document first = new Document();
        first.setMeeting(meeting);
        first.setOfficialUrl("https://example.com/Agenda.pdf");
        first.setDocumentType("agenda");
        first.setPdfContent(firstContent);
        documentRepository.saveAndFlush(first);

        Document duplicate = new Document();
        duplicate.setMeeting(meeting);
        duplicate.setOfficialUrl(" HTTPS://EXAMPLE.COM:443/Agenda.pdf ");
        duplicate.setDocumentType("agenda");
        duplicate.setPdfContent(secondContent);
        assertEquals(first.getNormalizedOfficialUrl(),
                duplicate.getNormalizedOfficialUrl());
        assertThrows(DataIntegrityViolationException.class,
                () -> documentRepository.saveAndFlush(duplicate));
    }

    private PdfContent newContent(String repeatedHashCharacter) {
        PdfContent content = new PdfContent();
        content.setSha256(repeatedHashCharacter.repeat(64));
        content.setStorageKey("pdfs/" + repeatedHashCharacter.repeat(2) + "/"
                + repeatedHashCharacter.repeat(64) + ".pdf");
        content.setStorageState("unverified");
        return content;
    }
}
