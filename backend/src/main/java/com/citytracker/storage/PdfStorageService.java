package com.citytracker.storage;

import com.citytracker.config.PdfStorageProperties;
import com.citytracker.exception.PdfStorageException;
import com.citytracker.service.PdfValidationService;
import com.citytracker.util.FileHashUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

@Service
public class PdfStorageService {

    private static final Pattern STORAGE_KEY_PATTERN =
            Pattern.compile(
                    "pdfs/[a-f0-9]{2}/[a-f0-9]{64}\\.pdf"
            );

    private final Path rootDirectory;

    private final PdfValidationService pdfValidationService;

    public PdfStorageService(
            PdfStorageProperties storageProperties,
            PdfValidationService pdfValidationService) {

        this.rootDirectory = storageProperties
                .getRootDirectory()
                .toAbsolutePath()
                .normalize();

        this.pdfValidationService = pdfValidationService;
    }

    public StoredPdfResult store(MultipartFile file) {

        // Validate the uploaded PDF.
        pdfValidationService.validate(file);

        // Generate the SHA-256 hash.
        String fileHash = FileHashUtil.calculateSha256(file);

        // Generate the relative storage key.
        String storageKey = generateStorageKey(fileHash);

        Path destination = resolveStorageKey(storageKey);

        Path temporaryFile = null;

        try {

            Files.createDirectories(destination.getParent());

            // Reuse an existing physical PDF.
            if (Files.exists(
                    destination,
                    LinkOption.NOFOLLOW_LINKS)) {

                return existingResult(
                        destination,
                        fileHash,
                        storageKey,
                        file.getSize()
                );
            }

            // Create a temporary file in the destination directory.
            temporaryFile = Files.createTempFile(
                    destination.getParent(),
                    "upload-",
                    ".tmp"
            );

            // Copy the uploaded PDF into the temporary file.
            try (InputStream inputStream = file.getInputStream()) {

                Files.copy(
                        inputStream,
                        temporaryFile,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            try {

                // Publish the completed file without overwriting
                // an existing PDF.
                if (System.getProperty("os.name", "").startsWith("Windows")) {
                    // Windows' same-volume move refuses an existing target.
                    // Publish completed bytes without requiring hard-link rights.
                    // Do not use REPLACE_EXISTING or ATOMIC_MOVE (the latter
                    // permits provider-specific replacement of an existing target).
                    Files.move(temporaryFile, destination);
                } else {
                    Files.createLink(destination, temporaryFile);
                }

            } catch (FileAlreadyExistsException exception) {

                // Another upload has already stored this PDF.
                return existingResult(
                        destination,
                        fileHash,
                        storageKey,
                        file.getSize()
                );
            }

            return new StoredPdfResult(
                    fileHash,
                    storageKey,
                    Files.size(destination),
                    false
            );

        } catch (IOException | UnsupportedOperationException exception) {

            throw new PdfStorageException(
                    "Unable to store the uploaded PDF.",
                    exception
            );

        } finally {

            if (temporaryFile != null) {

                try {
                    Files.deleteIfExists(temporaryFile);

                } catch (IOException exception) {

                    System.getLogger(PdfStorageService.class.getName())
                            .log(
                                    System.Logger.Level.WARNING,
                                    "Unable to remove temporary PDF file.",
                                    exception
                            );
                }
            }
        }
    }

    public Path retrieve(String storageKey) {

        Path filePath = resolveStorageKey(storageKey);

        if (!Files.isRegularFile(
                filePath,
                LinkOption.NOFOLLOW_LINKS)
                || !Files.isReadable(filePath)) {

            throw new PdfStorageException(
                    "Stored PDF file is unavailable."
            );
        }

        return filePath;
    }

    private String generateStorageKey(String fileHash) {

        return "pdfs/"
                + fileHash.substring(0, 2)
                + "/"
                + fileHash
                + ".pdf";
    }

    private Path resolveStorageKey(String storageKey) {

        if (storageKey == null
                || !STORAGE_KEY_PATTERN.matcher(storageKey).matches()) {

            throw new PdfStorageException(
                    "Invalid PDF storage key."
            );
        }

        String directoryPrefix = storageKey.substring(5, 7);

        String hashPrefix = storageKey.substring(8, 10);

        if (!directoryPrefix.equals(hashPrefix)) {

            throw new PdfStorageException(
                    "Invalid PDF storage key."
            );
        }

        Path resolvedPath = rootDirectory
                .resolve(storageKey)
                .normalize();

        if (!resolvedPath.startsWith(rootDirectory)) {

            throw new PdfStorageException(
                    "Invalid PDF storage location."
            );
        }

        return resolvedPath;
    }

    private StoredPdfResult existingResult(
            Path destination,
            String fileHash,
            String storageKey,
            long expectedSize) throws IOException {

        if (!Files.isRegularFile(destination, LinkOption.NOFOLLOW_LINKS)
                || Files.size(destination) != expectedSize
                || !FileHashUtil.calculateSha256(destination).equals(fileHash)) {

            throw new PdfStorageException(
                    "Existing PDF storage failed SHA-256 integrity verification."
            );
        }

        return new StoredPdfResult(
                fileHash,
                storageKey,
                Files.size(destination),
                true
        );
    }
}
