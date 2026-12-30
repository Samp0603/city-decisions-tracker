package com.citytracker.dto;

import com.citytracker.enums.DocumentType;
import com.citytracker.enums.ExtractionState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DocumentResponseSerializationTest {

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void shouldSerializeDocumentMetadata() {

        DocumentResponse response = createDocument();

        JsonNode json = serialize(response);

        assertEquals(1L, json.get("id").asLong());
        assertEquals(1L, json.get("meetingId").asLong());
        assertEquals("Dublin", json.get("city").asText());

        assertEquals(
                "2026-12-01",
                json.get("meetingDate").asText()
        );

        assertEquals(
                "https://www.dublin.ca.gov/agenda.pdf",
                json.get("officialUrl").asText()
        );

        assertEquals(
                "agenda",
                json.get("documentType").asText()
        );

        assertEquals(
                "extracted",
                json.get("extractionState").asText()
        );

        assertEquals(7, json.size());
    }

    @ParameterizedTest
    @EnumSource(DocumentType.class)
    void shouldSerializeDocumentTypeUsingContractValue(
            DocumentType documentType) {

        DocumentResponse response =
                new DocumentResponse(
                        1L,
                        1L,
                        "Dublin",
                        LocalDate.of(2026, 12, 1),
                        "https://www.dublin.ca.gov/agenda.pdf",
                        documentType,
                        ExtractionState.EXTRACTED
                );

        JsonNode json = serialize(response);

        assertEquals(
                documentType.getValue(),
                json.get("documentType").asText()
        );
    }

    @ParameterizedTest
    @EnumSource(ExtractionState.class)
    void shouldSerializeExtractionStateUsingContractValue(
            ExtractionState extractionState) {

        DocumentResponse response =
                new DocumentResponse(
                        1L,
                        1L,
                        "Dublin",
                        LocalDate.of(2026, 12, 1),
                        "https://www.dublin.ca.gov/agenda.pdf",
                        DocumentType.AGENDA,
                        extractionState
                );

        JsonNode json = serialize(response);

        assertEquals(
                extractionState.getValue(),
                json.get("extractionState").asText()
        );
    }

    @Test
    void shouldSerializeDocumentList() {

        DocumentListResponse response =
                DocumentListResponse.of(
                        List.of(createDocument())
                );

        JsonNode json = serialize(response);

        assertEquals(
                1,
                json.get("totalResults").asLong()
        );

        assertTrue(json.get("documents").isArray());

        assertEquals(
                1,
                json.get("documents").size()
        );

        assertEquals(
                "Dublin",
                json.get("documents")
                        .get(0)
                        .get("city")
                        .asText()
        );

        assertEquals(2, json.size());
    }

    @Test
    void shouldSerializeEmptyDocumentList() {

        DocumentListResponse response =
                DocumentListResponse.of(List.of());

        JsonNode json = serialize(response);

        assertEquals(
                0,
                json.get("totalResults").asLong()
        );

        assertTrue(json.get("documents").isArray());
        assertEquals(0, json.get("documents").size());
    }

    @Test
    void shouldSerializeExtractedDocumentPages() {

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.EXTRACTED,
                        List.of(
                                new DocumentPageResponse(
                                        1,
                                        "Meeting Agenda"
                                ),
                                new DocumentPageResponse(
                                        2,
                                        "Agenda Items"
                                )
                        )
                );

        JsonNode json = serialize(response);

        assertEquals(
                1L,
                json.get("documentId").asLong()
        );

        assertEquals(
                "extracted",
                json.get("extractionState").asText()
        );

        assertEquals(2, json.get("pages").size());

        JsonNode firstPage =
                json.get("pages").get(0);

        assertEquals(
                1,
                firstPage.get("pageNumber").asInt()
        );

        assertEquals(
                "Meeting Agenda",
                firstPage.get("text").asText()
        );

        assertEquals(2, firstPage.size());
        assertEquals(3, json.size());
    }

    @Test
    void shouldSerializePendingDocumentWithEmptyPages() {

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.PENDING,
                        List.of()
                );

        JsonNode json = serialize(response);

        assertEquals(
                "pending",
                json.get("extractionState").asText()
        );

        assertTrue(json.get("pages").isArray());
        assertEquals(0, json.get("pages").size());
    }

    @Test
    void shouldSerializeManualRequiredWithEmptyPages() {

        DocumentPagesResponse response =
                new DocumentPagesResponse(
                        1L,
                        ExtractionState.MANUAL_REQUIRED,
                        List.of()
                );

        JsonNode json = serialize(response);

        assertEquals(
                "manual_required",
                json.get("extractionState").asText()
        );

        assertTrue(json.get("pages").isArray());
        assertEquals(0, json.get("pages").size());
    }

    @Test
    void shouldPreserveMultilinePageText() {

        String text =
                "Meeting Agenda\n\nItem 8.2\nWinter Storm Preparation";

        DocumentPageResponse response =
                new DocumentPageResponse(5, text);

        JsonNode json = serialize(response);

        assertEquals(
                5,
                json.get("pageNumber").asInt()
        );

        assertEquals(
                text,
                json.get("text").asText()
        );
    }

    @Test
    void shouldNotExposeInternalStorageInformation() {

        JsonNode json = serialize(createDocument());

        assertFalse(json.has("fileHash"));
        assertFalse(json.has("storageKey"));
        assertFalse(json.has("storagePath"));
        assertFalse(json.has("storedPdfFileId"));
        assertFalse(json.has("rootDirectory"));
    }

    private DocumentResponse createDocument() {

        return new DocumentResponse(
                1L,
                1L,
                "Dublin",
                LocalDate.of(2026, 12, 1),
                "https://www.dublin.ca.gov/agenda.pdf",
                DocumentType.AGENDA,
                ExtractionState.EXTRACTED
        );
    }

    private JsonNode serialize(Object value) {

        return jsonMapper.readTree(
                jsonMapper.writeValueAsString(value)
        );
    }
}