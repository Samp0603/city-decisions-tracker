package com.citytracker.service;

import com.citytracker.entity.Meeting;
import com.citytracker.exception.MeetingIdentityConflictException;
import com.citytracker.repository.MeetingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MeetingIdentityResolverTest {

    private MeetingRepository meetingRepository;

    private MeetingIdentityResolver resolver;

    @Test
    void promotesExistingUrlIdentityWithoutChangingMeetingId() {
        Meeting existing = meeting(null, "https://example.com/meetings/1");
        ReflectionTestUtils.setField(existing, "id", 41L);
        useRepository(Optional.empty(), List.of(existing));

        Meeting resolved = resolver.resolve("Dublin", LocalDate.of(2026, 12, 1),
                "DUB-41", "https://EXAMPLE.com:443/meetings/1");

        assertSame(existing, resolved);
        assertEquals(41L, resolved.getId());
        assertEquals("DUB-41", resolved.getStableSourceId());
        assertEquals("https://example.com/meetings/1",
                resolved.getNormalizedMeetingSourceUrl());
    }

    @Test
    void rejectsStableIdAndUrlResolvingToDifferentMeetingRows() {
        Meeting byStableId = meeting("DUB-41", null);
        Meeting byUrl = meeting(null, "https://example.com/meetings/1");
        ReflectionTestUtils.setField(byStableId, "id", 41L);
        ReflectionTestUtils.setField(byUrl, "id", 52L);
        useRepository(Optional.of(byStableId), List.of(byUrl));

        assertThrows(MeetingIdentityConflictException.class,
                () -> resolver.resolve("Dublin", LocalDate.of(2026, 12, 1),
                        "DUB-41", "https://example.com/meetings/1"));
    }

    private Meeting meeting(String stableId, String url) {
        Meeting meeting = new Meeting("Dublin", LocalDate.of(2026, 12, 1), stableId);
        meeting.setMeetingSourceUrl(url);
        return meeting;
    }

    private void useRepository(Optional<Meeting> stableMatch, List<Meeting> urlMatches) {
        meetingRepository = (MeetingRepository) Proxy.newProxyInstance(
                MeetingRepository.class.getClassLoader(),
                new Class<?>[]{MeetingRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByCityAndStableSourceId" -> stableMatch;
                    case "findAllByCityAndNormalizedMeetingSourceUrl" -> urlMatches;
                    case "saveAndFlush" -> args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        resolver = new MeetingIdentityResolver(meetingRepository);
    }
}
