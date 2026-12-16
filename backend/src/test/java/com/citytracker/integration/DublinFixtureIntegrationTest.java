package com.citytracker.integration;

import com.citytracker.config.PdfStorageProperties;
import com.citytracker.enums.ExtractionState;
import com.citytracker.extraction.PdfExtractionResult;
import com.citytracker.extraction.PdfTextExtractionService;
import com.citytracker.service.PdfValidationService;
import com.citytracker.storage.PdfStorageService;
import com.citytracker.storage.StoredPdfResult;
import com.citytracker.util.FileHashUtil;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(
        named = "CITY_TRACKER_FIXTURE_DIR",
        matches = ".+"
)
class DublinFixtureIntegrationTest {

    private static final String AGENDA_FILE =
            "dublin-council-2026-12-01-agenda.pdf";

    private static final String MINUTES_FILE =
            "dublin-council-2026-11-17-minutes.pdf";

    private static final String AGENDA_HASH =
            "54ebb9a54a3a2a5f3884cfe6f875cf6bbf6ca46569dbced10fd9c8408090456a";

    private static final String MINUTES_HASH =
            "358175f6ef47df5922da40a46226f1af5b3d2fdab0c5a4806a8fabb3204d6e69";

    @TempDir
    Path tempDirectory;

    private Path fixtureDirectory;

    private Path storageRoot;

    private PdfStorageService storageService;

    private PdfTextExtractionService extractionService;

    @BeforeEach
    void setUp() {

        fixtureDirectory = Path.of(
                System.getenv("CITY_TRACKER_FIXTURE_DIR")
        );

        assertTrue(
                Files.isDirectory(fixtureDirectory),
                "Dublin fixture directory does not exist."
        );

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
    void shouldProcessOfficialDublinAgenda()
            throws IOException {

        MockMultipartFile uploadedFile =
                loadFixture(AGENDA_FILE);

        assertEquals(
                103177L,
                uploadedFile.getSize()
        );

        assertEquals(
                AGENDA_HASH,
                FileHashUtil.calculateSha256(uploadedFile)
        );

        StoredPdfResult storedResult =
                storageService.store(uploadedFile);

        assertFalse(storedResult.reused());

        assertEquals(
                AGENDA_HASH,
                storedResult.fileHash()
        );

        assertEquals(
                103177L,
                storedResult.fileSizeBytes()
        );

        assertEquals(
                "pdfs/54/" + AGENDA_HASH + ".pdf",
                storedResult.storageKey()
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

        assertEquals(
                7,
                extractionResult.pages().size()
        );

        assertSequentialPages(extractionResult);

        assertPageContains(
                extractionResult,
                5,
                "Winter Storm Season Preparation"
        );

        assertArrayEquals(
                uploadedFile.getBytes(),
                Files.readAllBytes(storedPath)
        );

        System.out.println(
                "Dublin agenda verified: 7 pages extracted."
        );
    }

    @Test
    void shouldProcessOfficialDublinMinutes()
            throws IOException {

        MockMultipartFile uploadedFile =
                loadFixture(MINUTES_FILE);

        assertEquals(
                188955L,
                uploadedFile.getSize()
        );

        assertEquals(
                MINUTES_HASH,
                FileHashUtil.calculateSha256(uploadedFile)
        );

        StoredPdfResult storedResult =
                storageService.store(uploadedFile);

        assertFalse(storedResult.reused());

        assertEquals(
                MINUTES_HASH,
                storedResult.fileHash()
        );

        assertEquals(
                188955L,
                storedResult.fileSizeBytes()
        );

        assertEquals(
                "pdfs/35/" + MINUTES_HASH + ".pdf",
                storedResult.storageKey()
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

        assertEquals(
                4,
                extractionResult.pages().size()
        );

        assertSequentialPages(extractionResult);

        assertPageContains(
                extractionResult,
                2,
                "Emergency Operations Plan"
        );

        assertPageContains(
                extractionResult,
                3,
                "Zoning Regulations for Data Centers"
        );

        assertArrayEquals(
                uploadedFile.getBytes(),
                Files.readAllBytes(storedPath)
        );

        System.out.println(
                "Dublin minutes verified: 4 pages extracted."
        );
    }

    @Test
    void shouldReuseIdenticalOfficialDublinPdf()
            throws IOException {

        MockMultipartFile originalFile =
                loadFixture(AGENDA_FILE);

        MockMultipartFile duplicateFile =
                new MockMultipartFile(
                        "file",
                        "duplicate-dublin-agenda.pdf",
                        "application/pdf",
                        originalFile.getBytes()
                );

        StoredPdfResult firstResult =
                storageService.store(originalFile);

        StoredPdfResult secondResult =
                storageService.store(duplicateFile);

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
                1L,
                countStoredPdfFiles()
        );

        assertArrayEquals(
                originalFile.getBytes(),
                Files.readAllBytes(firstPath)
        );

        System.out.println(
                "Official duplicate PDF successfully reused."
        );
    }

    @Test
    void shouldStoreBothOfficialDocumentsIndependently()
            throws IOException {

        StoredPdfResult agendaResult =
                storageService.store(
                        loadFixture(AGENDA_FILE)
                );

        StoredPdfResult minutesResult =
                storageService.store(
                        loadFixture(MINUTES_FILE)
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
                7,
                agendaExtraction.pages().size()
        );

        assertEquals(
                4,
                minutesExtraction.pages().size()
        );

        assertEquals(
                2L,
                countStoredPdfFiles()
        );

        System.out.println(
                "Both official PDFs stored independently."
        );
    }

    private MockMultipartFile loadFixture(
            String fileName)
            throws IOException {

        Path fixturePath =
                fixtureDirectory.resolve(fileName);

        assertTrue(
                Files.isRegularFile(fixturePath),
                "Fixture PDF does not exist: " + fileName
        );

        return new MockMultipartFile(
                "file",
                fileName,
                "application/pdf",
                Files.readAllBytes(fixturePath)
        );
    }

    private void assertSequentialPages(
            PdfExtractionResult result) {

        for (int i = 0;
             i < result.pages().size();
             i++) {

            assertEquals(
                    i + 1,
                    result.pages().get(i).pageNumber()
            );
        }
    }

    private void assertPageContains(
            PdfExtractionResult result,
            int pageNumber,
            String expectedText) {

        assertTrue(
                pageNumber > 0
                        && pageNumber <= result.pages().size(),
                "Expected page does not exist."
        );

        String actualText = normalizeText(
                result.pages()
                        .get(pageNumber - 1)
                        .text()
        );

        String normalizedExpected =
                normalizeText(expectedText);

        assertTrue(
                actualText.contains(normalizedExpected),
                "Expected text not found on page "
                        + pageNumber
                        + ": "
                        + expectedText
        );
    }

    private String normalizeText(String text) {

        return text
                .replaceAll("[\\s\\p{Z}]+", " ")
                .strip()
                .toLowerCase(Locale.ROOT);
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
}