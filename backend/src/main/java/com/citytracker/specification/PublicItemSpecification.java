package com.citytracker.specification;

import com.citytracker.dto.PublicSearchFilter;
import com.citytracker.entity.Evidence;
import com.citytracker.entity.Item;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PublicItemSpecification {

    private PublicItemSpecification() {
    }

    public static Specification<Item> withFilters(
            PublicSearchFilter filter) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            var meeting = root.join("meeting", JoinType.INNER);

            // Public users must only see published items.
            predicates.add(
                    cb.equal(
                            root.get("publicationState"),
                            "published"
                    )
            );

            // Optional city filter.
            if (filter.city() != null) {
                predicates.add(
                        cb.equal(
                                cb.lower(meeting.<String>get("city")),
                                filter.city().toLowerCase(Locale.ROOT)
                        )
                );
            }

            // Optional topic filter.
            if (filter.topic() != null) {
                predicates.add(
                        cb.equal(
                                cb.lower(root.<String>get("topic")),
                                filter.topic().toLowerCase(Locale.ROOT)
                        )
                );
            }

            // Optional meeting date filter.
            if (filter.meetingDate() != null) {
                predicates.add(
                        cb.equal(
                                meeting.get("meetingDate"),
                                filter.meetingDate()
                        )
                );
            }

            // Optional decision status filter.
            if (filter.decisionStatusValue() != null) {
                predicates.add(
                        cb.equal(
                                root.get("decisionStatus"),
                                filter.decisionStatusValue()
                        )
                );
            }

            // Optional keyword filter.
            String keywordPattern = filter.keywordPattern();

            if (keywordPattern != null) {

                Subquery<Long> evidenceQuery =
                        query.subquery(Long.class);

                Root<Evidence> evidence =
                        evidenceQuery.from(Evidence.class);

                evidenceQuery.select(evidence.get("id"));

                evidenceQuery.where(
                        cb.equal(
                                evidence.get("item").get("id"),
                                root.get("id")
                        ),
                        cb.like(
                                cb.lower(
                                        evidence.<String>get("excerpt")
                                ),
                                keywordPattern,
                                '!'
                        )
                );

                predicates.add(
                        cb.or(
                                cb.like(
                                        cb.lower(
                                                root.<String>get("title")
                                        ),
                                        keywordPattern,
                                        '!'
                                ),
                                cb.like(
                                        cb.lower(
                                                root.<String>get("topic")
                                        ),
                                        keywordPattern,
                                        '!'
                                ),
                                cb.exists(evidenceQuery)
                        )
                );
            }

            // Fetch meeting information and order the results.
            if (query != null
                    && query.getResultType() == Item.class) {

                root.fetch("meeting", JoinType.INNER);

                query.orderBy(
                        cb.desc(meeting.get("meetingDate")),
                        cb.asc(root.get("id"))
                );
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}
