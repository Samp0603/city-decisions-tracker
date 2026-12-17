package com.citytracker.exception;

import com.citytracker.dto.ApiErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void shouldReturn415WhenPdfIsInvalid() {

        InvalidPdfException exception =
                new InvalidPdfException("Invalid PDF content.");

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleInvalidPdf(exception);

        assertEquals(415, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();

        assertNotNull(body);
        assertFalse(body.success());
        assertEquals(415, body.status());
        assertEquals("INVALID_FILE_TYPE", body.code());
        assertEquals("Invalid PDF content.", body.message());
        assertNull(body.errors());
    }

    @Test
    void shouldReturn413WhenPdfExceedsFileSizeLimit() {

        FileTooLargeException exception =
                new FileTooLargeException("File is too large.");

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleFileTooLarge(exception);

        assertEquals(413, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();

        assertNotNull(body);
        assertFalse(body.success());
        assertEquals(413, body.status());
        assertEquals("FILE_TOO_LARGE", body.code());

        assertEquals(
                "PDF file must not exceed 25 MiB.",
                body.message()
        );

        assertNull(body.errors());
    }

    @Test
    void shouldReturn413WhenMultipartUploadExceedsLimit() {

        MaxUploadSizeExceededException exception =
                new MaxUploadSizeExceededException(
                        25L * 1024 * 1024
                );

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleMaxUploadSize(exception);

        assertEquals(413, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();

        assertNotNull(body);
        assertFalse(body.success());
        assertEquals(413, body.status());
        assertEquals("FILE_TOO_LARGE", body.code());

        assertEquals(
                "The upload exceeds the permitted size.",
                body.message()
        );

        assertNull(body.errors());
    }

    @Test
    void shouldReturn400WithFieldValidationErrors() {

        BindException exception =
                new BindException(new Object(), "documentUploadRequest");

        exception.addError(new FieldError(
                "documentUploadRequest",
                "city",
                "City is required."
        ));

        exception.addError(new FieldError(
                "documentUploadRequest",
                "meetingDate",
                "Meeting date is required."
        ));

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleValidation(exception);

        assertEquals(400, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();

        assertNotNull(body);
        assertFalse(body.success());
        assertEquals(400, body.status());
        assertEquals("VALIDATION_ERROR", body.code());

        assertEquals(
                "Please correct the required fields.",
                body.message()
        );

        assertNotNull(body.errors());
        assertEquals(2, body.errors().size());

        assertEquals(
                "City is required.",
                body.errors().get("city")
        );

        assertEquals(
                "Meeting date is required.",
                body.errors().get("meetingDate")
        );
    }

    @Test
    void shouldReturnGenericMessageForBindingFailure() {

        BindException exception =
                new BindException(new Object(), "documentUploadRequest");

        exception.addError(new FieldError(
                "documentUploadRequest",
                "meetingDate",
                "invalid-date",
                true,
                null,
                null,
                "Date conversion failed."
        ));

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleValidation(exception);

        assertEquals(400, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();

        assertNotNull(body);
        assertNotNull(body.errors());

        assertEquals(
                "Invalid value.",
                body.errors().get("meetingDate")
        );
    }

    @Test
    void shouldKeepFirstValidationErrorForEachField() {

        BindException exception =
                new BindException(new Object(), "documentUploadRequest");

        exception.addError(new FieldError(
                "documentUploadRequest",
                "city",
                "City is required."
        ));

        exception.addError(new FieldError(
                "documentUploadRequest",
                "city",
                "City must not exceed 100 characters."
        ));

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleValidation(exception);

        ApiErrorResponse body = response.getBody();

        assertNotNull(body);
        assertNotNull(body.errors());
        assertEquals(1, body.errors().size());

        assertEquals(
                "City is required.",
                body.errors().get("city")
        );
    }

    @Test
    void shouldReturn500WhenPdfStorageFails() {

        PdfStorageException exception =
                new PdfStorageException(
                        "Internal filesystem operation failed."
                );

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handlePdfStorage(exception);

        assertEquals(500, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();

        assertNotNull(body);
        assertFalse(body.success());
        assertEquals(500, body.status());
        assertEquals("INTERNAL_SERVER_ERROR", body.code());

        assertEquals(
                "Unable to complete the PDF storage operation.",
                body.message()
        );

        assertNull(body.errors());

        assertFalse(
                body.message().contains("filesystem")
        );
    }

    @Test
    void shouldReturn409ForConflictingMeetingIdentity() {
        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleMeetingIdentityConflict(
                        new MeetingIdentityConflictException(
                                "The supplied meeting identity values resolve to conflicting meetings."
                        ));

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals(409, response.getBody().status());
        assertEquals("MEETING_IDENTITY_CONFLICT", response.getBody().code());
    }
}
