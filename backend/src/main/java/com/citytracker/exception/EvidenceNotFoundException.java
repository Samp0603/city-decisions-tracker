
package com.citytracker.exception;

public class EvidenceNotFoundException extends RuntimeException {

    public EvidenceNotFoundException(Long evidenceId) {
        super("Evidence not found with ID: " + evidenceId);
    }

    public EvidenceNotFoundException(Long itemId, Long evidenceId) {
        super("Evidence with ID " + evidenceId
                + " was not found for item with ID " + itemId);
    }
}
