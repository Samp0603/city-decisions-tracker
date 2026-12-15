package com.citytracker.storage;

public record StoredPdfResult(

        String fileHash,

        String storageKey,

        long fileSizeBytes,

        boolean reused

) {
}