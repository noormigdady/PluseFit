package com.gymapp.service;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.domain.Trainer;
import com.gymapp.repository.BookingRepository;
import com.gymapp.rules.ReportRules;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportServiceTest {

    private BookingRepository bookingRepository;
    private ReportService reportService;

    private final LocalDate start = LocalDate.of(2026, 12, 1);
    private final LocalDate end = LocalDate.of(2026, 12, 7);

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);

        reportService = new ReportService(
                bookingRepository,
                new ReportRules()
        );
    }

    private GymClass createClass(String name, LocalDateTime time) {
        Trainer trainer = mock(Trainer.class);

        return new GymClass(
                name,
                trainer,
                time,
                60,
                20
        );
    }

    private Booking createBooking(
            GymClass gymClass,
            BookingStatus status
    ) {
        return new Booking(
                null,
                gymClass,
                status,
                start.atTime(9, 0)
        );
    }

    @Test
    void generateReportSuccessfully() {
        GymClass gymClass = createClass(
                "Yoga",
                start.atTime(10, 0)
        );

        when(bookingRepository.findByGymClass_StartTimeBetween(
                any(), any()
        )).thenReturn(List.of(
                createBooking(gymClass, BookingStatus.CONFIRMED),
                createBooking(gymClass, BookingStatus.ATTENDED),
                createBooking(gymClass, BookingStatus.ATTENDED),
                createBooking(gymClass, BookingStatus.NO_SHOW)
        ));

        AttendanceReport report =
                reportService.attendance(start, end);

        assertEquals(4, report.totalBooked());
        assertEquals(2, report.totalAttended());
        assertEquals(50.0, report.overallRate());

        assertEquals(1, report.rows().size());
        assertEquals("Yoga", report.rows().get(0).className());
        assertEquals(4, report.rows().get(0).booked());
        assertEquals(2, report.rows().get(0).attended());
        assertEquals(50.0, report.rows().get(0).rate());
    }

    @Test
    void excludeCancelledAndWaitlistedBookings() {
        GymClass gymClass = createClass(
                "Fitness",
                start.atTime(11, 0)
        );

        when(bookingRepository.findByGymClass_StartTimeBetween(
                any(), any()
        )).thenReturn(List.of(
                createBooking(gymClass, BookingStatus.CONFIRMED),
                createBooking(gymClass, BookingStatus.ATTENDED),
                createBooking(gymClass, BookingStatus.CANCELLED),
                createBooking(gymClass, BookingStatus.WAITLISTED)
        ));

        AttendanceReport report =
                reportService.attendance(start, end);

        assertEquals(2, report.totalBooked());
        assertEquals(1, report.totalAttended());
        assertEquals(50.0, report.overallRate());
    }

    @Test
    void generateEmptyReportWhenNoBookingsExist() {
        when(bookingRepository.findByGymClass_StartTimeBetween(
                any(), any()
        )).thenReturn(List.of());

        AttendanceReport report =
                reportService.attendance(start, end);

        assertEquals(0, report.totalBooked());
        assertEquals(0, report.totalAttended());
        assertNull(report.overallRate());
        assertTrue(report.rows().isEmpty());
    }

    @Test
    void calculateAttendanceRateWithOneDecimalPlace() {
        GymClass gymClass = createClass(
                "Boxing",
                start.atTime(12, 0)
        );

        when(bookingRepository.findByGymClass_StartTimeBetween(
                any(), any()
        )).thenReturn(List.of(
                createBooking(gymClass, BookingStatus.ATTENDED),
                createBooking(gymClass, BookingStatus.CONFIRMED),
                createBooking(gymClass, BookingStatus.CONFIRMED)
        ));

        AttendanceReport report =
                reportService.attendance(start, end);

        assertEquals(33.3, report.overallRate());
    }

    @Test
    void sortClassesByStartTime() {
        GymClass lateClass = createClass(
                "Late Class",
                start.atTime(15, 0)
        );

        GymClass earlyClass = createClass(
                "Early Class",
                start.atTime(9, 0)
        );

        when(bookingRepository.findByGymClass_StartTimeBetween(
                any(), any()
        )).thenReturn(List.of(
                createBooking(lateClass, BookingStatus.ATTENDED),
                createBooking(earlyClass, BookingStatus.ATTENDED)
        ));

        AttendanceReport report =
                reportService.attendance(start, end);

        assertEquals(2, report.rows().size());
        assertEquals("Early Class", report.rows().get(0).className());
        assertEquals("Late Class", report.rows().get(1).className());
    }

    @Test
    void rejectNullStartDate() {
        assertThrows(
                RuntimeException.class,
                () -> reportService.attendance(null, end)
        );

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectNullEndDate() {
        assertThrows(
                RuntimeException.class,
                () -> reportService.attendance(start, null)
        );

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectStartDateAfterEndDate() {
        assertThrows(
                RuntimeException.class,
                () -> reportService.attendance(
                        end,
                        start
                )
        );

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void acceptReportRangeOfExactly31Days() {
        LocalDate rangeEnd = start.plusDays(30);

        when(bookingRepository.findByGymClass_StartTimeBetween(
                any(), any()
        )).thenReturn(List.of());

        assertDoesNotThrow(
                () -> reportService.attendance(start, rangeEnd)
        );
    }

    @Test
    void rejectReportRangeOf32Days() {
        LocalDate rangeEnd = start.plusDays(31);

        assertThrows(
                RuntimeException.class,
                () -> reportService.attendance(start, rangeEnd)
        );

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void verifyRepositoryReceivesCorrectDateRange() {
        when(bookingRepository.findByGymClass_StartTimeBetween(
                any(), any()
        )).thenReturn(List.of());

        reportService.attendance(start, end);

        verify(bookingRepository).findByGymClass_StartTimeBetween(
                start.atStartOfDay(),
                end.plusDays(1).atStartOfDay().minusNanos(1)
        );
    }
}