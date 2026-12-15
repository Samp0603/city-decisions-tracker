
package com.citytracker.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id", nullable = false)
    private Meeting meeting;

    @Column(name = "official_item_number", nullable = false, length = 50)
    private String officialItemNumber;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(nullable = false, length = 100)
    private String topic;

    @Column(name = "decision_status", nullable = false, length = 20)
    private String decisionStatus = "not_verified";

    @Column(name = "publication_state", nullable = false, length = 10)
    private String publicationState = "draft";

    @Column(name = "decision_summary", length = 2000)
    private String decisionSummary;

    @Column(name = "resident_guidance_url", length = 2048)
    private String residentGuidanceUrl;

    public Item() {
    }

    public Long getId() {
        return id;
    }

    public Meeting getMeeting() {
        return meeting;
    }

    public void setMeeting(Meeting meeting) {
        this.meeting = meeting;
    }

    public String getOfficialItemNumber() {
        return officialItemNumber;
    }

    public void setOfficialItemNumber(String officialItemNumber) {
        this.officialItemNumber = officialItemNumber;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getDecisionStatus() {
        return decisionStatus;
    }

    public void setDecisionStatus(String decisionStatus) {
        this.decisionStatus = decisionStatus;
    }

    public String getPublicationState() {
        return publicationState;
    }

    public void setPublicationState(String publicationState) {
        this.publicationState = publicationState;
    }

    public String getDecisionSummary() {
        return decisionSummary;
    }

    public void setDecisionSummary(String decisionSummary) {
        this.decisionSummary = decisionSummary;
    }

    public String getResidentGuidanceUrl() {
        return residentGuidanceUrl;
    }

    public void setResidentGuidanceUrl(String residentGuidanceUrl) {
        this.residentGuidanceUrl = residentGuidanceUrl;
    }
}
