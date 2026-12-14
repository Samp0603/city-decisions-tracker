package com.citytracker.service;

import com.citytracker.exception.FileTooLargeException;
import com.citytracker.exception.InvalidPdfException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class PdfValidationService {

    public static final long MAX_FILE_SIZE = 25L * 1024 * 1024;

    public void validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new InvalidPdfException(
                    "PDF file is required and must not be empty."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new FileTooLargeException(
                    "PDF file must not exceed 25 MB."
            );
        }

        byte[] content;

        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to read the uploaded file.",
                    exception
            );
        }

        try (PDDocument document = Loader.loadPDF(content)) {

            if (document.isEncrypted()) {
                throw new InvalidPdfException(
                        "Encrypted PDF documents are not supported."
                );
            }

            if (document.getNumberOfPages() == 0) {
                throw new InvalidPdfException(
                        "PDF document must contain at least one page."
                );
            }

        } catch (InvalidPasswordException exception) {

            throw new InvalidPdfException(
                    "Password-protected PDF documents are not supported.",
                    exception
            );

        } catch (IOException exception) {

            throw new InvalidPdfException(
                    "The uploaded file is not a valid PDF document.",
                    exception
            );
        }
    }
}