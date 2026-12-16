package com.citytracker.validation;

import com.citytracker.enums.DocumentType;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DocumentTypeValidator
        implements ConstraintValidator<ValidDocumentType, String> {

    @Override
    public boolean isValid(
            String value,
            ConstraintValidatorContext context) {

        if (value == null || value.isBlank()) {
            return true;
        }

        try {

            DocumentType.fromValue(value);

            return true;

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}