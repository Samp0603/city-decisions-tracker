package com.citytracker.repository;

import com.citytracker.entity.PdfContent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface PdfContentRepository extends JpaRepository<PdfContent, Long> {

    Optional<PdfContent> findBySha256(String sha256);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PdfContent p where p.sha256 = :sha256")
    Optional<PdfContent> findBySha256ForUpdate(@Param("sha256") String sha256);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PdfContent p where p.id = :id")
    Optional<PdfContent> findByIdForUpdate(@Param("id") Long id);
}
