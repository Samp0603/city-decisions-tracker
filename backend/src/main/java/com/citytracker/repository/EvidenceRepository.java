

package com.citytracker.repository;

import com.citytracker.entity.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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
}
