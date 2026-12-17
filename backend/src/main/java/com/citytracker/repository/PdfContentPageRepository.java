package com.citytracker.repository;

import com.citytracker.entity.PdfContentPage;
import com.citytracker.entity.PdfContentPageId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PdfContentPageRepository
        extends JpaRepository<PdfContentPage, PdfContentPageId> {

    @Query(value = """
            SELECT p.*
            FROM pdf_content_pages p
            JOIN documents d ON d.pdf_content_id = p.pdf_content_id
            WHERE d.id = :documentId
            ORDER BY p.page_number
            """, nativeQuery = true)
    List<PdfContentPage> findAllByDocumentIdOrderByPageNumber(
            @Param("documentId") Long documentId);

    @Query(value = "SELECT p.* FROM pdf_content_pages p WHERE p.pdf_content_id = :contentId ORDER BY p.page_number", nativeQuery = true)
    List<PdfContentPage> findAllByContentIdOrderByPageNumber(@Param("contentId") Long contentId);
}
