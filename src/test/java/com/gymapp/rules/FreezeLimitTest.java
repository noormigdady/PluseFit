package com.gymapp.rules;

import com.gymapp.domain.MembershipState;
import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Requirement #9: Freeze limit per year.
 * Methods under test: FreezeRules.canFreeze(int) and the limit check in FreezeRules.validate(...).
 * At most 2 freezes per membership year.
 */
@Tag("requirement-9")
@DisplayName("Requirement #9: Freeze limit per year")
class FreezeLimitTest {

    private static final String LIMIT = "Maximum of 2 freezes per year reached";

    private FreezeRules rules;

    @BeforeEach
    void setUp() {
        rules = new FreezeRules();
    }

    /** "OK" = the freeze is accepted; anything else is the expected error message. */
    private void assertFreeze(int used, String expected) {
        if ("OK".equals(expected)) {
            assertDoesNotThrow(() -> rules.validate(14, MembershipState.ACTIVE, used));
        } else {
            BusinessException e = assertThrows(BusinessException.class,
                    () -> rules.validate(14, MembershipState.ACTIVE, used));
            assertEquals(expected, e.getMessage());
        }
    }

    @Nested
    @DisplayName("Table 9-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} freezes used -> {2}")
        @CsvSource({
                "9-1-1, 0, OK",
                "9-1-2, 3, " + LIMIT
        })
        void partitions(String id, int used, String expected) {
            assertFreeze(used, expected);
        }
    }

    @Nested
    @DisplayName("Table 9-2: 2-BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} freezes used -> {2}")
        @CsvSource({
                "9-2-1, 1, OK",
                "9-2-2, 2, " + LIMIT
        })
        void limitBoundary(String id, int used, String expected) {
            assertFreeze(used, expected);
        }
    }

    @Nested
    @DisplayName("Table 9-3: Statement coverage")
    class StatementCoverage {

        @Test
        @DisplayName("9-3-1: canFreeze(1) runs the return line -> true")
        void returnLine() {
            assertTrue(rules.canFreeze(1));
        }

        @Test
        @DisplayName("9-3-2: 2 freezes used reaches the limit throw in validate")
        void limitThrow() {
            assertFreeze(2, LIMIT);
        }
    }

    @Nested
    @DisplayName("Table 9-4: Branch coverage")
    class BranchCoverage {

        @Test
        @DisplayName("9-4-1: D5 (used < 2) true -> canFreeze true")
        void d5True() {
            assertTrue(rules.canFreeze(1));
        }

        @Test
        @DisplayName("9-4-2: D5 false -> canFreeze false")
        void d5False() {
            assertFalse(rules.canFreeze(2));
        }

        @Test
        @DisplayName("9-4-3: D4 (!canFreeze) true -> limit error")
        void d4True() {
            assertFreeze(2, LIMIT);
        }

        @Test
        @DisplayName("9-4-4: D4 false -> accepted")
        void d4False() {
            assertFreeze(0, "OK");
        }
    }
}
