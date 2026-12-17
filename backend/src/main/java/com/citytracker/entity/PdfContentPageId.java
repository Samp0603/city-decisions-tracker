package com.citytracker.entity;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class PdfContentPageId implements Serializable {

    private Long pdfContentId;
    private Integer pageNumber;

    public PdfContentPageId() {
    }

    public PdfContentPageId(Long pdfContentId, Integer pageNumber) {
        this.pdfContentId = pdfContentId;
        this.pageNumber = pageNumber;
    }

    public Long getPdfContentId() { return pdfContentId; }
    public void setPdfContentId(Long pdfContentId) { this.pdfContentId = pdfContentId; }
    public Integer getPageNumber() { return pageNumber; }
    public void setPageNumber(Integer pageNumber) { this.pageNumber = pageNumber; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PdfContentPageId that)) return false;
        return Objects.equals(pdfContentId, that.pdfContentId)
                && Objects.equals(pageNumber, that.pageNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pdfContentId, pageNumber);
    }
}
