
package com.citytracker.repository;

import com.citytracker.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    Optional<Document> findByMeeting_IdAndNormalizedOfficialUrlAndDocumentType(
            Long meetingId,
            String normalizedOfficialUrl,
            String documentType
    );

    @Query("select p.sha256 from Document d join d.pdfContent p where d.meeting.id = :meetingId and d.normalizedOfficialUrl = :normalizedUrl and d.documentType = :documentType")
    Optional<String> findContentHashByAssociation(@Param("meetingId") Long meetingId,
            @Param("normalizedUrl") String normalizedUrl,
            @Param("documentType") String documentType);

    long countByMeeting_IdAndNormalizedOfficialUrlAndDocumentType(Long meetingId,
            String normalizedOfficialUrl, String documentType);
}
