
package com.citytracker.entity;

import jakarta.persistence.*;
import com.citytracker.util.OfficialUrlNormalizer;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id", nullable = false)
    private Meeting meeting;

    @Column(name = "official_url", nullable = false, length = 2048)
    private String officialUrl;

    @Column(name = "normalized_official_url", nullable = false, length = 2048)
    private String normalizedOfficialUrl;

    @Column(name = "document_type", nullable = false, length = 40)
    private String documentType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pdf_content_id", nullable = false)
    private PdfContent pdfContent;

    public Document() {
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

    public String getOfficialUrl() {
        return officialUrl;
    }

    public void setOfficialUrl(String officialUrl) {
        this.officialUrl = officialUrl;
        this.normalizedOfficialUrl = officialUrl == null
                ? null : OfficialUrlNormalizer.normalize(officialUrl);
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getNormalizedOfficialUrl() {
        return normalizedOfficialUrl;
    }

    public PdfContent getPdfContent() {
        return pdfContent;
    }

    public void setPdfContent(PdfContent pdfContent) {
        this.pdfContent = pdfContent;
    }

    @Transient
    public String getExtractionState() {
        return pdfContent == null ? null : pdfContent.getExtractionState();
    }

    @PrePersist
    @PreUpdate
    private void normalizeOfficialUrl() {
        if (officialUrl != null) {
            normalizedOfficialUrl = OfficialUrlNormalizer.normalize(officialUrl);
        }
    }
}
