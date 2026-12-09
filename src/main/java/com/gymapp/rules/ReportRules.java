package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Requirement #20: attendance report rules.
 */
public class ReportRules {

    public static final int MAX_RANGE_DAYS = 31;

    public void validateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new BusinessException("Both dates are required");
        }
        if (start.isAfter(end)) {
            throw new BusinessException("Start date must not be after end date");
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > MAX_RANGE_DAYS) {
            throw new BusinessException("Report range must be 1 to 31 days");
        }
    }

    /** Attendance rate in percent, one decimal place; null when there were no bookings. */
    public Double attendanceRate(long attended, long booked) {
        if (booked == 0) {
            return null;
        }
        return Math.round(attended * 1000.0 / booked) / 10.0;
    }
}
