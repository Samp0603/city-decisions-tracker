package com.citytracker.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpUrlValidatorTest {

    private final HttpUrlValidator validator =
            new HttpUrlValidator();

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.dublin.ca.gov",
            "http://example.com/agenda.pdf",
            "https://example.com/file?id=123",
            "https://example.com:8443/agenda.pdf",
            "https://example.com/agenda.pdf#page=5",
            "HTTPS://example.com",
            " https://example.com "
    })
    void shouldAcceptValidHttpUrls(String url) {

        assertTrue(validator.isValid(url, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ftp://example.com/file.pdf",
            "javascript:alert(1)",
            "file:///document.pdf",
            "https://",
            "example.com/agenda.pdf",
            "https://user:password@example.com",
            "https://example.com:0",
            "https://example.com:65536",
            "https://invalid host.com",
            "/agenda.pdf",
            "https://example.com/%ZZ",
            "https:///agenda.pdf"
    })
    void shouldRejectInvalidHttpUrls(String url) {

        assertFalse(validator.isValid(url, null));
    }

    @Test
    void shouldAcceptNullForOptionalField() {

        assertTrue(validator.isValid(null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    void shouldAcceptBlankForOptionalField(String url) {

        assertTrue(validator.isValid(url, null));
    }
}