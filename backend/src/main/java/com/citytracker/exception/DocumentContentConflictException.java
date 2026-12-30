package com.citytracker.exception;

public class DocumentContentConflictException extends RuntimeException {
    public DocumentContentConflictException() {
        super("This meeting document association already exists with different PDF content.");
    }
}
