package com.citytracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "pdf_content_pages")
public class PdfContentPage {

    @EmbeddedId
    private PdfContentPageId id;

    @MapsId("pdfContentId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pdf_content_id", nullable = false)
    private PdfContent pdfContent;

    @Column(name = "text", nullable = false, columnDefinition = "TEXT")
    private String text;

    public PdfContentPage() {
    }

    public PdfContentPage(PdfContent pdfContent, int pageNumber, String text) {
        this.pdfContent = pdfContent;
        this.id = new PdfContentPageId(pdfContent.getId(), pageNumber);
        this.text = text;
    }

    public PdfContentPageId getId() { return id; }
    public PdfContent getPdfContent() { return pdfContent; }
    public void setPdfContent(PdfContent pdfContent) { this.pdfContent = pdfContent; }
    public Integer getPageNumber() { return id == null ? null : id.getPageNumber(); }
    public void setPageNumber(Integer pageNumber) {
        if (id == null) {
            id = new PdfContentPageId(null, pageNumber);
        } else {
            id.setPageNumber(pageNumber);
        }
    }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}
