
package com.citytracker.repository;

import com.citytracker.entity.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    Optional<Meeting> findByCityAndStableSourceId(String city, String stableSourceId);

    List<Meeting> findAllByCityAndNormalizedMeetingSourceUrl(
            String city, String normalizedMeetingSourceUrl);
}
