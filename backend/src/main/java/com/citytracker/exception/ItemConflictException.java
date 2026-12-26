
package com.citytracker.exception;

public class ItemConflictException extends RuntimeException {

    public ItemConflictException(
            Long meetingId,
            String officialItemNumber) {

        super("An item with official item number "
                + officialItemNumber
                + " already exists for meeting ID "
                + meetingId + ".");
    }
}
