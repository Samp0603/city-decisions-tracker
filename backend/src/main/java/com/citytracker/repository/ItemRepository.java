package com.citytracker.repository;

import com.citytracker.entity.Item;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ItemRepository extends
        JpaRepository<Item, Long>,
        JpaSpecificationExecutor<Item> {

    // Retrieve reviewer items with optional filters.
    @Query("""
            SELECT i
            FROM Item i
            JOIN FETCH i.meeting m
            WHERE (:meetingId IS NULL OR m.id = :meetingId)
              AND (:publicationState IS NULL
                   OR i.publicationState = :publicationState)
            ORDER BY i.id ASC
            """)
    List<Item> findReviewerItems(
            @Param("meetingId") Long meetingId,
            @Param("publicationState") String publicationState
    );

    // Prevent duplicate official item numbers within a meeting.
    boolean existsByMeeting_IdAndOfficialItemNumber(
            Long meetingId,
            String officialItemNumber
    );

    // Check for duplicates when updating an existing item.
    boolean existsByMeeting_IdAndOfficialItemNumberAndIdNot(
            Long meetingId,
            String officialItemNumber,
            Long id
    );

    // Retrieve a single item only if it is published.
    @Query("""
            SELECT i
            FROM Item i
            JOIN FETCH i.meeting
            WHERE i.id = :itemId
              AND i.publicationState = 'published'
            """)
    Optional<Item> findPublishedItemById(
            @Param("itemId") Long itemId
    );
}