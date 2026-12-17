package com.citytracker.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentUploadRequestTest {

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    @BeforeAll
    static void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {

        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    void shouldAcceptValidUploadRequest() {

        DocumentUploadRequest request = createValidRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectMissingCity(String city) {

        DocumentUploadRequest request = createValidRequest();

        request.setCity(city);

        assertViolation(
                request,
                "city",
                "City is required."
        );
    }

    @Test
    void shouldRejectCityExceedingMaximumLength() {

        DocumentUploadRequest request = createValidRequest();

        request.setCity("A".repeat(101));

        assertViolation(
                request,
                "city",
                "City must not exceed 100 characters."
        );
    }

    @Test
    void shouldAcceptCityAtMaximumLength() {

        DocumentUploadRequest request = createValidRequest();

        request.setCity("A".repeat(100));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectMissingMeetingDate() {

        DocumentUploadRequest request = createValidRequest();

        request.setMeetingDate(null);

        assertViolation(
                request,
                "meetingDate",
                "Meeting date is required."
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectMissingOfficialUrl(String url) {

        DocumentUploadRequest request = createValidRequest();

        request.setOfficialUrl(url);

        assertViolation(
                request,
                "officialUrl",
                "Official URL is required."
        );
    }

    @Test
    void shouldRejectOfficialUrlExceedingMaximumLength() {

        DocumentUploadRequest request = createValidRequest();

        String prefix = "https://example.com/";

        request.setOfficialUrl(
                prefix + "a".repeat(2049 - prefix.length())
        );

        assertViolation(
                request,
                "officialUrl",
                "Official URL must not exceed 2048 characters."
        );
    }

    @Test
    void shouldAcceptOfficialUrlAtMaximumLength() {

        DocumentUploadRequest request = createValidRequest();

        String prefix = "https://example.com/";

        request.setOfficialUrl(
                prefix + "a".repeat(2048 - prefix.length())
        );

        assertTrue(validator.validate(request).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ftp://example.com/agenda.pdf",
            "javascript:alert(1)",
            "example.com/agenda.pdf",
            "https://"
    })
    void shouldRejectInvalidOfficialUrl(String url) {

        DocumentUploadRequest request = createValidRequest();

        request.setOfficialUrl(url);

        assertViolation(
                request,
                "officialUrl",
                "Official URL must be a valid HTTP or HTTPS URL."
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectMissingDocumentType(String documentType) {

        DocumentUploadRequest request = createValidRequest();

        request.setDocumentType(documentType);

        assertViolation(
                request,
                "documentType",
                "Document type is required."
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "AGENDA",
            "report",
            "unknown"
    })
    void shouldRejectInvalidDocumentType(String documentType) {

        DocumentUploadRequest request = createValidRequest();

        request.setDocumentType(documentType);

        assertViolation(
                request,
                "documentType",
                "Document type must be an accepted value."
        );
    }

    @Test
    void shouldRejectMissingPdfFile() {

        DocumentUploadRequest request = createValidRequest();

        request.setFile(null);

        assertViolation(
                request,
                "file",
                "PDF file is required."
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectMissingMeetingIdentityWhenStableIdIsBlank(
            String stableSourceId) {

        DocumentUploadRequest request = createValidRequest();

        request.setStableSourceId(stableSourceId);

        assertViolation(
                request,
                "meetingIdentityProvided",
                "A stable source ID or meeting source URL is required."
        );
    }

    @Test
    void shouldAcceptMeetingSourceUrlAsFallbackIdentity() {
        DocumentUploadRequest request = createValidRequest();
        request.setStableSourceId(null);
        request.setMeetingSourceUrl("https://example.com/meetings/42");

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectInvalidMeetingSourceUrl() {
        DocumentUploadRequest request = createValidRequest();
        request.setMeetingSourceUrl("https://user:pass@example.com/meeting");

        assertViolation(
                request,
                "meetingSourceUrl",
                "Meeting source URL must be a valid HTTP or HTTPS URL."
        );
    }

    @Test
    void shouldReportAllMissingRequiredFields() {

        DocumentUploadRequest request =
                new DocumentUploadRequest();

        Set<ConstraintViolation<DocumentUploadRequest>>
                violations = validator.validate(request);

        assertEquals(6, violations.size());

        assertViolation(request, "city", "City is required.");

        assertViolation(
                request,
                "meetingDate",
                "Meeting date is required."
        );

        assertViolation(
                request,
                "officialUrl",
                "Official URL is required."
        );

        assertViolation(
                request,
                "documentType",
                "Document type is required."
        );

        assertViolation(
                request,
                "file",
                "PDF file is required."
        );

        assertViolation(
                request,
                "meetingIdentityProvided",
                "A stable source ID or meeting source URL is required."
        );
    }

    private DocumentUploadRequest createValidRequest() {

        DocumentUploadRequest request =
                new DocumentUploadRequest();

        request.setCity("Dublin");

        request.setMeetingDate(
                LocalDate.of(2026, 12, 1)
        );

        request.setOfficialUrl(
                "https://www.dublin.ca.gov/agenda.pdf"
        );

        request.setDocumentType("agenda");

        request.setStableSourceId("DUB-CC-2026-12-01");

        request.setFile(
                new MockMultipartFile(
                        "file",
                        "agenda.pdf",
                        "application/pdf",
                        new byte[]{1, 2, 3}
                )
        );

        return request;
    }

    private void assertViolation(
            DocumentUploadRequest request,
            String field,
            String expectedMessage) {

        Set<ConstraintViolation<DocumentUploadRequest>>
                violations = validator.validate(request);

        assertTrue(
                violations.stream().anyMatch(
                        violation ->
                                violation.getPropertyPath()
                                        .toString().equals(field)
                                        && violation.getMessage()
                                        .equals(expectedMessage)
                ),
                () -> "Expected validation error for field: "
                        + field
                        + ". Actual violations: "
                        + violations
        );
    }
}
