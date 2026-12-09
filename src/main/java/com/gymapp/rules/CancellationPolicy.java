package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

import java.math.BigDecimal;

/**
 * Requirement #16: late-cancellation fee.
 */
public class CancellationPolicy {

    public static final BigDecimal FREE = new BigDecimal("0.00");
    public static final BigDecimal LATE_FEE = new BigDecimal("2.00");
    public static final BigDecimal VERY_LATE_FEE = new BigDecimal("5.00");

    private static final long TWO_HOURS = 120;
    private static final long ONE_DAY = 1440;

    public BigDecimal fee(long minutesUntilStart) {
        if (minutesUntilStart < 0) {
            throw new BusinessException("Class has already started");
        }
        if (minutesUntilStart < TWO_HOURS) {
            return VERY_LATE_FEE;
        }
        if (minutesUntilStart <= ONE_DAY) {
            return LATE_FEE;
        }
        return FREE;
    }
}
