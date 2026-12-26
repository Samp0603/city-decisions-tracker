
package com.citytracker.dto;

public record PublicEvidenceResponse(

        Long id,

        Long documentId,

        String officialUrl,

        String pageOrSection,

        String excerpt,

        String sourceType

) {
}
