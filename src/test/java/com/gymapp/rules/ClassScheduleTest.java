package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Requirement #12: Class time and trainer schedule (rule part).
 * Methods under test: ClassRules.validateTime(start, durationMinutes, now) and ClassRules.overlaps(...).
 * Classes must run between 06:00 and 22:00 on one day, not in the past,
 * and must not overlap another class of the same trainer.
 */
@Tag("requirement-12")
@DisplayName("Requirement #12: Class time and trainer schedule (rules)")
class ClassScheduleTest {

    private static final String HOURS = "Class must be between 06:00 and 22:00";
    private static final String PAST = "Class date cannot be in the past";
    private static final String REQUIRED = "Start time is required";

    /** Fixed "now": 29 Dec 2026 10:00. Test classes run on 30 Dec. */
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 29, 10, 0);
    private static final LocalDate CLASS_DAY = LocalDate.of(2026, 12, 30);
    /** The new class in the overlap tests: 30 Dec 18:00-19:00. */
    private static final LocalDateTime NEW_START = CLASS_DAY.atTime(18, 0);
    private static final LocalDateTime NEW_END = CLASS_DAY.atTime(19, 0);

    private ClassRules rules;

    @BeforeEach
    void setUp() {
        rules = new ClassRules();
    }

    private void assertRejected(String message, Executable action) {
        BusinessException e = assertThrows(BusinessException.class, action);
        assertEquals(message, e.getMessage());
    }

    private void assertTime(LocalTime start, int minutes, String expected) {
        Executable action = () -> rules.validateTime(CLASS_DAY.atTime(start), minutes, NOW);
        if ("OK".equals(expected)) {
            assertDoesNotThrow(action);
        } else {
            assertRejected(expected, action);
        }
    }

    private boolean overlapsWith(LocalTime existingStart, LocalTime existingEnd) {
        return rules.overlaps(NEW_START, NEW_END, CLASS_DAY.atTime(existingStart), CLASS_DAY.atTime(existingEnd));
    }

    @Nested
    @DisplayName("Table 12-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: start {1}, {2} min -> {3}")
        @CsvSource({
                "12-1-1, 18:00, 60, OK",
                "12-1-2, 05:00, 60, " + HOURS,
                "12-1-3, 21:30, 60, " + HOURS
        })
        void openingHours(String id, LocalTime start, int minutes, String expected) {
            assertTime(start, minutes, expected);
        }

        @Test
        @DisplayName("12-1-4: trainer already teaching 18:30-19:30 -> overlaps() is true")
        void trainerBusy() {
            assertTrue(overlapsWith(LocalTime.of(18, 30), LocalTime.of(19, 30)));
        }

        @Test
        @DisplayName("12-1-5: class yesterday -> " + PAST)
        void inThePast() {
            assertRejected(PAST, () -> rules.validateTime(NOW.minusDays(1), 60, NOW));
        }
    }

    @Nested
    @DisplayName("Table 12-2: 2-BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: start {1}, {2} min -> {3}")
        @CsvSource({
                "12-2-1, 05:59, 60, " + HOURS,
                "12-2-2, 06:00, 60, OK",
                "12-2-3, 21:00, 60, OK",
                "12-2-4, 21:01, 60, " + HOURS
        })
        void hourBoundaries(String id, LocalTime start, int minutes, String expected) {
            assertTime(start, minutes, expected);
        }

        @Test
        @DisplayName("12-2-5: existing class 17:00-18:00 (back to back) -> no overlap")
        void backToBack() {
            assertFalse(overlapsWith(LocalTime.of(17, 0), LocalTime.of(18, 0)));
        }

        @Test
        @DisplayName("12-2-6: existing class 17:00-18:01 (one minute overlap) -> overlap")
        void oneMinuteOverlap() {
            assertTrue(overlapsWith(LocalTime.of(17, 0), LocalTime.of(18, 1)));
        }
    }

    @Nested
    @DisplayName("Table 12-3: Statement coverage (validateTime, overlaps)")
    class StatementCoverage {

        @Test
        @DisplayName("12-3-1: null start reaches the first throw")
        void nullStart() {
            assertRejected(REQUIRED, () -> rules.validateTime(null, 60, NOW));
        }

        @Test
        @DisplayName("12-3-2: start in the past reaches the second throw")
        void past() {
            assertRejected(PAST, () -> rules.validateTime(LocalDateTime.of(2026, 12, 28, 10, 0), 60, NOW));
        }

        @Test
        @DisplayName("12-3-3: start 05:00 reaches the opening-hours throw")
        void beforeOpening() {
            assertTime(LocalTime.of(5, 0), 60, HOURS);
        }

        @Test
        @DisplayName("12-3-4: 18:00 for 60 min runs to the end of validateTime")
        void valid() {
            assertTime(LocalTime.of(18, 0), 60, "OK");
        }

        @Test
        @DisplayName("12-3-5: overlaps runs its return line")
        void overlapsLine() {
            assertTrue(overlapsWith(LocalTime.of(18, 30), LocalTime.of(19, 30)));
        }
    }

    @Nested
    @DisplayName("Table 12-4: Branch coverage (validateTime, overlaps)")
    class BranchCoverage {

        @Test
        @DisplayName("12-4-1: D1 (start == null) true")
        void d1True() {
            assertRejected(REQUIRED, () -> rules.validateTime(null, 60, NOW));
        }

        @Test
        @DisplayName("12-4-2: D1 false, D2 (in the past) true")
        void d2True() {
            assertRejected(PAST, () -> rules.validateTime(LocalDateTime.of(2026, 12, 28, 10, 0), 60, NOW));
        }

        @Test
        @DisplayName("12-4-3: D2 false, D3a (starts before 06:00) true")
        void d3aTrue() {
            assertTime(LocalTime.of(5, 0), 60, HOURS);
        }

        @Test
        @DisplayName("12-4-4: D3a false, D3b (ends next day) true")
        void d3bTrue() {
            assertTime(LocalTime.of(21, 30), 180, HOURS);
        }

        @Test
        @DisplayName("12-4-5: D3a false, D3b false, D3c (ends after 22:00) true")
        void d3cTrue() {
            assertTime(LocalTime.of(21, 30), 60, HOURS);
        }

        @Test
        @DisplayName("12-4-6: D3a, D3b, D3c all false -> accepted")
        void allFalse() {
            assertTime(LocalTime.of(18, 0), 60, "OK");
        }

        @Test
        @DisplayName("12-4-7: D4a (new start before existing end) false -> no overlap")
        void d4aFalse() {
            assertFalse(overlapsWith(LocalTime.of(17, 0), LocalTime.of(18, 0)));
        }

        @Test
        @DisplayName("12-4-8: D4a true, D4b (existing start before new end) false -> no overlap")
        void d4bFalse() {
            assertFalse(overlapsWith(LocalTime.of(19, 0), LocalTime.of(20, 0)));
        }

        @Test
        @DisplayName("12-4-9: D4a true, D4b true -> overlap")
        void bothTrue() {
            assertTrue(overlapsWith(LocalTime.of(18, 30), LocalTime.of(19, 30)));
        }
    }
}
