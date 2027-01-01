package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

/**
 * Requirement #13 (booking window), #14 (booking limits) and #15 (waitlist size).
 */
public class BookingRules {

    public static final long MIN_MINUTES_BEFORE = 60;
    public static final long MAX_MINUTES_BEFORE = 7L * 24 * 60; // 10,080
    public static final int MAX_ACTIVE_BOOKINGS = 5;
    public static final int MAX_WAITLIST = 10;

    public void checkWindow(long minutesUntilStart) {
        if (minutesUntilStart < MIN_MINUTES_BEFORE) {
            throw new BusinessException("Bookings close 1 hour before class");
        }
        if (minutesUntilStart > MAX_MINUTES_BEFORE) {
            throw new BusinessException("Bookings open 7 days before class");
        }
    }

    public void checkMemberLimit(long activeBookings) {
        if (!isUnderMemberLimit(activeBookings)) {
            throw new BusinessException("You can hold at most 5 bookings");
        }
    }

    /** True when the member can hold one more booking. */
    public boolean isUnderMemberLimit(long activeBookings) {
        return activeBookings < MAX_ACTIVE_BOOKINGS;
    }

    public boolean hasSpace(long bookedCount, int capacity) {
        return bookedCount < capacity;
    }

    /** Returns the new member's position on the waitlist (1-based). */
    public int waitlistPosition(long currentWaitlistSize) {
        if (currentWaitlistSize >= MAX_WAITLIST) {
            throw new BusinessException("Waitlist is full");
        }
        return (int) currentWaitlistSize + 1;
    }
}
