
package com.citytracker.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import com.citytracker.util.OfficialUrlNormalizer;

@Entity
@Table(name = "meetings")
public class Meeting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(name = "meeting_date", nullable = false)
    private LocalDate meetingDate;

    @Column(name = "stable_source_id")
    private String stableSourceId;

    @Column(name = "meeting_source_url", columnDefinition = "TEXT")
    private String meetingSourceUrl;

    @Column(name = "normalized_meeting_source_url", columnDefinition = "TEXT")
    private String normalizedMeetingSourceUrl;

    // Constructors
    public Meeting() {
    }

    public Meeting(String city, LocalDate meetingDate, String stableSourceId) {
        this.city = city;
        this.meetingDate = meetingDate;
        this.stableSourceId = stableSourceId;
    }

    public Meeting(String city, LocalDate meetingDate, String stableSourceId,
                   String meetingSourceUrl) {
        this(city, meetingDate, stableSourceId);
        setMeetingSourceUrl(meetingSourceUrl);
    }

    // Getters and setters
    public Long getId() {
        return id;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public LocalDate getMeetingDate() {
        return meetingDate;
    }

    public void setMeetingDate(LocalDate meetingDate) {
        this.meetingDate = meetingDate;
    }

    public String getStableSourceId() {
        return stableSourceId;
    }

    public void setStableSourceId(String stableSourceId) {
        this.stableSourceId = stableSourceId;
    }

    public String getMeetingSourceUrl() {
        return meetingSourceUrl;
    }

    public void setMeetingSourceUrl(String meetingSourceUrl) {
        this.meetingSourceUrl = meetingSourceUrl;
        this.normalizedMeetingSourceUrl = meetingSourceUrl == null
                || meetingSourceUrl.isBlank()
                ? null : OfficialUrlNormalizer.normalize(meetingSourceUrl);
    }

    public String getNormalizedMeetingSourceUrl() {
        return normalizedMeetingSourceUrl;
    }

    @PrePersist
    @PreUpdate
    private void normalizeMeetingSourceUrl() {
        if (meetingSourceUrl != null && !meetingSourceUrl.isBlank()) {
            normalizedMeetingSourceUrl = OfficialUrlNormalizer.normalize(meetingSourceUrl);
        }
    }
}
