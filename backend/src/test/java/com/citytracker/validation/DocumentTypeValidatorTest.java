package com.citytracker.validation;

import com.citytracker.enums.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentTypeValidatorTest {

    private final DocumentTypeValidator validator =
            new DocumentTypeValidator();

    @ParameterizedTest
    @EnumSource(DocumentType.class)
    void shouldAcceptAllSupportedDocumentTypes(
            DocumentType documentType) {

        assertTrue(
                validator.isValid(
                        documentType.getValue(),
                        null
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "AGENDA",
            "Agenda",
            "report",
            "unknown",
            "pdf",
            "staff-report",
            "official discussion record",
            " agenda",
            "agenda "
    })
    void shouldRejectUnsupportedDocumentTypes(
            String documentType) {

        assertFalse(
                validator.isValid(documentType, null)
        );
    }

    @Test
    void shouldAcceptNullForSeparateRequiredFieldValidation() {

        assertTrue(validator.isValid(null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    void shouldAcceptBlankForSeparateRequiredFieldValidation(
            String documentType) {

        assertTrue(
                validator.isValid(documentType, null)
        );
    }
}