package com.gymapp.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Result of Requirement #20. A null rate means "No data".
 */
public record AttendanceReport(LocalDate start, LocalDate end, List<Row> rows,
                               long totalBooked, long totalAttended, Double overallRate) {

    public record Row(String className, LocalDateTime startTime, long booked, long attended, Double rate) {
    }
}
