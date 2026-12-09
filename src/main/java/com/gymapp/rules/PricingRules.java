package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Requirement #6 (loyalty discount) and Requirement #19 (personal training package price).
 */
public class PricingRules {

    public static final BigDecimal PT_SESSION_PRICE = new BigDecimal("15.00");
    public static final int PT_MIN_SESSIONS = 1;
    public static final int PT_MAX_SESSIONS = 20;
    public static final int PT_BULK_SESSIONS = 10;
    public static final int PT_BULK_DISCOUNT_PERCENT = 10;

    public int loyaltyDiscountPercent(long monthsAsMember) {
        if (monthsAsMember < 0) {
            throw new IllegalArgumentException("Invalid membership duration");
        }
        if (monthsAsMember >= 24) {
            return 10;
        }
        if (monthsAsMember >= 12) {
            return 5;
        }
        return 0;
    }

    public BigDecimal applyDiscount(BigDecimal price, int percent) {
        return price.multiply(BigDecimal.valueOf(100L - percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal ptPackagePrice(int sessions) {
        if (sessions < PT_MIN_SESSIONS || sessions > PT_MAX_SESSIONS) {
            throw new BusinessException("Packages are 1 to 20 sessions");
        }
        BigDecimal total = PT_SESSION_PRICE.multiply(BigDecimal.valueOf(sessions));
        if (sessions >= PT_BULK_SESSIONS) {
            return applyDiscount(total, PT_BULK_DISCOUNT_PERCENT);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
