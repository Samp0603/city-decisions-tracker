package com.citytracker.service;

import com.citytracker.exception.FileTooLargeException;
import com.citytracker.exception.InvalidPdfException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PdfValidationServiceTest {

    private final PdfValidationService pdfValidationService =
            new PdfValidationService();

    @Test
    void shouldAcceptValidPdf() throws IOException {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "agenda.pdf",
                "application/pdf",
                createValidPdf()
        );

        assertDoesNotThrow(
                () -> pdfValidationService.validate(file)
        );
    }

    @Test
    void shouldRejectNullFile() {

        assertThrows(
                InvalidPdfException.class,
                () -> pdfValidationService.validate(null)
        );
    }

    @Test
    void shouldRejectEmptyFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.pdf",
                "application/pdf",
                new byte[0]
        );

        assertThrows(
                InvalidPdfException.class,
                () -> pdfValidationService.validate(file)
        );
    }

    @Test
    void shouldRejectNonPdfContent() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "fake.pdf",
                "application/pdf",
                "This is not a PDF document."
                        .getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(
                InvalidPdfException.class,
                () -> pdfValidationService.validate(file)
        );
    }

    @Test
    void shouldRejectOversizedFile() throws IOException {

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);

        when(file.getSize()).thenReturn(
                PdfValidationService.MAX_FILE_SIZE + 1
        );

        assertThrows(
                FileTooLargeException.class,
                () -> pdfValidationService.validate(file)
        );

        verify(file, never()).getBytes();
    }

    @Test
    void shouldRejectPasswordProtectedPdf() throws IOException {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "protected.pdf",
                "application/pdf",
                createEncryptedPdf()
        );

        assertThrows(
                InvalidPdfException.class,
                () -> pdfValidationService.validate(file)
        );
    }

    @Test
    void shouldRejectMalformedPdf() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malformed.pdf",
                "application/pdf",
                "%PDF-1.7\nInvalid PDF content"
                        .getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(
                InvalidPdfException.class,
                () -> pdfValidationService.validate(file)
        );
    }

    @Test
    void shouldHandleFileReadFailure() throws IOException {

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(1024L);

        when(file.getBytes()).thenThrow(
                new IOException("Unable to read file")
        );

        assertThrows(
                IllegalStateException.class,
                () -> pdfValidationService.validate(file)
        );
    }

    private byte[] createValidPdf() throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            document.addPage(new PDPage());

            document.save(outputStream);

            return outputStream.toByteArray();
        }
    }

    private byte[] createEncryptedPdf() throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            document.addPage(new PDPage());

            AccessPermission permission =
                    new AccessPermission();

            StandardProtectionPolicy policy =
                    new StandardProtectionPolicy(
                            "test-owner-password",
                            "test-user-password",
                            permission
                    );

            policy.setEncryptionKeyLength(128);

            document.protect(policy);

            document.save(outputStream);

            return outputStream.toByteArray();
        }
    }
}