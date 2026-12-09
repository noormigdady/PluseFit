package com.gymapp.domain;

import java.math.BigDecimal;

/**
 * Membership plans with their length and price in JOD.
 */
public enum PlanType {
    MONTHLY(1, new BigDecimal("30.00")),
    QUARTERLY(3, new BigDecimal("80.00")),
    ANNUAL(12, new BigDecimal("300.00"));

    private final int months;
    private final BigDecimal price;

    PlanType(int months, BigDecimal price) {
        this.months = months;
        this.price = price;
    }

    public int getMonths() {
        return months;
    }

    public BigDecimal getPrice() {
        return price;
    }

    /** Parses a plan name; returns null for unknown or empty input. */
    public static PlanType fromString(String value) {
        if (value == null) {
            return null;
        }
        for (PlanType plan : values()) {
            if (plan.name().equalsIgnoreCase(value.trim())) {
                return plan;
            }
        }
        return null;
    }
}
