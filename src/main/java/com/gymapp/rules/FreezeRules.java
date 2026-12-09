package com.gymapp.rules;

import com.gymapp.domain.MembershipState;
import com.gymapp.exception.BusinessException;

/**
 * Requirement #8 (freeze length) and Requirement #9 (freezes per year).
 */
public class FreezeRules {

    public static final int MIN_DAYS = 7;
    public static final int MAX_DAYS = 90;
    public static final int MAX_FREEZES_PER_YEAR = 2;

    public void validate(int days, MembershipState state, int freezesUsedThisYear) {
        if (state == MembershipState.FROZEN) {
            throw new BusinessException("Membership is already frozen");
        }
        if (state != MembershipState.ACTIVE) {
            throw new BusinessException("Only active memberships can be frozen");
        }
        if (days < MIN_DAYS || days > MAX_DAYS) {
            throw new BusinessException("Freeze must be between 7 and 90 days");
        }
        if (!canFreeze(freezesUsedThisYear)) {
            throw new BusinessException("Maximum of 2 freezes per year reached");
        }
    }

    public boolean canFreeze(int freezesUsedThisYear) {
        return freezesUsedThisYear < MAX_FREEZES_PER_YEAR;
    }
}
