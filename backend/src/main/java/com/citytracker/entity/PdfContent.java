package com.citytracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.OffsetDateTime;

@Entity
@Table(name = "pdf_contents", uniqueConstraints = {
        @UniqueConstraint(name = "uq_pdf_contents_sha256", columnNames = "sha256")
})
public class PdfContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Column(name = "byte_size")
    private Long byteSize;

    @Column(name = "storage_key", nullable = false, length = 512)
    private String storageKey;

    @Column(name = "storage_state", nullable = false, length = 20)
    private String storageState = "unverified";

    @Column(name = "extraction_state", nullable = false, length = 20)
    private String extractionState = "pending";

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public PdfContent() {
    }

    @PrePersist
    @PreUpdate
    private void prepareForWrite() {
        if (sha256 != null) {
            sha256 = sha256.toLowerCase(java.util.Locale.ROOT);
        }
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
    public Long getByteSize() { return byteSize; }
    public void setByteSize(Long byteSize) { this.byteSize = byteSize; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getStorageState() { return storageState; }
    public void setStorageState(String storageState) { this.storageState = storageState; }
    public String getExtractionState() { return extractionState; }
    public void setExtractionState(String extractionState) { this.extractionState = extractionState; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
