package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

/**
 * Requirement #10: guest passes.
 */
public class GuestPassRules {

    public static final int MAX_PER_MONTH = 2;
    public static final int MIN_GUEST_AGE = 16;

    public void validate(boolean memberActive, int usedThisMonth, String guestName, Integer guestAge) {
        if (!memberActive) {
            throw new BusinessException("Only active members can bring guests");
        }
        if (guestName == null || guestName.isBlank()) {
            throw new BusinessException("Guest name is required");
        }
        if (guestAge == null || guestAge < MIN_GUEST_AGE) {
            throw new BusinessException("Guests must be 16 or older");
        }
        if (usedThisMonth >= MAX_PER_MONTH) {
            throw new BusinessException("Monthly guest pass limit (2) reached");
        }
    }
}
