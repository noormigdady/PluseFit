package com.gymapp.rules;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Requirement #6: Loyalty discount on renewal.
 * Method under test: PricingRules.loyaltyDiscountPercent(long) and PricingRules.applyDiscount(BigDecimal, int).
 */
@Tag("requirement-6")
@DisplayName("Requirement #6: Loyalty discount on renewal")
class LoyaltyDiscountTest {

    private static final BigDecimal ANNUAL_PRICE = new BigDecimal("300.00");

    private PricingRules pricing;

    @BeforeEach
    void setUp() {
        pricing = new PricingRules();
    }

    /** Discount percent and the annual price after the discount. */
    private void assertDiscount(long months, int expectedPercent, String expectedPrice) {
        int percent = pricing.loyaltyDiscountPercent(months);
        assertAll(
                () -> assertEquals(expectedPercent, percent),
                () -> assertEquals(new BigDecimal(expectedPrice), pricing.applyDiscount(ANNUAL_PRICE, percent))
        );
    }

    private void assertInvalidMonths(long months) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> pricing.loyaltyDiscountPercent(months));
        assertEquals("Invalid membership duration", e.getMessage());
    }

    @Nested
    @DisplayName("Table 6-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} months -> {2}% ({3} JOD)")
        @CsvSource({
                "6-1-1, 5,  0,  300.00",
                "6-1-2, 18, 5,  285.00",
                "6-1-3, 40, 10, 270.00"
        })
        void validPartitions(String id, long months, int percent, String price) {
            assertDiscount(months, percent, price);
        }

        @Test
        @DisplayName("6-1-4: negative months -> Invalid membership duration")
        void negativeMonths() {
            assertInvalidMonths(-1);
        }
    }

    @Nested
    @DisplayName("Table 6-2: 2-BVA")
    class BoundaryValues {

        @Test
        @DisplayName("6-2-1: -1 months -> Invalid membership duration")
        void justBelowZero() {
            assertInvalidMonths(-1);
        }

        @ParameterizedTest(name = "{0}: {1} months -> {2}%")
        @CsvSource({
                "6-2-2, 0,  0,  300.00",
                "6-2-3, 11, 0,  300.00",
                "6-2-4, 12, 5,  285.00",
                "6-2-5, 23, 5,  285.00",
                "6-2-6, 24, 10, 270.00"
        })
        void boundaries(String id, long months, int percent, String price) {
            assertDiscount(months, percent, price);
        }
    }

    @Nested
    @DisplayName("Table 6-3: Statement coverage")
    class StatementCoverage {

        @Test
        @DisplayName("6-3-1: months < 0 reaches the throw")
        void throwLine() {
            assertInvalidMonths(-1);
        }

        @Test
        @DisplayName("6-3-2: months >= 24 reaches return 10")
        void return10() {
            assertEquals(10, pricing.loyaltyDiscountPercent(30));
        }

        @Test
        @DisplayName("6-3-3: 12 <= months < 24 reaches return 5")
        void return5() {
            assertEquals(5, pricing.loyaltyDiscountPercent(18));
        }

        @Test
        @DisplayName("6-3-4: months < 12 reaches return 0, and applyDiscount runs")
        void return0() {
            assertEquals(0, pricing.loyaltyDiscountPercent(5));
            assertEquals(new BigDecimal("270.00"), pricing.applyDiscount(ANNUAL_PRICE, 10));
        }
    }

    @Nested
    @DisplayName("Table 6-4: Branch coverage")
    class BranchCoverage {

        @Test
        @DisplayName("6-4-1: D1 (months < 0) true")
        void d1True() {
            assertInvalidMonths(-1);
        }

        @Test
        @DisplayName("6-4-2: D1 false, D2 (months >= 24) true")
        void d2True() {
            assertEquals(10, pricing.loyaltyDiscountPercent(30));
        }

        @Test
        @DisplayName("6-4-3: D2 false, D3 (months >= 12) true")
        void d3True() {
            assertEquals(5, pricing.loyaltyDiscountPercent(18));
        }

        @Test
        @DisplayName("6-4-4: D3 false")
        void d3False() {
            assertEquals(0, pricing.loyaltyDiscountPercent(5));
        }
    }
}
