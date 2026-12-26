
package com.citytracker.dto;

import com.citytracker.enums.DecisionStatus;
import com.citytracker.exception.InvalidItemRequestException;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PublicSearchFilterTest {

    @Test
    void shouldAcceptAllNullFilters() {

        PublicSearchFilter filter = new PublicSearchFilter(
                null, null, null, null, null
        );

        assertNull(filter.keyword());
        assertNull(filter.city());
        assertNull(filter.topic());
        assertNull(filter.meetingDate());
        assertNull(filter.decisionStatus());
        assertNull(filter.keywordPattern());
        assertNull(filter.decisionStatusValue());
    }

    @Test
    void shouldTrimTextFilters() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "  Storm  ",
                "  Dublin  ",
                "  Housing  ",
                null,
                null
        );

        assertEquals("Storm", filter.keyword());
        assertEquals("Dublin", filter.city());
        assertEquals("Housing", filter.topic());
    }

    @Test
    void shouldConvertBlankFiltersToNull() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "   ", "", "\t", null, null
        );

        assertNull(filter.keyword());
        assertNull(filter.city());
        assertNull(filter.topic());
        assertNull(filter.keywordPattern());
    }

    @Test
    void shouldGenerateCaseInsensitiveKeywordPattern() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "Winter Storm", null, null, null, null
        );

        assertEquals(
                "%winter storm%",
                filter.keywordPattern()
        );
    }

    @Test
    void shouldEscapePercentageWildcard() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "100%", null, null, null, null
        );

        assertEquals("%100!%%", filter.keywordPattern());
    }

    @Test
    void shouldEscapeUnderscoreWildcard() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "city_plan", null, null, null, null
        );

        assertEquals("%city!_plan%", filter.keywordPattern());
    }

    @Test
    void shouldEscapeEscapeCharacter() {

        PublicSearchFilter filter = new PublicSearchFilter(
                "Alert!", null, null, null, null
        );

        assertEquals("%alert!!%", filter.keywordPattern());
    }

    @Test
    void shouldPreserveMeetingDateAndDecisionStatus() {

        LocalDate date = LocalDate.of(2026, 12, 1);

        PublicSearchFilter filter = new PublicSearchFilter(
                null,
                null,
                null,
                date,
                DecisionStatus.APPROVED
        );

        assertEquals(date, filter.meetingDate());

        assertEquals(
                DecisionStatus.APPROVED,
                filter.decisionStatus()
        );

        assertEquals(
                "approved",
                filter.decisionStatusValue()
        );
    }

    @Test
    void shouldRejectKeywordExceedingMaximumLength() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> new PublicSearchFilter(
                        "a".repeat(501),
                        null, null, null, null
                )
        );
    }

    @Test
    void shouldRejectCityExceedingMaximumLength() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> new PublicSearchFilter(
                        null,
                        "a".repeat(101),
                        null, null, null
                )
        );
    }

    @Test
    void shouldRejectTopicExceedingMaximumLength() {

        assertThrows(
                InvalidItemRequestException.class,
                () -> new PublicSearchFilter(
                        null,
                        null,
                        "a".repeat(101),
                        null, null
                )
        );
    }

    @Test
    void shouldAcceptMaximumAllowedLengths() {

        assertDoesNotThrow(
                () -> new PublicSearchFilter(
                        "a".repeat(500),
                        "b".repeat(100),
                        "c".repeat(100),
                        null,
                        null
                )
        );
    }
}
