package com.gymapp.rules;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Requirement #17: no-show blocking.
 */
public class NoShowPolicy {

    public static final int WINDOW_DAYS = 30;
    public static final int NO_SHOW_LIMIT = 3;
    public static final int BLOCK_DAYS = 14;

    /** Counts no-shows that happened between 0 and 30 days ago. */
    public int countRecent(List<LocalDate> noShowDates, LocalDate today) {
        int count = 0;
        for (LocalDate date : noShowDates) {
            long age = ChronoUnit.DAYS.between(date, today);
            if (age >= 0 && age <= WINDOW_DAYS) {
                count++;
            }
        }
        return count;
    }

    public boolean shouldBlock(int recentNoShows) {
        return recentNoShows >= NO_SHOW_LIMIT;
    }

    public LocalDate blockedUntil(LocalDate today) {
        return today.plusDays(BLOCK_DAYS);
    }

    /** A member is blocked until (not including) the blockedUntil date. */
    public boolean isBlocked(LocalDate blockedUntil, LocalDate today) {
        return blockedUntil != null && today.isBefore(blockedUntil);
    }
}
