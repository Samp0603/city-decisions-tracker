
package com.citytracker.dto;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;

import java.time.LocalDate;
import java.util.List;

public record PublicItemDetailResponse(

        Long id,

        Long meetingId,

        String city,

        LocalDate meetingDate,

        String officialItemNumber,

        String title,

        String topic,

        DecisionStatus decisionStatus,

        PublicationState publicationState,

        String decisionSummary,

        String residentGuidanceUrl,

        List<PublicEvidenceResponse> evidence

) {

    public PublicItemDetailResponse {

        evidence = List.copyOf(evidence);
    }
}
