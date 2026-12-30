package com.citytracker.service;

import com.citytracker.entity.Meeting;
import com.citytracker.exception.MeetingIdentityConflictException;
import com.citytracker.repository.MeetingRepository;
import com.citytracker.util.OfficialUrlNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Resolves meetings while preserving V1 meeting IDs, including URL-to-ID promotion. */
@Service
public class MeetingIdentityResolver {

    private final MeetingRepository meetingRepository;

    public MeetingIdentityResolver(MeetingRepository meetingRepository) {
        this.meetingRepository = meetingRepository;
    }

    @Transactional
    public Meeting resolve(String city, LocalDate meetingDate,
                           String stableSourceId, String meetingSourceUrl) {
        if (city == null || city.isBlank() || meetingDate == null) {
            throw new IllegalArgumentException("City and meeting date are required.");
        }

        String stableId = stableSourceId == null || stableSourceId.isBlank()
                ? null : stableSourceId;
        String normalizedUrl = meetingSourceUrl == null || meetingSourceUrl.isBlank()
                ? null : OfficialUrlNormalizer.normalize(meetingSourceUrl);
        if (stableId == null && normalizedUrl == null) {
            throw new IllegalArgumentException(
                    "A stable source ID or meeting source URL is required."
            );
        }

        Optional<Meeting> byStableId = stableId == null
                ? Optional.empty()
                : meetingRepository.findByCityAndStableSourceId(city, stableId);
        List<Meeting> byUrl = normalizedUrl == null
                ? List.of()
                : meetingRepository.findAllByCityAndNormalizedMeetingSourceUrl(
                        city, normalizedUrl);

        if (byUrl.size() > 1) {
            throw conflict();
        }
        Meeting stableMatch = byStableId.orElse(null);
        Meeting urlMatch = byUrl.isEmpty() ? null : byUrl.getFirst();
        if (stableMatch != null && urlMatch != null
                && !stableMatch.getId().equals(urlMatch.getId())) {
            throw conflict();
        }

        Meeting meeting = stableMatch != null ? stableMatch : urlMatch;
        if (meeting == null) {
            meeting = new Meeting(city, meetingDate, stableId, meetingSourceUrl);
            return meetingRepository.saveAndFlush(meeting);
        }

        if (stableId != null && meeting.getStableSourceId() != null
                && !meeting.getStableSourceId().isBlank()
                && !meeting.getStableSourceId().equals(stableId)) {
            throw conflict();
        }
        if (stableId != null && (meeting.getStableSourceId() == null
                || meeting.getStableSourceId().isBlank())) {
            meeting.setStableSourceId(stableId);
        }

        String existingNormalizedUrl = meeting.getNormalizedMeetingSourceUrl();
        if (normalizedUrl != null && existingNormalizedUrl != null
                && !existingNormalizedUrl.equals(normalizedUrl)) {
            throw conflict();
        }
        if (normalizedUrl != null && existingNormalizedUrl == null) {
            meeting.setMeetingSourceUrl(meetingSourceUrl);
        }
        return meetingRepository.saveAndFlush(meeting);
    }

    private MeetingIdentityConflictException conflict() {
        return new MeetingIdentityConflictException(
                "The supplied meeting identity values resolve to conflicting meetings."
        );
    }
}
