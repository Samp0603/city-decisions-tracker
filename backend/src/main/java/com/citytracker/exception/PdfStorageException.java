package com.citytracker.exception;

public class PdfStorageException extends RuntimeException {

    public PdfStorageException(String message) {
        super(message);
    }

    public PdfStorageException(
            String message,
            Throwable cause) {

        super(message, cause);
    }
}