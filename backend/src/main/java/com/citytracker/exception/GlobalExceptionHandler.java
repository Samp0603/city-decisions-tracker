package com.citytracker.exception;

import com.citytracker.dto.ApiErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidPdfException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidPdf(
            InvalidPdfException exception) {

        return buildResponse(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "INVALID_FILE_TYPE",
                exception.getMessage(),
                null
        );
    }

    @ExceptionHandler(FileTooLargeException.class)
    public ResponseEntity<ApiErrorResponse> handleFileTooLarge(
            FileTooLargeException exception) {

        return buildResponse(
                HttpStatus.valueOf(413),
                "FILE_TOO_LARGE",
                "PDF file must not exceed 25 MiB.",
                null
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException exception) {

        return buildResponse(
                HttpStatus.valueOf(413),
                "FILE_TOO_LARGE",
                "The upload exceeds the permitted size.",
                null
        );
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            BindException exception) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.putIfAbsent(
                        error.getField(),
                        error.isBindingFailure()
                                ? "Invalid value."
                                : error.getDefaultMessage()
                ));

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Please correct the required fields.",
                errors
        );
    }

    @ExceptionHandler(PdfStorageException.class)
    public ResponseEntity<ApiErrorResponse> handlePdfStorage(
            PdfStorageException exception) {

        System.getLogger(GlobalExceptionHandler.class.getName())
                .log(
                        System.Logger.Level.ERROR,
                        "PDF storage operation failed.",
                        exception
                );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "Unable to complete the PDF storage operation.",
                null
        );
    }

    @ExceptionHandler(MeetingIdentityConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleMeetingIdentityConflict(
            MeetingIdentityConflictException exception) {
        return buildResponse(
                HttpStatus.CONFLICT,
                "MEETING_IDENTITY_CONFLICT",
                exception.getMessage(),
                null
        );
    }

    @ExceptionHandler(DocumentContentConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleDocumentContentConflict(
            DocumentContentConflictException exception) {
        return buildResponse(HttpStatus.CONFLICT, "DOCUMENT_CONTENT_CONFLICT",
                exception.getMessage(), null);
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleDocumentNotFound(
            DocumentNotFoundException exception) {
        return buildResponse(HttpStatus.NOT_FOUND, "NOT_FOUND", exception.getMessage(), null);
    }


    @ExceptionHandler(ItemNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleItemNotFound(
            ItemNotFoundException exception) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                exception.getMessage(),
                null
        );
    }

    @ExceptionHandler(MeetingNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleMeetingNotFound(
            MeetingNotFoundException exception) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                exception.getMessage(),
                null
        );
    }

    @ExceptionHandler(ItemConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleItemConflict(
            ItemConflictException exception) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "ITEM_CONFLICT",
                exception.getMessage(),
                null
        );
    }

    @ExceptionHandler(InvalidItemRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidItemRequest(
            InvalidItemRequestException exception) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                exception.getMessage(),
                null
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidJson(
            HttpMessageNotReadableException exception) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "The request body contains invalid or malformed JSON values.",
                null
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidParameter(
            MethodArgumentTypeMismatchException exception) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Invalid value for parameter: " + exception.getName(),
                null
        );
    }

    @ExceptionHandler(EvidenceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleEvidenceNotFound(
            EvidenceNotFoundException exception) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                exception.getMessage(),
                null
        );
    }

    @ExceptionHandler(InvalidEvidenceRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidEvidenceRequest(
            InvalidEvidenceRequestException exception) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                exception.getMessage(),
                null
        );
    }



    @ExceptionHandler(InsufficientEvidenceException.class)
    public ResponseEntity<ApiErrorResponse>
    handleInsufficientEvidence(
            InsufficientEvidenceException exception) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INSUFFICIENT_EVIDENCE",
                exception.getMessage(),
                Map.of(
                        "decisionStatus",
                        "Supporting evidence is required for status: "
                                + exception.getDecisionStatus()
                                .getValue()
                )
        );
    }




    @ExceptionHandler({
            NoResourceFoundException.class,
            NoHandlerFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleEndpointNotFound(
            Exception exception) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                "The requested endpoint was not found.",
                null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception) {
        System.getLogger(GlobalExceptionHandler.class.getName())
                .log(System.Logger.Level.ERROR, "Unhandled request failure.", exception);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "The request could not be completed.", null);
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message,
            Map<String, String> errors) {

        ApiErrorResponse response = new ApiErrorResponse(
                false,
                status.value(),
                code,
                message,
                errors
        );

        return ResponseEntity
                .status(status)
                .body(response);
    }
}
