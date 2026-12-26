

package com.citytracker.repository;

import com.citytracker.entity.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EvidenceRepository
        extends JpaRepository<Evidence, Long> {

    // Retrieve all evidence linked to a specific item.
    @Query("""
            SELECT e
            FROM Evidence e
            JOIN FETCH e.document
            WHERE e.item.id = :itemId
            ORDER BY e.id ASC
            """)
    List<Evidence> findEvidenceByItemId(
            @Param("itemId") Long itemId
    );

    // Retrieve evidence only when it belongs to the specified item.
    @Query("""
            SELECT e
            FROM Evidence e
            JOIN FETCH e.document
            JOIN FETCH e.item
            WHERE e.id = :evidenceId
            AND e.item.id = :itemId
            """)
    Optional<Evidence> findEvidenceByIdAndItemId(
            @Param("evidenceId") Long evidenceId,
            @Param("itemId") Long itemId
    );
}