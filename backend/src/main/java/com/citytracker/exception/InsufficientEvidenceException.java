
package com.citytracker.exception;

import com.citytracker.enums.DecisionStatus;

public class InsufficientEvidenceException
        extends RuntimeException {

    private final DecisionStatus decisionStatus;

    public InsufficientEvidenceException(
            DecisionStatus decisionStatus) {

        super("Insufficient supporting evidence for decision status: "
                + decisionStatus.getValue() + ".");

        this.decisionStatus = decisionStatus;
    }

    public DecisionStatus getDecisionStatus() {
        return decisionStatus;
    }
}
