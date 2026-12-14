
package com.citytracker.repository;

import com.citytracker.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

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
    private DocumentPageRepository documentPageRepository;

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

        // 2. Create and save a document
        Document document = new Document();
        document.setMeeting(meeting);
        document.setOfficialUrl("https://example.com/test-report.pdf");
        document.setDocumentType("staff_report");
        document.setFileHash("b".repeat(64));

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
        evidence.setDocument(document);
        evidence.setPageOrSection("Page 12");
        evidence.setExcerpt("Test evidence excerpt.");
        evidence.setSourceType("staff_report");

        evidence = evidenceRepository.saveAndFlush(evidence);

        assertNotNull(evidence.getId());

        // 5. Create and save an extracted document page
        DocumentPage page = new DocumentPage();
        page.setDocument(document);
        page.setPageNumber(1);
        page.setText("Test extracted PDF page content.");

        page = documentPageRepository.saveAndFlush(page);

        assertNotNull(page.getId());

        // 6. Verify records can be retrieved
        assertTrue(meetingRepository.findById(meeting.getId()).isPresent());
        assertTrue(documentRepository.findById(document.getId()).isPresent());
        assertTrue(itemRepository.findById(item.getId()).isPresent());
        assertTrue(evidenceRepository.findById(evidence.getId()).isPresent());
        assertTrue(documentPageRepository.findById(page.getId()).isPresent());
    }
}
