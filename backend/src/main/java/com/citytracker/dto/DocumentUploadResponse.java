package com.citytracker.dto;

import com.citytracker.enums.ExtractionState;

public record DocumentUploadResponse(

        boolean success,

        Long documentId,

        Long meetingId,

        ExtractionState extractionState,

        boolean duplicate,

        String message

) {
}