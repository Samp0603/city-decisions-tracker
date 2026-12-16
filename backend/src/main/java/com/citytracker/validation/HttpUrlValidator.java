package com.citytracker.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.URI;
import java.net.URISyntaxException;

public class HttpUrlValidator
        implements ConstraintValidator<ValidHttpUrl, String> {

    @Override
    public boolean isValid(
            String value,
            ConstraintValidatorContext context) {

        if (value == null || value.isBlank()) {
            return true;
        }

        try {

            URI uri = new URI(value.strip());

            String scheme = uri.getScheme();

            return scheme != null
                    && ("http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && (uri.getPort() == -1
                    || (uri.getPort() > 0
                    && uri.getPort() <= 65535));

        } catch (URISyntaxException exception) {
            return false;
        }
    }
}