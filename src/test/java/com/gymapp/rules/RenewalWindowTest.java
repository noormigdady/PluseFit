package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import com.gymapp.rules.MembershipRules.RenewalStart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Requirement #7: Renewal window.
 * Method under test: MembershipRules.checkRenewal(long daysUntilExpiry).
 * d = days from today until the expiry date (negative once expired). Allowed when -60 <= d <= 30.
 */
@Tag("requirement-7")
@DisplayName("Requirement #7: Renewal window")
class RenewalWindowTest {

    private static final String TOO_EARLY = "Renewal opens 30 days before expiry";
    private static final String TOO_LATE = "Please buy a new membership";

    private MembershipRules rules;

    @BeforeEach
    void setUp() {
        rules = new MembershipRules();
    }

    private void assertRejected(long d, String message) {
        BusinessException e = assertThrows(BusinessException.class, () -> rules.checkRenewal(d));
        assertEquals(message, e.getMessage());
    }

    @Nested
    @DisplayName("Table 7-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: d = {1} -> {2}")
        @CsvSource({
                "7-1-1, 10,  FROM_OLD_EXPIRY",
                "7-1-2, -20, FROM_TODAY"
        })
        void allowed(String id, long d, RenewalStart expected) {
            assertEquals(expected, rules.checkRenewal(d));
        }

        @ParameterizedTest(name = "{0}: d = {1} -> {2}")
        @CsvSource({
                "7-1-3, 45,  " + TOO_EARLY,
                "7-1-4, -90, " + TOO_LATE
        })
        void rejected(String id, long d, String message) {
            assertRejected(d, message);
        }
    }

    @Nested
    @DisplayName("Table 7-2: 2-BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: d = {1} -> {2}")
        @CsvSource({
                "7-2-2, 30,  FROM_OLD_EXPIRY",
                "7-2-3, -60, FROM_TODAY"
        })
        void insideEdges(String id, long d, RenewalStart expected) {
            assertEquals(expected, rules.checkRenewal(d));
        }

        @ParameterizedTest(name = "{0}: d = {1} -> {2}")
        @CsvSource({
                "7-2-1, 31,  " + TOO_EARLY,
                "7-2-4, -61, " + TOO_LATE
        })
        void outsideEdges(String id, long d, String message) {
            assertRejected(d, message);
        }
    }

    @Nested
    @DisplayName("Table 7-3: Statement coverage")
    class StatementCoverage {

        @Test
        @DisplayName("7-3-1: d > 30 reaches the first throw")
        void firstThrow() {
            assertRejected(31, TOO_EARLY);
        }

        @Test
        @DisplayName("7-3-2: d < -60 reaches the second throw")
        void secondThrow() {
            assertRejected(-61, TOO_LATE);
        }

        @Test
        @DisplayName("7-3-3: 0 <= d <= 30 reaches the return")
        void returnLine() {
            assertEquals(RenewalStart.FROM_OLD_EXPIRY, rules.checkRenewal(10));
        }
    }

    @Nested
    @DisplayName("Table 7-4: Branch coverage")
    class BranchCoverage {

        @Test
        @DisplayName("7-4-1: D1 (d > 30) true")
        void d1True() {
            assertRejected(31, TOO_EARLY);
        }

        @Test
        @DisplayName("7-4-2: D1 false, D2 (d < -60) true")
        void d2True() {
            assertRejected(-61, TOO_LATE);
        }

        @Test
        @DisplayName("7-4-3: D2 false, D3 (d >= 0) true -> FROM_OLD_EXPIRY")
        void d3True() {
            assertEquals(RenewalStart.FROM_OLD_EXPIRY, rules.checkRenewal(10));
        }

        @Test
        @DisplayName("7-4-4: D3 false -> FROM_TODAY")
        void d3False() {
            assertEquals(RenewalStart.FROM_TODAY, rules.checkRenewal(-20));
        }
    }
}
