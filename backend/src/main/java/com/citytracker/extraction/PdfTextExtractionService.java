package com.citytracker.extraction;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfTextExtractionService {

    private static final System.Logger LOGGER =
            System.getLogger(
                    PdfTextExtractionService.class.getName()
            );

    public PdfExtractionResult extract(Path pdfPath) {

        if (pdfPath == null
                || !Files.isRegularFile(pdfPath)
                || !Files.isReadable(pdfPath)) {

            LOGGER.log(
                    System.Logger.Level.WARNING,
                    "PDF extraction source is unavailable."
            );

            return PdfExtractionResult.manualRequired();
        }

        try (PDDocument document =
                     Loader.loadPDF(pdfPath.toFile())) {

            if (document.isEncrypted()
                    || document.getNumberOfPages() == 0) {

                return PdfExtractionResult.manualRequired();
            }

            PDFTextStripper textStripper =
                    new PDFTextStripper();

            textStripper.setSortByPosition(true);

            List<ExtractedPdfPage> extractedPages =
                    new ArrayList<>();

            boolean containsReadableText = false;

            int pageCount = document.getNumberOfPages();

            for (int pageNumber = 1;
                 pageNumber <= pageCount;
                 pageNumber++) {

                textStripper.setStartPage(pageNumber);
                textStripper.setEndPage(pageNumber);

                String pageText = normalizeText(
                        textStripper.getText(document)
                );

                if (!pageText.isBlank()) {
                    containsReadableText = true;
                }

                extractedPages.add(
                        new ExtractedPdfPage(
                                pageNumber,
                                pageText
                        )
                );
            }

            if (!containsReadableText) {

                LOGGER.log(
                        System.Logger.Level.INFO,
                        "PDF contains no extractable text."
                );

                return PdfExtractionResult.manualRequired();
            }

            return PdfExtractionResult.extracted(
                    extractedPages
            );

        } catch (IOException exception) {

            LOGGER.log(
                    System.Logger.Level.WARNING,
                    "Unable to extract text from the stored PDF.",
                    exception
            );

            return PdfExtractionResult.manualRequired();
        }
    }

    private String normalizeText(String text) {

        if (text == null) {
            return "";
        }

        return text
                .replace("\u0000", "")
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .strip();
    }
}