package com.gymapp.rules;

import com.gymapp.domain.PlanType;
import com.gymapp.exception.BusinessException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Requirement #4 (plan start date) and Requirement #7 (renewal window).
 */
public class MembershipRules {

    public static final int MAX_START_DAYS_AHEAD = 30;
    public static final int RENEWAL_OPENS_DAYS_BEFORE = 30;
    public static final int RENEWAL_GRACE_DAYS_AFTER = 60;

    /** Where a renewed membership starts. */
    public enum RenewalStart {
        FROM_OLD_EXPIRY,
        FROM_TODAY
    }

    public void validatePlan(PlanType plan) {
        if (plan == null) {
            throw new BusinessException("Invalid plan type");
        }
    }

    public void validateStartDate(LocalDate start, LocalDate today) {
        if (start == null) {
            throw new BusinessException("Start date is required");
        }
        if (start.isBefore(today)) {
            throw new BusinessException("Start date cannot be in the past");
        }
        if (ChronoUnit.DAYS.between(today, start) > MAX_START_DAYS_AHEAD) {
            throw new BusinessException("Start date must be within the next 30 days");
        }
    }

    public LocalDate expiryFor(LocalDate start, PlanType plan) {
        return start.plusMonths(plan.getMonths());
    }

    /**
     * @param daysUntilExpiry days from today until the current expiry date (negative once expired)
     */
    public RenewalStart checkRenewal(long daysUntilExpiry) {
        if (daysUntilExpiry > RENEWAL_OPENS_DAYS_BEFORE) {
            throw new BusinessException("Renewal opens 30 days before expiry");
        }
        if (daysUntilExpiry < -RENEWAL_GRACE_DAYS_AFTER) {
            throw new BusinessException("Please buy a new membership");
        }
        return daysUntilExpiry >= 0 ? RenewalStart.FROM_OLD_EXPIRY : RenewalStart.FROM_TODAY;
    }
}
