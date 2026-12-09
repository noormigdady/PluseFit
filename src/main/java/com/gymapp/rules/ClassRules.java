package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Requirement #11 (class details) and Requirement #12 (class time and trainer schedule).
 */
public class ClassRules {

    public static final int MIN_CAPACITY = 1;
    public static final int MAX_CAPACITY = 30;
    public static final int MIN_DURATION = 30;
    public static final int MAX_DURATION = 120;
    public static final LocalTime OPENING = LocalTime.of(6, 0);
    public static final LocalTime CLOSING = LocalTime.of(22, 0);

    public void validateDetails(String name, Integer capacity, Integer durationMinutes) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Class name is required");
        }
        if (capacity == null || capacity < MIN_CAPACITY || capacity > MAX_CAPACITY) {
            throw new BusinessException("Capacity must be between 1 and 30");
        }
        if (durationMinutes == null || durationMinutes < MIN_DURATION || durationMinutes > MAX_DURATION) {
            throw new BusinessException("Duration must be 30–120 minutes");
        }
    }

    public void validateTime(LocalDateTime start, int durationMinutes, LocalDateTime now) {
        if (start == null) {
            throw new BusinessException("Start time is required");
        }
        if (start.isBefore(now)) {
            throw new BusinessException("Class date cannot be in the past");
        }
        LocalDateTime end = start.plusMinutes(durationMinutes);
        boolean startsTooEarly = start.toLocalTime().isBefore(OPENING);
        boolean endsNextDay = !end.toLocalDate().equals(start.toLocalDate());
        boolean endsTooLate = end.toLocalTime().isAfter(CLOSING);
        if (startsTooEarly || endsNextDay || endsTooLate) {
            throw new BusinessException("Class must be between 06:00 and 22:00");
        }
    }

    /** Two time ranges overlap when each starts before the other ends. Back-to-back is not an overlap. */
    public boolean overlaps(LocalDateTime aStart, LocalDateTime aEnd, LocalDateTime bStart, LocalDateTime bEnd) {
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }
}
