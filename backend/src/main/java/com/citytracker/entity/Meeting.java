
package com.citytracker.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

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

    // Constructors
    public Meeting() {
    }

    public Meeting(String city, LocalDate meetingDate, String stableSourceId) {
        this.city = city;
        this.meetingDate = meetingDate;
        this.stableSourceId = stableSourceId;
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
}
