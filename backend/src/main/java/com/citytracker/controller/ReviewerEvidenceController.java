
package com.citytracker.controller;

import com.citytracker.dto.EvidenceRequest;
import com.citytracker.dto.EvidenceResponse;
import com.citytracker.service.ReviewerEvidenceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reviewer/items/{itemId}/evidence")
public class ReviewerEvidenceController {

    private final ReviewerEvidenceService reviewerEvidenceService;

    public ReviewerEvidenceController(
            ReviewerEvidenceService reviewerEvidenceService) {

        this.reviewerEvidenceService = reviewerEvidenceService;
    }

    // Add evidence to an existing item.
    @PostMapping
    public ResponseEntity<EvidenceResponse> addEvidence(
            @PathVariable("itemId") Long itemId,
            @Valid @RequestBody EvidenceRequest request) {

        EvidenceResponse response =
                reviewerEvidenceService.addEvidence(
                        itemId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Update evidence belonging to the specified item.
    @PutMapping("/{evidenceId}")
    public ResponseEntity<EvidenceResponse> updateEvidence(
            @PathVariable("itemId") Long itemId,
            @PathVariable("evidenceId") Long evidenceId,
            @Valid @RequestBody EvidenceRequest request) {

        EvidenceResponse response =
                reviewerEvidenceService.updateEvidence(
                        itemId,
                        evidenceId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    // Remove evidence belonging to the specified item.
    @DeleteMapping("/{evidenceId}")
    public ResponseEntity<Map<String, Object>> removeEvidence(
            @PathVariable("itemId") Long itemId,
            @PathVariable("evidenceId") Long evidenceId) {

        reviewerEvidenceService.removeEvidence(
                itemId,
                evidenceId
        );

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "Evidence removed successfully."
                )
        );
    }
}
