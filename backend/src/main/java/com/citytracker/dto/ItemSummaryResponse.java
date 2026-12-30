
package com.citytracker.dto;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.PublicationState;

import java.time.LocalDate;

public record ItemSummaryResponse(

        Long id,

        Long meetingId,

        String city,

        LocalDate meetingDate,

        String officialItemNumber,

        String title,

        String topic,

        DecisionStatus decisionStatus,

        PublicationState publicationState

) {
}
