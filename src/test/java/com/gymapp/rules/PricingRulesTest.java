
package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PricingRulesTest {

    private final PricingRules rules = new PricingRules();

    // Requirement #19: Personal Training Package Tests

    @Test
    void oneSessionCostsFifteen() {
        assertEquals(
            new BigDecimal("15.00"),
            rules.ptPackagePrice(1)
        );
    }

    @Test
    void fiveSessionsCostSeventyFive() {
        assertEquals(
            new BigDecimal("75.00"),
            rules.ptPackagePrice(5)
        );
    }

    @Test
    void twelveSessionsReceiveTenPercentDiscount() {
        assertEquals(
            new BigDecimal("162.00"),
            rules.ptPackagePrice(12)
        );
    }

    @Test
    void nineSessionsHaveNoDiscount() {
        assertEquals(
            new BigDecimal("135.00"),
            rules.ptPackagePrice(9)
        );
    }

    @Test
    void tenSessionsReceiveTenPercentDiscount() {
        assertEquals(
            new BigDecimal("135.00"),
            rules.ptPackagePrice(10)
        );
    }

    @Test
    void twentySessionsReceiveTenPercentDiscount() {
        assertEquals(
            new BigDecimal("270.00"),
            rules.ptPackagePrice(20)
        );
    }

    @Test
    void zeroSessionsAreRejected() {
        assertThrows(
            BusinessException.class,
            () -> rules.ptPackagePrice(0)
        );
    }

    @Test
    void moreThanTwentySessionsAreRejected() {
        assertThrows(
            BusinessException.class,
            () -> rules.ptPackagePrice(21)
        );
    }
}
