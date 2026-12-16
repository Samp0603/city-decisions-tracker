package com.citytracker.dto;

import com.citytracker.enums.DocumentType;
import com.citytracker.enums.ExtractionState;

import java.time.LocalDate;

public record DocumentResponse(

        Long id,

        Long meetingId,

        String city,

        LocalDate meetingDate,

        String officialUrl,

        DocumentType documentType,

        ExtractionState extractionState

) {
}