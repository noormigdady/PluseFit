package com.gymapp.service;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.repository.BookingRepository;
import com.gymapp.rules.ReportRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Requirement #20: attendance report.
 */
@Service
@Transactional(readOnly = true)
public class ReportService {

    /** Bookings that count as "confirmed" for the attendance rate. */
    static final Set<BookingStatus> COUNTED =
            EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.ATTENDED, BookingStatus.NO_SHOW);

    private final BookingRepository bookingRepository;
    private final ReportRules reportRules;

    public ReportService(BookingRepository bookingRepository, ReportRules reportRules) {
        this.bookingRepository = bookingRepository;
        this.reportRules = reportRules;
    }

    public AttendanceReport attendance(LocalDate start, LocalDate end) {
        reportRules.validateRange(start, end);
        List<Booking> bookings = bookingRepository.findByGymClass_StartTimeBetween(
                start.atStartOfDay(), end.plusDays(1).atStartOfDay().minusNanos(1));

        Map<GymClass, long[]> perClass = new LinkedHashMap<>();
        for (Booking booking : bookings) {
            if (!COUNTED.contains(booking.getStatus())) {
                continue;
            }
            long[] counts = perClass.computeIfAbsent(booking.getGymClass(), c -> new long[2]);
            counts[0]++;
            if (booking.getStatus() == BookingStatus.ATTENDED) {
                counts[1]++;
            }
        }

        List<AttendanceReport.Row> rows = new ArrayList<>();
        long totalBooked = 0;
        long totalAttended = 0;
        for (Map.Entry<GymClass, long[]> entry : perClass.entrySet()) {
            long booked = entry.getValue()[0];
            long attended = entry.getValue()[1];
            totalBooked += booked;
            totalAttended += attended;
            rows.add(new AttendanceReport.Row(entry.getKey().getName(), entry.getKey().getStartTime(),
                    booked, attended, reportRules.attendanceRate(attended, booked)));
        }
        rows.sort(Comparator.comparing(AttendanceReport.Row::startTime));
        return new AttendanceReport(start, end, rows, totalBooked, totalAttended,
                reportRules.attendanceRate(totalAttended, totalBooked));
    }
}
