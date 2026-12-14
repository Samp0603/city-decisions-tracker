package com.citytracker.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FileHashUtilTest {

    @Test
    void shouldGenerateCorrectSha256Hash() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "abc".getBytes(StandardCharsets.UTF_8)
        );

        String expectedHash =
                "ba7816bf8f01cfea414140de5dae2223" +
                        "b00361a396177a9cb410ff61f20015ad";

        String actualHash =
                FileHashUtil.calculateSha256(file);

        assertEquals(expectedHash, actualHash);

        assertEquals(64, actualHash.length());

        assertTrue(actualHash.matches("[0-9a-f]{64}"));
    }

    @Test
    void shouldGenerateSameHashForIdenticalContent() {

        byte[] content = "Dublin council agenda"
                .getBytes(StandardCharsets.UTF_8);

        MockMultipartFile firstFile = new MockMultipartFile(
                "file",
                "agenda.pdf",
                "application/pdf",
                content
        );

        MockMultipartFile secondFile = new MockMultipartFile(
                "file",
                "agenda-copy.pdf",
                "application/pdf",
                content
        );

        String firstHash =
                FileHashUtil.calculateSha256(firstFile);

        String secondHash =
                FileHashUtil.calculateSha256(secondFile);

        assertEquals(firstHash, secondHash);
    }

    @Test
    void shouldGenerateDifferentHashesForDifferentContent() {

        MockMultipartFile firstFile = new MockMultipartFile(
                "file",
                "agenda.pdf",
                "application/pdf",
                "First document"
                        .getBytes(StandardCharsets.UTF_8)
        );

        MockMultipartFile secondFile = new MockMultipartFile(
                "file",
                "agenda.pdf",
                "application/pdf",
                "Second document"
                        .getBytes(StandardCharsets.UTF_8)
        );

        String firstHash =
                FileHashUtil.calculateSha256(firstFile);

        String secondHash =
                FileHashUtil.calculateSha256(secondFile);

        assertNotEquals(firstHash, secondHash);
    }

    @Test
    void shouldHandleFileReadFailure() throws IOException {

        MultipartFile file = mock(MultipartFile.class);

        when(file.getInputStream()).thenThrow(
                new IOException("Unable to read file")
        );

        assertThrows(
                IllegalStateException.class,
                () -> FileHashUtil.calculateSha256(file)
        );
    }
}