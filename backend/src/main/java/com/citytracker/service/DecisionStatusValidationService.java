
package com.citytracker.service;

import com.citytracker.entity.Evidence;
import com.citytracker.enums.DecisionStatus;
import com.citytracker.enums.SourceType;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class DecisionStatusValidationService {

    // Determine whether potentially qualifying evidence exists.
    public boolean hasSupportingEvidence(
            DecisionStatus decisionStatus,
            List<Evidence> evidenceRecords) {

        Objects.requireNonNull(
                decisionStatus,
                "Decision status must not be null."
        );

        Objects.requireNonNull(
                evidenceRecords,
                "Evidence records must not be null."
        );

        if (decisionStatus == DecisionStatus.NOT_VERIFIED) {
            return true;
        }

        return evidenceRecords.stream()
                .filter(Objects::nonNull)
                .anyMatch(evidence ->
                        supportsDecisionStatus(
                                decisionStatus,
                                evidence.getSourceType()
                        )
                );
    }

    // Determine whether a source type is potentially
    // eligible to support a particular decision status.
    public boolean supportsDecisionStatus(
            DecisionStatus decisionStatus,
            String sourceTypeValue) {

        Objects.requireNonNull(
                decisionStatus,
                "Decision status must not be null."
        );

        if (decisionStatus == DecisionStatus.NOT_VERIFIED) {
            return true;
        }

        if (sourceTypeValue == null
                || sourceTypeValue.isBlank()) {

            return false;
        }

        SourceType sourceType;

        try {

            sourceType = SourceType.fromValue(
                    sourceTypeValue
            );

        } catch (IllegalArgumentException exception) {

            // An unsupported source type cannot qualify
            // as supporting evidence.
            return false;
        }

        return switch (decisionStatus) {

            case SCHEDULED ->
                    sourceType == SourceType.AGENDA;

            case RECOMMENDED ->
                    sourceType == SourceType.STAFF_REPORT;

            case DISCUSSED ->
                    sourceType == SourceType.MINUTES
                            || sourceType
                            == SourceType.OFFICIAL_DISCUSSION_RECORD;

            case APPROVED ->
                    sourceType == SourceType.MINUTES
                            || sourceType
                            == SourceType.OFFICIAL_ACTION_RECORD;

            case NOT_VERIFIED -> true;
        };
    }

    // Preserve a supported decision status or downgrade
    // it when qualifying evidence no longer exists.
    public DecisionStatus revalidateDecisionStatus(
            DecisionStatus currentStatus,
            List<Evidence> evidenceRecords) {

        if (hasSupportingEvidence(
                currentStatus,
                evidenceRecords)) {

            return currentStatus;
        }

        return DecisionStatus.NOT_VERIFIED;
    }
}
