package com.citytracker.storage;

import com.citytracker.config.PdfStorageProperties;
import com.citytracker.exception.InvalidPdfException;
import com.citytracker.exception.PdfStorageException;
import com.citytracker.service.PdfValidationService;
import com.citytracker.util.FileHashUtil;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PdfStorageServiceTest {

    @TempDir
    Path temporaryDirectory;

    private PdfStorageService pdfStorageService;

    @BeforeEach
    void setUp() {

        PdfStorageProperties properties =
                new PdfStorageProperties();

        properties.setRootDirectory(temporaryDirectory);

        pdfStorageService = new PdfStorageService(
                properties,
                new PdfValidationService()
        );
    }

    @Test
    void shouldStoreValidPdfSuccessfully() throws IOException {

        MockMultipartFile file =
                createPdfFile("agenda.pdf", 1);

        StoredPdfResult result =
                pdfStorageService.store(file);

        String expectedHash =
                FileHashUtil.calculateSha256(file);

        String expectedStorageKey =
                "pdfs/"
                        + expectedHash.substring(0, 2)
                        + "/"
                        + expectedHash
                        + ".pdf";

        assertEquals(expectedHash, result.fileHash());

        assertEquals(
                expectedStorageKey,
                result.storageKey()
        );

        assertEquals(
                file.getSize(),
                result.fileSizeBytes()
        );

        assertFalse(result.reused());

        Path storedFile = temporaryDirectory.resolve(
                result.storageKey()
        );

        assertTrue(Files.exists(storedFile));

        assertArrayEquals(
                file.getBytes(),
                Files.readAllBytes(storedFile)
        );
    }

    @Test
    void shouldReuseIdenticalPdfContent() throws IOException {

        MockMultipartFile firstFile =
                createPdfFile("agenda.pdf", 1);

        MockMultipartFile secondFile =
                new MockMultipartFile(
                        "file",
                        "another-agenda.pdf",
                        "application/pdf",
                        firstFile.getBytes()
                );

        StoredPdfResult firstResult =
                pdfStorageService.store(firstFile);

        StoredPdfResult secondResult =
                pdfStorageService.store(secondFile);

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

        assertEquals(1L, countStoredPdfFiles());
    }

    @Test
    void shouldStoreDifferentPdfsSeparately() throws IOException {

        MockMultipartFile firstFile =
                createPdfFile("agenda.pdf", 1);

        MockMultipartFile secondFile =
                createPdfFile("minutes.pdf", 2);

        StoredPdfResult firstResult =
                pdfStorageService.store(firstFile);

        StoredPdfResult secondResult =
                pdfStorageService.store(secondFile);

        assertFalse(firstResult.reused());
        assertFalse(secondResult.reused());

        assertNotEquals(
                firstResult.fileHash(),
                secondResult.fileHash()
        );

        assertNotEquals(
                firstResult.storageKey(),
                secondResult.storageKey()
        );

        assertEquals(2L, countStoredPdfFiles());
    }

    @Test
    void shouldRetrieveStoredPdf() throws IOException {

        MockMultipartFile file =
                createPdfFile("agenda.pdf", 1);

        StoredPdfResult result =
                pdfStorageService.store(file);

        Path retrievedFile =
                pdfStorageService.retrieve(
                        result.storageKey()
                );

        assertTrue(Files.isRegularFile(retrievedFile));

        assertArrayEquals(
                file.getBytes(),
                Files.readAllBytes(retrievedFile)
        );
    }

    @Test
    void shouldRejectInvalidStorageKeys() {

        List<String> invalidKeys = List.of(
                "",
                "../agenda.pdf",
                "../../secret.pdf",
                "/etc/passwd",
                "C:/Windows/example.pdf",
                "pdfs/invalid.pdf"
        );

        for (String storageKey : invalidKeys) {

            assertThrows(
                    PdfStorageException.class,
                    () -> pdfStorageService.retrieve(storageKey)
            );
        }

        assertThrows(
                PdfStorageException.class,
                () -> pdfStorageService.retrieve(null)
        );
    }

    @Test
    void shouldRejectMismatchedHashPrefix() {

        String fileHash = "a".repeat(64);

        String invalidStorageKey =
                "pdfs/bb/" + fileHash + ".pdf";

        assertThrows(
                PdfStorageException.class,
                () -> pdfStorageService.retrieve(
                        invalidStorageKey
                )
        );
    }

    @Test
    void shouldRejectMissingStoredPdf() {

        String fileHash = "a".repeat(64);

        String storageKey =
                "pdfs/aa/" + fileHash + ".pdf";

        assertThrows(
                PdfStorageException.class,
                () -> pdfStorageService.retrieve(storageKey)
        );
    }

    @Test
    void shouldNotStoreInvalidPdf() throws IOException {

        MockMultipartFile invalidFile =
                new MockMultipartFile(
                        "file",
                        "invalid.pdf",
                        "application/pdf",
                        "Not a real PDF".getBytes(
                                java.nio.charset.StandardCharsets.UTF_8
                        )
                );

        assertThrows(
                InvalidPdfException.class,
                () -> pdfStorageService.store(invalidFile)
        );

        assertEquals(0L, countStoredPdfFiles());
    }

    @Test
    void shouldNotLeaveTemporaryFilesAfterStorage()
            throws IOException {

        MockMultipartFile file =
                createPdfFile("agenda.pdf", 1);

        pdfStorageService.store(file);
        pdfStorageService.store(file);

        assertEquals(0L, countTemporaryFiles());
    }

    @Test
    void shouldRejectInconsistentExistingFile()
            throws IOException {

        MockMultipartFile file =
                createPdfFile("agenda.pdf", 1);

        StoredPdfResult result =
                pdfStorageService.store(file);

        Path storedFile =
                pdfStorageService.retrieve(
                        result.storageKey()
                );

        Files.write(storedFile, new byte[]{1, 2, 3});

        assertThrows(
                PdfStorageException.class,
                () -> pdfStorageService.store(file)
        );
    }

    @Test
    void shouldRejectSameSizeCorruptionOfExistingPdf() throws IOException {
        MockMultipartFile file = createPdfFile("same-size.pdf", 1);
        StoredPdfResult result = pdfStorageService.store(file);
        Path target = temporaryDirectory.resolve(result.storageKey());
        byte[] changed = file.getBytes().clone();
        changed[changed.length / 2] ^= 0x01;
        Files.write(target, changed);
        assertEquals(file.getSize(), Files.size(target));
        assertThrows(PdfStorageException.class, () -> pdfStorageService.store(file));
    }

    @Test
    void shouldHandleConcurrentIdenticalUploads()
            throws Exception {

        MockMultipartFile file =
                createPdfFile("agenda.pdf", 1);

        ExecutorService executor =
                Executors.newFixedThreadPool(4);

        try {

            Callable<StoredPdfResult> uploadTask =
                    () -> pdfStorageService.store(file);

            List<Future<StoredPdfResult>> futures =
                    executor.invokeAll(
                            List.of(
                                    uploadTask,
                                    uploadTask,
                                    uploadTask,
                                    uploadTask
                            ),
                            10,
                            TimeUnit.SECONDS
                    );

            int newlyStored = 0;
            int reused = 0;

            for (Future<StoredPdfResult> future : futures) {

                StoredPdfResult result = future.get();

                if (result.reused()) {
                    reused++;
                } else {
                    newlyStored++;
                }
            }

            assertEquals(1, newlyStored);
            assertEquals(3, reused);

            assertEquals(1L, countStoredPdfFiles());
            assertEquals(0L, countTemporaryFiles());

        } finally {

            executor.shutdownNow();
        }
    }

    @Test
    void shouldHandleStorageDirectoryFailure()
            throws IOException {

        Path invalidRoot =
                temporaryDirectory.resolve("invalid-root");

        Files.writeString(invalidRoot, "Not a directory");

        PdfStorageProperties properties =
                new PdfStorageProperties();

        properties.setRootDirectory(invalidRoot);

        PdfStorageService invalidStorageService =
                new PdfStorageService(
                        properties,
                        new PdfValidationService()
                );

        MockMultipartFile file =
                createPdfFile("agenda.pdf", 1);

        assertThrows(
                PdfStorageException.class,
                () -> invalidStorageService.store(file)
        );
    }

    private MockMultipartFile createPdfFile(
            String fileName,
            int pageCount) throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            for (int i = 0; i < pageCount; i++) {
                document.addPage(new PDPage());
            }

            document.save(outputStream);

            return new MockMultipartFile(
                    "file",
                    fileName,
                    "application/pdf",
                    outputStream.toByteArray()
            );
        }
    }

    private long countStoredPdfFiles() throws IOException {

        try (Stream<Path> paths =
                     Files.walk(temporaryDirectory)) {

            return paths
                    .filter(Files::isRegularFile)
                    .filter(path ->
                            path.toString().endsWith(".pdf"))
                    .count();
        }
    }

    private long countTemporaryFiles() throws IOException {

        try (Stream<Path> paths =
                     Files.walk(temporaryDirectory)) {

            return paths
                    .filter(Files::isRegularFile)
                    .filter(path ->
                            path.toString().endsWith(".tmp"))
                    .count();
        }
    }
}
