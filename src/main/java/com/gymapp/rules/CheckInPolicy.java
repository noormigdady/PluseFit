package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

/**
 * Requirement #18: check-in window.
 */
public class CheckInPolicy {

    public static final long OPENS_MINUTES_BEFORE = 30;
    public static final long CLOSES_MINUTES_AFTER = 10;

    /**
     * @param minutesFromStart minutes between class start and now (negative = before start)
     */
    public void validate(long minutesFromStart) {
        if (minutesFromStart < -OPENS_MINUTES_BEFORE) {
            throw new BusinessException("Check-in opens 30 minutes before class");
        }
        if (minutesFromStart > CLOSES_MINUTES_AFTER) {
            throw new BusinessException("Check-in closed 10 minutes after class start");
        }
    }
}
