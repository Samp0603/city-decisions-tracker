
package com.citytracker.dto;

public record EvidenceResponse(

        Long id,

        Long itemId,

        Long documentId,

        String officialUrl,

        String pageOrSection,

        String excerpt,

        String sourceType

) {
}
