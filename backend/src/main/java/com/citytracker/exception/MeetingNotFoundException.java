
package com.citytracker.exception;

public class MeetingNotFoundException extends RuntimeException {

    public MeetingNotFoundException(Long meetingId) {
        super("Meeting not found with ID: " + meetingId);
    }
}
