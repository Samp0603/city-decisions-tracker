package com.citytracker.integration;

import com.citytracker.dto.DocumentUploadRequest;
import com.citytracker.entity.Document;
import com.citytracker.repository.DocumentRepository;
import com.citytracker.service.DocumentUploadService;
import com.citytracker.repository.MeetingRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentUploadIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired DocumentRepository documents;
    @Autowired DocumentUploadService uploadService;
    @Autowired MeetingRepository meetings;
    @Autowired ObjectMapper objectMapper;

    @Test
    void uploadAndPageRetrievalUseDocumentIdAndCanonicalPageShape() throws Exception {
        String suffix = UUID.randomUUID().toString();
        byte[] pdf = pdf("Phase four page content");
        String json = upload(suffix, "https://example.test/a.pdf", pdf, 201);
        long id = jsonLong(json, "documentId");
        mvc.perform(MockMvcRequestBuilders.get("/api/documents/{id}/pages", id)
                        .with(SecurityMockMvcRequestPostProcessors.user("reviewer").roles("REVIEWER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(id))
                .andExpect(jsonPath("$.extractionState").value("extracted"))
                .andExpect(jsonPath("$.pages[0].pageNumber").value(1))
                .andExpect(jsonPath("$.pages[0].text").value("Phase four page content"))
                .andExpect(jsonPath("$.pages[0].id").doesNotExist());
    }

    @Test
    void sameAssociationAndContentReusesDocumentAndChangedContentConflicts() throws Exception {
        String suffix = UUID.randomUUID().toString();
        byte[] original = pdf("original");
        String first = upload(suffix, "https://example.test/agenda.pdf", original, 201);
        long id = jsonLong(first, "documentId");
        String duplicate = upload(suffix, "https://example.test/agenda.pdf", original, 200);
        assertEquals(id, jsonLong(duplicate, "documentId"));
        assertTrue(duplicate.contains("\"duplicate\":true"));
        mvc.perform(withCsrf(uploadRequest(suffix, "https://example.test/agenda.pdf", pdf("changed")))
                        .with(SecurityMockMvcRequestPostProcessors.user("reviewer").roles("REVIEWER")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_CONTENT_CONFLICT"));
        assertEquals(id, jsonLong(upload(suffix, "https://example.test/agenda.pdf", original, 200), "documentId"));
    }

    @Test
    void differentAssociationsWithIdenticalPdfShareContentAndPages() throws Exception {
        String suffix = UUID.randomUUID().toString();
        byte[] pdf = pdf("shared canonical text");
        long firstId = jsonLong(upload(suffix, "https://example.test/one.pdf", pdf, 201), "documentId");
        long secondId = jsonLong(upload(suffix, "https://example.test/two.pdf", pdf, 201), "documentId");
        assertNotEquals(firstId, secondId);
        Document first = documents.findById(firstId).orElseThrow();
        Document second = documents.findById(secondId).orElseThrow();
        assertEquals(first.getPdfContent().getId(), second.getPdfContent().getId());
        for (long id : new long[]{firstId, secondId}) {
            mvc.perform(MockMvcRequestBuilders.get("/api/documents/{id}/pages", id)
                            .with(SecurityMockMvcRequestPostProcessors.user("reviewer").roles("REVIEWER")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.documentId").value(id))
                    .andExpect(jsonPath("$.pages[0].text").value("shared canonical text"));
        }
    }

    @Test
    void concurrentSameAssociationUploadsConvergeOnOneDocument() throws Exception {
        String suffix = UUID.randomUUID().toString();
        byte[] pdf = pdf("concurrent content");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        var a = CompletableFuture.supplyAsync(() -> directUpload(suffix, pdf, ready, start));
        var b = CompletableFuture.supplyAsync(() -> directUpload(suffix, pdf, ready, start));
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        var first = a.join();
        var second = b.join();
        assertEquals(first.body().documentId(), second.body().documentId());
        assertEquals(1, documents.countByMeeting_IdAndNormalizedOfficialUrlAndDocumentType(
                first.body().meetingId(), "https://example.test/concurrent.pdf", "agenda"));
        assertEquals(first.body().meetingId(), second.body().meetingId());
        assertTrue(meetings.findByCityAndStableSourceId("Phase Four City",
                "phase4-" + suffix).isPresent());
        assertTrue(first.body().duplicate() || second.body().duplicate());
    }

    @Test
    void extractionFailureIsRecordedAsManualRequired() throws Exception {
        String suffix = UUID.randomUUID().toString();
        long id = jsonLong(upload(suffix, "https://example.test/blank.pdf", pdf(""), 201), "documentId");
        mvc.perform(MockMvcRequestBuilders.get("/api/documents/{id}/pages", id)
                        .with(SecurityMockMvcRequestPostProcessors.user("reviewer").roles("REVIEWER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.extractionState").value("manual_required"))
                .andExpect(jsonPath("$.pages.length()").value(0));
    }

    private String upload(String suffix, String url, byte[] bytes, int expectedStatus) throws Exception {
        var result = mvc.perform(withCsrf(uploadRequest(suffix, url, bytes))
                        .with(SecurityMockMvcRequestPostProcessors.user("reviewer").roles("REVIEWER")))
                .andExpect(response -> assertEquals(expectedStatus, response.getResponse().getStatus()))
                .andReturn();
        return result.getResponse().getContentAsString();
    }

    private MockMultipartHttpServletRequestBuilder withCsrf(
            MockMultipartHttpServletRequestBuilder request) throws Exception {
        var result = mvc.perform(MockMvcRequestBuilders.get("/api/auth/csrf"))
                .andExpect(status().isOk()).andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        return request.session(session).header(body.path("headerName").asText(), body.path("token").asText());
    }

    private MockMultipartHttpServletRequestBuilder uploadRequest(String suffix, String url, byte[] bytes) {
        return MockMvcRequestBuilders.multipart("/api/documents")
                .file(new MockMultipartFile("file", "document.pdf", "application/pdf", bytes))
                .param("city", "Phase Four City")
                .param("meetingDate", "2026-12-16")
                .param("stableSourceId", "phase4-" + suffix)
                .param("officialUrl", url)
                .param("documentType", "agenda");
    }

    private DocumentUploadService.UploadResult directUpload(String suffix, byte[] bytes,
            CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
        DocumentUploadRequest request = new DocumentUploadRequest();
        request.setCity("Phase Four City");
        request.setMeetingDate(LocalDate.of(2026, 12, 16));
        request.setStableSourceId("phase4-" + suffix);
        request.setOfficialUrl("https://example.test/concurrent.pdf");
        request.setDocumentType("agenda");
        request.setFile(new MockMultipartFile("file", "document.pdf", "application/pdf", bytes));
        return uploadService.upload(request);
    }

    private long jsonLong(String json, String name) {
        var matcher = java.util.regex.Pattern.compile("\\\"" + name + "\\\":(\\d+)").matcher(json);
        assertTrue(matcher.find(), json);
        return Long.parseLong(matcher.group(1));
    }

    private byte[] pdf(String text) throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            if (!text.isEmpty()) {
                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    stream.beginText();
                    stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    stream.newLineAtOffset(50, 700);
                    stream.showText(text);
                    stream.endText();
                }
            }
            document.save(out);
            return out.toByteArray();
        }
    }
}
