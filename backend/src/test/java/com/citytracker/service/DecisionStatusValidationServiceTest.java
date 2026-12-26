
package com.citytracker.service;

import com.citytracker.entity.Evidence;
import com.citytracker.enums.DecisionStatus;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DecisionStatusValidationServiceTest {

    private final DecisionStatusValidationService service =
            new DecisionStatusValidationService();

    private Evidence evidence(String sourceType) {

        Evidence evidence = new Evidence();
        evidence.setSourceType(sourceType);

        return evidence;
    }

    @Test
    void shouldAllowNotVerifiedWithoutEvidence() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.NOT_VERIFIED,
                List.of()
        ));
    }

    @Test
    void shouldSupportScheduledWithAgenda() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.SCHEDULED,
                List.of(evidence("agenda"))
        ));
    }

    @Test
    void shouldSupportRecommendedWithStaffReport() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.RECOMMENDED,
                List.of(evidence("staff_report"))
        ));
    }

    @Test
    void shouldSupportDiscussedWithMinutes() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.DISCUSSED,
                List.of(evidence("minutes"))
        ));
    }

    @Test
    void shouldSupportDiscussedWithOfficialDiscussionRecord() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.DISCUSSED,
                List.of(evidence("official_discussion_record"))
        ));
    }

    @Test
    void shouldSupportApprovedWithMinutes() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.APPROVED,
                List.of(evidence("minutes"))
        ));
    }

    @Test
    void shouldSupportApprovedWithOfficialActionRecord() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.APPROVED,
                List.of(evidence("official_action_record"))
        ));
    }

    @Test
    void shouldRejectApprovalWithAgendaOnly() {

        assertFalse(service.hasSupportingEvidence(
                DecisionStatus.APPROVED,
                List.of(evidence("agenda"))
        ));
    }

    @Test
    void shouldRejectApprovalWithStaffReportOnly() {

        assertFalse(service.hasSupportingEvidence(
                DecisionStatus.APPROVED,
                List.of(evidence("staff_report"))
        ));
    }

    @Test
    void shouldRejectVerifiedStatusWithoutEvidence() {

        for (DecisionStatus status : DecisionStatus.values()) {

            if (status != DecisionStatus.NOT_VERIFIED) {

                assertFalse(service.hasSupportingEvidence(
                        status,
                        List.of()
                ));
            }
        }
    }

    @Test
    void shouldRejectInvalidSourceType() {

        assertFalse(service.hasSupportingEvidence(
                DecisionStatus.APPROVED,
                List.of(evidence("invalid_source"))
        ));
    }

    @Test
    void shouldDowngradeUnsupportedDecisionStatus() {

        assertEquals(
                DecisionStatus.NOT_VERIFIED,
                service.revalidateDecisionStatus(
                        DecisionStatus.APPROVED,
                        List.of(evidence("agenda"))
                )
        );
    }

    @Test
    void shouldPreserveSupportedDecisionStatus() {

        assertEquals(
                DecisionStatus.APPROVED,
                service.revalidateDecisionStatus(
                        DecisionStatus.APPROVED,
                        List.of(evidence("minutes"))
                )
        );
    }

    @Test
    void shouldNotAutomaticallyPromoteDecisionStatus() {

        assertEquals(
                DecisionStatus.NOT_VERIFIED,
                service.revalidateDecisionStatus(
                        DecisionStatus.NOT_VERIFIED,
                        List.of(evidence("official_action_record"))
                )
        );
    }

    @Test
    void shouldAcceptMixedEvidenceWithQualifyingSource() {

        assertTrue(service.hasSupportingEvidence(
                DecisionStatus.APPROVED,
                List.of(
                        evidence("agenda"),
                        evidence("staff_report"),
                        evidence("minutes")
                )
        ));
    }
}
