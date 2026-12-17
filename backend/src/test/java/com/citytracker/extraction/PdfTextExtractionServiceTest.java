package com.citytracker.extraction;

import com.citytracker.enums.ExtractionState;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PdfTextExtractionServiceTest {

    @TempDir
    Path tempDirectory;

    private final PdfTextExtractionService extractionService =
            new PdfTextExtractionService();

    @Test
    void shouldExtractTextFromSinglePagePdf() throws IOException {

        Path pdfPath = createPdf(
                "single-page.pdf",
                "Dublin City Council Meeting Agenda"
        );

        PdfExtractionResult result =
                extractionService.extract(pdfPath);

        assertEquals(
                ExtractionState.EXTRACTED,
                result.extractionState()
        );

        assertEquals(1, result.pages().size());

        assertEquals(
                1,
                result.pages().getFirst().pageNumber()
        );

        assertEquals(
                "Dublin City Council Meeting Agenda",
                result.pages().getFirst().text()
        );
    }

    @Test
    void shouldExtractTextFromMultiplePages() throws IOException {

        Path pdfPath = createPdf(
                "multiple-pages.pdf",
                "Council Meeting Agenda",
                "Winter Storm Season Preparation",
                "Emergency Operations Plan"
        );

        PdfExtractionResult result =
                extractionService.extract(pdfPath);

        assertEquals(
                ExtractionState.EXTRACTED,
                result.extractionState()
        );

        assertEquals(3, result.pages().size());

        assertEquals(
                new ExtractedPdfPage(1, "Council Meeting Agenda"),
                result.pages().get(0)
        );

        assertEquals(
                new ExtractedPdfPage(
                        2,
                        "Winter Storm Season Preparation"
                ),
                result.pages().get(1)
        );

        assertEquals(
                new ExtractedPdfPage(3, "Emergency Operations Plan"),
                result.pages().get(2)
        );
    }

    @Test
    void shouldPreserveIntermediateBlankPage() throws IOException {

        Path pdfPath = createPdf(
                "blank-intermediate-page.pdf",
                "First Page",
                "",
                "Third Page"
        );

        PdfExtractionResult result =
                extractionService.extract(pdfPath);

        assertEquals(
                ExtractionState.EXTRACTED,
                result.extractionState()
        );

        assertEquals(3, result.pages().size());

        assertEquals(
                new ExtractedPdfPage(1, "First Page"),
                result.pages().get(0)
        );

        assertEquals(
                new ExtractedPdfPage(2, ""),
                result.pages().get(1)
        );

        assertEquals(
                new ExtractedPdfPage(3, "Third Page"),
                result.pages().get(2)
        );
    }

    @Test
    void shouldRequireManualEntryForBlankPdf() throws IOException {

        Path pdfPath = createPdf(
                "blank-document.pdf",
                "",
                ""
        );

        assertManualRequired(
                extractionService.extract(pdfPath)
        );
    }

    @Test
    void shouldRequireManualEntryForImageOnlyPdf()
            throws IOException {

        Path pdfPath = tempDirectory.resolve("image-only.pdf");

        BufferedImage image = new BufferedImage(
                400,
                100,
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = image.createGraphics();

        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, 400, 100);

            graphics.setColor(Color.BLACK);
            graphics.drawString(
                    "Scanned Council Meeting Document",
                    20,
                    50
            );
        } finally {
            graphics.dispose();
        }

        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage();
            document.addPage(page);

            PDImageXObject pdfImage =
                    LosslessFactory.createFromImage(
                            document,
                            image
                    );

            try (PDPageContentStream contentStream =
                         new PDPageContentStream(document, page)) {

                contentStream.drawImage(
                        pdfImage,
                        50,
                        600,
                        400,
                        100
                );
            }

            document.save(pdfPath.toFile());
        }

        assertManualRequired(
                extractionService.extract(pdfPath)
        );
    }

    @Test
    void shouldRequireManualEntryForMissingPdf() {

        Path pdfPath =
                tempDirectory.resolve("missing-document.pdf");

        assertManualRequired(
                extractionService.extract(pdfPath)
        );
    }

    @Test
    void shouldRequireManualEntryForCorruptedPdf()
            throws IOException {

        Path pdfPath =
                tempDirectory.resolve("corrupted-document.pdf");

        Files.writeString(
                pdfPath,
                "This is not a valid PDF document."
        );

        assertManualRequired(
                extractionService.extract(pdfPath)
        );
    }

    @Test
    void shouldRequireManualEntryForNullPath() {

        assertManualRequired(
                extractionService.extract(null)
        );
    }

    @Test
    void shouldRequireManualEntryForDirectory() {

        assertManualRequired(
                extractionService.extract(tempDirectory)
        );
    }

    @Test
    void shouldRequireManualEntryForEncryptedPdf()
            throws IOException {

        Path pdfPath =
                tempDirectory.resolve("encrypted-document.pdf");

        try (PDDocument document = new PDDocument()) {

            addPage(document, "Protected Council Document");

            AccessPermission accessPermission =
                    new AccessPermission();

            StandardProtectionPolicy protectionPolicy =
                    new StandardProtectionPolicy(
                            "test-owner-password",
                            "test-user-password",
                            accessPermission
                    );

            protectionPolicy.setEncryptionKeyLength(128);

            document.protect(protectionPolicy);

            document.save(pdfPath.toFile());
        }

        assertManualRequired(
                extractionService.extract(pdfPath)
        );
    }

    @Test
    void shouldPreserveOriginalPdfAfterSuccessfulExtraction()
            throws IOException {

        Path pdfPath = createPdf(
                "preserved-success.pdf",
                "Official Council Meeting Minutes"
        );

        byte[] originalContent =
                Files.readAllBytes(pdfPath);

        PdfExtractionResult result =
                extractionService.extract(pdfPath);

        assertEquals(
                ExtractionState.EXTRACTED,
                result.extractionState()
        );

        assertTrue(Files.exists(pdfPath));

        assertArrayEquals(
                originalContent,
                Files.readAllBytes(pdfPath)
        );
    }

    @Test
    void shouldPreserveOriginalPdfAfterUnsuccessfulExtraction()
            throws IOException {

        Path pdfPath = createPdf(
                "preserved-blank.pdf",
                ""
        );

        byte[] originalContent =
                Files.readAllBytes(pdfPath);

        PdfExtractionResult result =
                extractionService.extract(pdfPath);

        assertManualRequired(result);

        assertTrue(Files.exists(pdfPath));

        assertArrayEquals(
                originalContent,
                Files.readAllBytes(pdfPath)
        );
    }

    private void assertManualRequired(
            PdfExtractionResult result) {

        assertEquals(
                ExtractionState.MANUAL_REQUIRED,
                result.extractionState()
        );

        assertTrue(result.pages().isEmpty());
    }

    private Path createPdf(
            String fileName,
            String... pageTexts) throws IOException {

        Path pdfPath = tempDirectory.resolve(fileName);

        try (PDDocument document = new PDDocument()) {

            for (String pageText : pageTexts) {
                addPage(document, pageText);
            }

            document.save(pdfPath.toFile());
        }

        return pdfPath;
    }

    private void addPage(
            PDDocument document,
            String text) throws IOException {

        PDPage page = new PDPage();

        document.addPage(page);

        if (text == null || text.isBlank()) {
            return;
        }

        try (PDPageContentStream contentStream =
                     new PDPageContentStream(document, page)) {

            contentStream.beginText();

            contentStream.setFont(
                    new PDType1Font(
                            Standard14Fonts.FontName.HELVETICA
                    ),
                    12
            );

            contentStream.newLineAtOffset(50, 700);

            contentStream.showText(text);

            contentStream.endText();
        }
    }
}