package com.citytracker.integration;

import com.citytracker.config.PdfStorageProperties;
import com.citytracker.enums.ExtractionState;
import com.citytracker.exception.InvalidPdfException;
import com.citytracker.extraction.ExtractedPdfPage;
import com.citytracker.extraction.PdfExtractionResult;
import com.citytracker.extraction.PdfTextExtractionService;
import com.citytracker.service.PdfValidationService;
import com.citytracker.storage.PdfStorageService;
import com.citytracker.storage.StoredPdfResult;
import com.citytracker.util.FileHashUtil;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PdfProcessingIntegrationTest {

    @TempDir
    Path tempDirectory;

    private Path storageRoot;

    private PdfStorageService storageService;

    private PdfTextExtractionService extractionService;

    @BeforeEach
    void setUp() {

        storageRoot = tempDirectory.resolve("storage");

        PdfStorageProperties storageProperties =
                new PdfStorageProperties();

        storageProperties.setRootDirectory(storageRoot);

        storageService = new PdfStorageService(
                storageProperties,
                new PdfValidationService()
        );

        extractionService =
                new PdfTextExtractionService();
    }

    @Test
    void shouldStoreRetrieveAndExtractValidPdf()
            throws IOException {

        byte[] pdfContent = createPdf(
                "Dublin City Council Meeting Agenda"
        );

        MockMultipartFile uploadedFile = createUpload(
                "council-agenda.pdf",
                pdfContent
        );

        StoredPdfResult storedResult =
                storageService.store(uploadedFile);

        assertFalse(storedResult.reused());

        assertEquals(
                FileHashUtil.calculateSha256(uploadedFile),
                storedResult.fileHash()
        );

        assertEquals(
                pdfContent.length,
                storedResult.fileSizeBytes()
        );

        Path storedPath = storageService.retrieve(
                storedResult.storageKey()
        );

        assertTrue(Files.isRegularFile(storedPath));

        assertArrayEquals(
                pdfContent,
                Files.readAllBytes(storedPath)
        );

        PdfExtractionResult extractionResult =
                extractionService.extract(storedPath);

        assertEquals(
                ExtractionState.EXTRACTED,
                extractionResult.extractionState()
        );

        assertEquals(1, extractionResult.pages().size());

        assertEquals(
                new ExtractedPdfPage(
                        1,
                        "Dublin City Council Meeting Agenda"
                ),
                extractionResult.pages().getFirst()
        );

        assertArrayEquals(
                pdfContent,
                Files.readAllBytes(storedPath)
        );
    }

    @Test
    void shouldPreservePageNumbersAcrossStorageAndExtraction()
            throws IOException {

        byte[] pdfContent = createPdf(
                "Council Meeting Agenda",
                "",
                "Winter Storm Season Preparation"
        );

        StoredPdfResult storedResult =
                storageService.store(
                        createUpload(
                                "multipage-agenda.pdf",
                                pdfContent
                        )
                );

        Path storedPath = storageService.retrieve(
                storedResult.storageKey()
        );

        PdfExtractionResult extractionResult =
                extractionService.extract(storedPath);

        assertEquals(
                ExtractionState.EXTRACTED,
                extractionResult.extractionState()
        );

        assertEquals(3, extractionResult.pages().size());

        assertEquals(
                new ExtractedPdfPage(
                        1,
                        "Council Meeting Agenda"
                ),
                extractionResult.pages().get(0)
        );

        assertEquals(
                new ExtractedPdfPage(2, ""),
                extractionResult.pages().get(1)
        );

        assertEquals(
                new ExtractedPdfPage(
                        3,
                        "Winter Storm Season Preparation"
                ),
                extractionResult.pages().get(2)
        );

        assertArrayEquals(
                pdfContent,
                Files.readAllBytes(storedPath)
        );
    }

    @Test
    void shouldRetainStoredPdfWhenManualExtractionIsRequired()
            throws IOException {

        byte[] pdfContent = createPdf("", "");

        StoredPdfResult storedResult =
                storageService.store(
                        createUpload(
                                "blank-council-document.pdf",
                                pdfContent
                        )
                );

        Path storedPath = storageService.retrieve(
                storedResult.storageKey()
        );

        PdfExtractionResult extractionResult =
                extractionService.extract(storedPath);

        assertEquals(
                ExtractionState.MANUAL_REQUIRED,
                extractionResult.extractionState()
        );

        assertTrue(extractionResult.pages().isEmpty());

        assertTrue(Files.exists(storedPath));

        assertArrayEquals(
                pdfContent,
                Files.readAllBytes(storedPath)
        );

        assertEquals(
                storedPath,
                storageService.retrieve(
                        storedResult.storageKey()
                )
        );
    }

    @Test
    void shouldReuseIdenticalPdfAndReturnConsistentExtraction()
            throws IOException {

        byte[] pdfContent = createPdf(
                "Emergency Operations Plan"
        );

        StoredPdfResult firstResult =
                storageService.store(
                        createUpload(
                                "original-document.pdf",
                                pdfContent
                        )
                );

        StoredPdfResult secondResult =
                storageService.store(
                        createUpload(
                                "duplicate-document.pdf",
                                pdfContent
                        )
                );

        assertFalse(firstResult.reused());

        assertTrue(secondResult.reused());

        assertEquals(
                firstResult.fileHash(),
                secondResult.fileHash()
        );

        assertEquals(
                firstResult.storageKey(),
                secondResult.storageKey()
        );

        Path firstPath = storageService.retrieve(
                firstResult.storageKey()
        );

        Path secondPath = storageService.retrieve(
                secondResult.storageKey()
        );

        assertEquals(firstPath, secondPath);

        PdfExtractionResult firstExtraction =
                extractionService.extract(firstPath);

        PdfExtractionResult secondExtraction =
                extractionService.extract(secondPath);

        assertEquals(
                ExtractionState.EXTRACTED,
                firstExtraction.extractionState()
        );

        assertEquals(
                firstExtraction,
                secondExtraction
        );

        assertEquals(
                "Emergency Operations Plan",
                firstExtraction.pages().getFirst().text()
        );

        assertEquals(1L, countStoredPdfFiles());
    }

    @Test
    void shouldProcessDifferentPdfDocumentsIndependently()
            throws IOException {

        byte[] agendaContent = createPdf(
                "Winter Storm Season Preparation"
        );

        byte[] minutesContent = createPdf(
                "Emergency Operations Plan"
        );

        StoredPdfResult agendaResult =
                storageService.store(
                        createUpload(
                                "council-agenda.pdf",
                                agendaContent
                        )
                );

        StoredPdfResult minutesResult =
                storageService.store(
                        createUpload(
                                "council-minutes.pdf",
                                minutesContent
                        )
                );

        assertFalse(agendaResult.reused());

        assertFalse(minutesResult.reused());

        assertNotEquals(
                agendaResult.fileHash(),
                minutesResult.fileHash()
        );

        assertNotEquals(
                agendaResult.storageKey(),
                minutesResult.storageKey()
        );

        PdfExtractionResult agendaExtraction =
                extractionService.extract(
                        storageService.retrieve(
                                agendaResult.storageKey()
                        )
                );

        PdfExtractionResult minutesExtraction =
                extractionService.extract(
                        storageService.retrieve(
                                minutesResult.storageKey()
                        )
                );

        assertEquals(
                ExtractionState.EXTRACTED,
                agendaExtraction.extractionState()
        );

        assertEquals(
                ExtractionState.EXTRACTED,
                minutesExtraction.extractionState()
        );

        assertEquals(
                "Winter Storm Season Preparation",
                agendaExtraction.pages().getFirst().text()
        );

        assertEquals(
                "Emergency Operations Plan",
                minutesExtraction.pages().getFirst().text()
        );

        assertEquals(2L, countStoredPdfFiles());
    }

    @Test
    void shouldRejectInvalidPdfBeforePhysicalStorage()
            throws IOException {

        MockMultipartFile invalidFile =
                new MockMultipartFile(
                        "file",
                        "invalid-document.pdf",
                        "application/pdf",
                        "This is not a valid PDF.".getBytes(
                                java.nio.charset.StandardCharsets.UTF_8
                        )
                );

        assertThrows(
                InvalidPdfException.class,
                () -> storageService.store(invalidFile)
        );

        assertEquals(0L, countStoredPdfFiles());

        assertFalse(Files.exists(storageRoot));
    }

    private MockMultipartFile createUpload(
            String fileName,
            byte[] content) {

        return new MockMultipartFile(
                "file",
                fileName,
                "application/pdf",
                content
        );
    }

    private long countStoredPdfFiles()
            throws IOException {

        if (!Files.exists(storageRoot)) {
            return 0L;
        }

        try (var paths = Files.walk(storageRoot)) {

            return paths
                    .filter(Files::isRegularFile)
                    .filter(path ->
                            path.getFileName()
                                    .toString()
                                    .endsWith(".pdf")
                    )
                    .count();
        }
    }

    private byte[] createPdf(String... pageTexts)
            throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            for (String pageText : pageTexts) {

                PDPage page = new PDPage();

                document.addPage(page);

                if (pageText == null || pageText.isBlank()) {
                    continue;
                }

                try (PDPageContentStream contentStream =
                             new PDPageContentStream(
                                     document,
                                     page
                             )) {

                    contentStream.beginText();

                    contentStream.setFont(
                            new PDType1Font(
                                    Standard14Fonts.FontName.HELVETICA
                            ),
                            12
                    );

                    contentStream.newLineAtOffset(50, 700);

                    contentStream.showText(pageText);

                    contentStream.endText();
                }
            }

            document.save(outputStream);

            return outputStream.toByteArray();
        }
    }
}