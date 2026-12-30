
package com.citytracker.controller;

import com.citytracker.dto.PublicItemDetailResponse;
import com.citytracker.dto.PublicItemListResponse;
import com.citytracker.dto.PublicSearchFilter;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.exception.InvalidItemRequestException;
import com.citytracker.service.PublicItemService;
import com.citytracker.dto.PublicItemExportResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/items")
public class PublicItemController {

    private final PublicItemService publicItemService;

    public PublicItemController(
            PublicItemService publicItemService) {

        this.publicItemService = publicItemService;
    }

    // Search published items using optional filters.
    @GetMapping
    public ResponseEntity<PublicItemListResponse> searchItems(

            @RequestParam(
                    name = "keyword",
                    required = false
            )
            String keyword,

            @RequestParam(
                    name = "city",
                    required = false
            )
            String city,

            @RequestParam(
                    name = "topic",
                    required = false
            )
            String topic,

            @RequestParam(
                    name = "meetingDate",
                    required = false
            )
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate meetingDate,

            @RequestParam(
                    name = "decisionStatus",
                    required = false
            )
            String decisionStatus) {

        PublicSearchFilter filter = new PublicSearchFilter(
                keyword,
                city,
                topic,
                meetingDate,
                parseDecisionStatus(decisionStatus)
        );

        return ResponseEntity.ok(
                publicItemService.searchItems(filter)
        );
    }

    @GetMapping("/export")
    public ResponseEntity<PublicItemExportResponse> exportItems(

        @RequestParam(name = "keyword", required = false)
        String keyword,

        @RequestParam(name = "city", required = false)
        String city,

        @RequestParam(name = "topic", required = false)
        String topic,

        @RequestParam(name = "meetingDate", required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate meetingDate,

        @RequestParam(name = "decisionStatus", required = false)
        String decisionStatus

) {

    PublicSearchFilter filter = new PublicSearchFilter(
            keyword,
            city,
            topic,
            meetingDate,
            parseDecisionStatus(decisionStatus)
    );

    PublicItemExportResponse response =
            publicItemService.exportItems(filter);

    return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"city-decisions.json\""
            )
            .body(response);
}

    // Retrieve the details of a published item.
    @GetMapping("/{id}")
    public ResponseEntity<PublicItemDetailResponse> getItem(

            @PathVariable("id") Long id) {

        return ResponseEntity.ok(
                publicItemService.getItemById(id)
        );
    }

    // Convert the public API status value to its enum.
    private DecisionStatus parseDecisionStatus(
            String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {

            return DecisionStatus.fromValue(
                    value.strip()
            );

        } catch (IllegalArgumentException exception) {

            throw new InvalidItemRequestException(
                    "Invalid decisionStatus. Allowed values are: "
                            + "scheduled, recommended, discussed, "
                            + "approved, not_verified."
            );
        }
    }
}
