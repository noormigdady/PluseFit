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
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Requirement #8: Freeze membership.
 * Method under test: FreezeRules.validate(int days, MembershipState state, int freezesUsedThisYear).
 * A freeze is allowed for an ACTIVE membership, for 7-90 days.
 */
@Tag("requirement-8")
@DisplayName("Requirement #8: Freeze membership")
class FreezeMembershipTest {

    private static final String DAYS_ERROR = "Freeze must be between 7 and 90 days";
    private static final String NOT_ACTIVE = "Only active memberships can be frozen";
    private static final String ALREADY_FROZEN = "Membership is already frozen";
    private static final String LIMIT = "Maximum of 2 freezes per year reached";

    private FreezeRules rules;

    @BeforeEach
    void setUp() {
        rules = new FreezeRules();
    }

    private void assertRejected(int days, MembershipState state, int used, String message) {
        BusinessException e = assertThrows(BusinessException.class, () -> rules.validate(days, state, used));
        assertEquals(message, e.getMessage());
    }

    private void assertAccepted(int days, MembershipState state, int used) {
        assertDoesNotThrow(() -> rules.validate(days, state, used));
    }

    @Nested
    @DisplayName("Table 8-1: Equivalence partitions")
    class EquivalencePartitions {

        @Test
        @DisplayName("8-1-1: active membership, 30 days -> accepted")
        void valid() {
            assertAccepted(30, MembershipState.ACTIVE, 0);
        }

        @ParameterizedTest(name = "{0}: {1} days -> {2}")
        @CsvSource({
                "8-1-2, 3,   " + DAYS_ERROR,
                "8-1-3, 120, " + DAYS_ERROR
        })
        void daysOutOfRange(String id, int days, String message) {
            assertRejected(days, MembershipState.ACTIVE, 0, message);
        }

        @ParameterizedTest(name = "8-1-4: state {0} -> " + NOT_ACTIVE)
        @EnumSource(value = MembershipState.class, names = {"EXPIRED", "PENDING", "UPCOMING"})
        void notActive(MembershipState state) {
            assertRejected(30, state, 0, NOT_ACTIVE);
        }

        @Test
        @DisplayName("8-1-5: already frozen -> " + ALREADY_FROZEN)
        void alreadyFrozen() {
            assertRejected(14, MembershipState.FROZEN, 0, ALREADY_FROZEN);
        }
    }

    @Nested
    @DisplayName("Table 8-2: 2-BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} days -> {2}")
        @CsvSource({
                "8-2-1, 6,  " + DAYS_ERROR,
                "8-2-2, 7,  OK",
                "8-2-3, 90, OK",
                "8-2-4, 91, " + DAYS_ERROR
        })
        void dayBoundaries(String id, int days, String expected) {
            if ("OK".equals(expected)) {
                assertAccepted(days, MembershipState.ACTIVE, 0);
            } else {
                assertRejected(days, MembershipState.ACTIVE, 0, expected);
            }
        }
    }

    @Nested
    @DisplayName("Table 8-3: Statement coverage")
    class StatementCoverage {

        @Test
        @DisplayName("8-3-1: FROZEN reaches line 17")
        void frozenLine() {
            assertRejected(14, MembershipState.FROZEN, 0, ALREADY_FROZEN);
        }

        @Test
        @DisplayName("8-3-2: EXPIRED reaches line 20")
        void notActiveLine() {
            assertRejected(30, MembershipState.EXPIRED, 0, NOT_ACTIVE);
        }

        @Test
        @DisplayName("8-3-3: 3 days reaches line 23")
        void daysLine() {
            assertRejected(3, MembershipState.ACTIVE, 0, DAYS_ERROR);
        }

        @Test
        @DisplayName("8-3-4: 2 freezes used reaches line 26")
        void limitLine() {
            assertRejected(30, MembershipState.ACTIVE, 2, LIMIT);
        }

        @Test
        @DisplayName("8-3-5: valid freeze reaches the end of the method")
        void endOfMethod() {
            assertAccepted(30, MembershipState.ACTIVE, 0);
        }
    }

    @Nested
    @DisplayName("Table 8-4: Branch coverage")
    class BranchCoverage {

        @Test
        @DisplayName("8-4-1: D1 (state == FROZEN) true")
        void d1True() {
            assertRejected(14, MembershipState.FROZEN, 0, ALREADY_FROZEN);
        }

        @Test
        @DisplayName("8-4-2: D1 false, D2 (state != ACTIVE) true")
        void d2True() {
            assertRejected(30, MembershipState.EXPIRED, 0, NOT_ACTIVE);
        }

        @Test
        @DisplayName("8-4-3: D2 false, D3a (days < 7) true")
        void d3aTrue() {
            assertRejected(3, MembershipState.ACTIVE, 0, DAYS_ERROR);
        }

        @Test
        @DisplayName("8-4-4: D3a false, D3b (days > 90) true")
        void d3bTrue() {
            assertRejected(120, MembershipState.ACTIVE, 0, DAYS_ERROR);
        }

        @Test
        @DisplayName("8-4-5: D3a false, D3b false, D4 (limit reached) true")
        void d4True() {
            assertRejected(30, MembershipState.ACTIVE, 2, LIMIT);
        }

        @Test
        @DisplayName("8-4-6: D4 false -> accepted")
        void d4False() {
            assertAccepted(30, MembershipState.ACTIVE, 0);
        }
    }
}
