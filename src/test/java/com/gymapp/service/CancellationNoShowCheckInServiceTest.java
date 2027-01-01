package com.gymapp.service;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import com.gymapp.domain.ClassStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.domain.Member;
import com.gymapp.domain.Role;
import com.gymapp.domain.Trainer;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.BookingRepository;
import com.gymapp.repository.GymClassRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.rules.BookingRules;
import com.gymapp.rules.CancellationPolicy;
import com.gymapp.rules.CheckInPolicy;
import com.gymapp.rules.NoShowPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Service tests for Requirements #16 (cancellation fee), #17 (no-shows) and #18 (check-in).
 * The real rule classes are used; only the repositories and the other services are mocked.
 */
@DisplayName("BookingService: cancellation (#16), no-shows (#17) and check-in (#18)")
class CancellationNoShowCheckInServiceTest {

    private static final long MEMBER_ID = 1L;
    private static final long CLASS_ID = 5L;
    private static final long BOOKING_ID = 10L;
    /** Fixed "now": 15 Dec 2026, 10:00 in Amman. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T07:00:00Z"), ZoneId.of("Asia/Amman"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 15, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    private BookingRepository bookingRepository;
    private MemberRepository memberRepository;
    private NotificationService notificationService;
    private BookingService service;
    private Member omar;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        memberRepository = mock(MemberRepository.class);
        notificationService = mock(NotificationService.class);
        service = new BookingService(bookingRepository, mock(GymClassRepository.class), memberRepository,
                mock(MembershipService.class), notificationService, new BookingRules(),
                new CancellationPolicy(), new NoShowPolicy(), new CheckInPolicy(), CLOCK);

        omar = member(MEMBER_ID, "omar@gym.com");
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static Member member(long id, String email) {
        Member member = new Member("Test Member", 30, email, "hash", Role.MEMBER, TODAY.minusYears(1));
        member.setId(id);
        return member;
    }

    private static Booking booking(Member member, LocalDateTime classStart, BookingStatus status) {
        GymClass gymClass = new GymClass("Yoga", new Trainer("Hana"), classStart, 60, 10);
        gymClass.setId(CLASS_ID);
        Booking booking = new Booking(member, gymClass, status, NOW.minusDays(3));
        booking.setId(BOOKING_ID);
        return booking;
    }

    private static void assertRejected(String message, org.junit.jupiter.api.function.Executable action) {
        BusinessException e = assertThrows(BusinessException.class, action);
        assertEquals(message, e.getMessage());
    }

    @Nested
    @DisplayName("Requirement #16: cancellation")
    class Cancellation {

        private Booking given(LocalDateTime classStart, BookingStatus status) {
            Booking booking = booking(omar, classStart, status);
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
            return booking;
        }

        @ParameterizedTest(name = "{0} minutes before class -> {1} JOD")
        @CsvSource({"0, 5.00", "119, 5.00", "120, 2.00", "1440, 2.00", "1441, 0.00"})
        @DisplayName("The right fee is returned and saved on the booking")
        void feeSaved(long minutes, String expectedFee) {
            Booking booking = given(NOW.plusMinutes(minutes), BookingStatus.CONFIRMED);

            BigDecimal fee = service.cancel(MEMBER_ID, BOOKING_ID);

            assertEquals(new BigDecimal(expectedFee), fee);
            assertEquals(new BigDecimal(expectedFee), booking.getFee());
            assertEquals(BookingStatus.CANCELLED, booking.getStatus());
            verify(bookingRepository).save(booking);
        }

        @Test
        @DisplayName("Class already started: rejected, booking unchanged")
        void classStarted() {
            Booking booking = given(NOW.minusMinutes(1), BookingStatus.CONFIRMED);

            assertRejected("Class has already started", () -> service.cancel(MEMBER_ID, BOOKING_ID));

            assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
            verify(bookingRepository, never()).save(any(Booking.class));
        }

        @Test
        @DisplayName("Leaving the waitlist is free, even 1 hour before class")
        void waitlistedIsFree() {
            Booking booking = given(NOW.plusMinutes(60), BookingStatus.WAITLISTED);

            assertEquals(new BigDecimal("0.00"), service.cancel(MEMBER_ID, BOOKING_ID));
            assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        }

        @Test
        @DisplayName("Booking already cancelled: rejected")
        void alreadyCancelled() {
            given(NOW.plusDays(2), BookingStatus.CANCELLED);

            assertRejected("Booking is already cancelled", () -> service.cancel(MEMBER_ID, BOOKING_ID));
        }

        @ParameterizedTest
        @ValueSource(strings = {"ATTENDED", "NO_SHOW"})
        @DisplayName("Attended or no-show booking: rejected")
        void finishedBooking(String status) {
            given(NOW.minusHours(2), BookingStatus.valueOf(status));

            assertRejected("This booking can no longer be cancelled", () -> service.cancel(MEMBER_ID, BOOKING_ID));
        }

        @Test
        @DisplayName("Another member's booking: rejected, booking unchanged")
        void otherMembersBooking() {
            Booking booking = given(NOW.plusDays(2), BookingStatus.CONFIRMED);

            assertRejected("Booking not found", () -> service.cancel(99L, BOOKING_ID));
            assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        }

        @Test
        @DisplayName("Bug fix: class cancelled by the gym -> no fee, nobody promoted")
        void cancelledClassIsFree() {
            Booking booking = given(NOW.plusMinutes(60), BookingStatus.CONFIRMED);
            booking.getGymClass().setStatus(ClassStatus.CANCELLED);

            assertEquals(new BigDecimal("0.00"), service.cancel(MEMBER_ID, BOOKING_ID));

            assertEquals(new BigDecimal("0.00"), booking.getFee());
            assertEquals(BookingStatus.CANCELLED, booking.getStatus());
            verify(bookingRepository, never())
                    .findByGymClass_IdAndStatusOrderByCreatedAtAsc(CLASS_ID, BookingStatus.WAITLISTED);
        }
    }

    @Nested
    @DisplayName("Requirement #17: no-shows")
    class NoShows {

        /** Bookings found by processNoShows: confirmed, and started more than 10 minutes ago. */
        private void givenMissed(Booking... bookings) {
            when(bookingRepository.findByStatusAndGymClass_StartTimeBefore(
                    BookingStatus.CONFIRMED, NOW.minusMinutes(10))).thenReturn(List.of(bookings));
        }

        private void givenNoShowHistory(Booking... bookings) {
            when(bookingRepository.findByMember_IdAndStatus(MEMBER_ID, BookingStatus.NO_SHOW))
                    .thenReturn(List.of(bookings));
        }

        private Booking noShow(int daysAgo) {
            return booking(omar, NOW.minusDays(daysAgo), BookingStatus.NO_SHOW);
        }

        @Test
        @DisplayName("First no-show: booking marked, member not blocked")
        void firstNoShow() {
            Booking missed = booking(omar, NOW.minusHours(1), BookingStatus.CONFIRMED);
            givenMissed(missed);
            givenNoShowHistory(missed);

            assertEquals(1, service.processNoShows());

            assertEquals(BookingStatus.NO_SHOW, missed.getStatus());
            assertNull(omar.getBlockedUntil());
            verify(bookingRepository).save(missed);
        }

        @Test
        @DisplayName("Third no-show in 30 days: blocked for 14 days and notified")
        void thirdNoShowBlocks() {
            Booking missed = booking(omar, NOW.minusHours(1), BookingStatus.CONFIRMED);
            givenMissed(missed);
            givenNoShowHistory(missed, noShow(5), noShow(30));

            service.processNoShows();

            assertEquals(LocalDate.of(2026, 12, 29), omar.getBlockedUntil());
            verify(memberRepository).save(omar);
            verify(notificationService).notify(omar, "Booking blocked until 2026-12-29 after 3 no-shows");
        }

        @Test
        @DisplayName("A no-show from 31 days ago does not count: not blocked")
        void oldNoShowIgnored() {
            Booking missed = booking(omar, NOW.minusHours(1), BookingStatus.CONFIRMED);
            givenMissed(missed);
            givenNoShowHistory(missed, noShow(5), noShow(31));

            service.processNoShows();

            assertNull(omar.getBlockedUntil());
            verify(memberRepository, never()).save(any(Member.class));
        }

        @Test
        @DisplayName("Member already blocked: the block is not extended")
        void existingBlockKept() {
            LocalDate blockedUntil = TODAY.plusDays(3);
            omar.setBlockedUntil(blockedUntil);
            givenMissed(booking(omar, NOW.minusHours(1), BookingStatus.CONFIRMED));
            givenNoShowHistory(noShow(1), noShow(5), noShow(6));

            service.processNoShows();

            assertEquals(blockedUntil, omar.getBlockedUntil());
            verify(memberRepository, never()).save(any(Member.class));
        }

        @Test
        @DisplayName("Bug fix: booking of a cancelled class is not a no-show and does not block")
        void cancelledClassIsNotNoShow() {
            Booking missed = booking(omar, NOW.minusHours(1), BookingStatus.CONFIRMED);
            missed.getGymClass().setStatus(ClassStatus.CANCELLED);
            givenMissed(missed);
            givenNoShowHistory(noShow(1), noShow(5), noShow(6));

            assertEquals(0, service.processNoShows());

            assertNotEquals(BookingStatus.NO_SHOW, missed.getStatus());
            assertNull(omar.getBlockedUntil());
            verify(notificationService, never()).notify(any(Member.class), anyString());
        }
    }

    @Nested
    @DisplayName("Requirement #18: check-in")
    class CheckIn {

        private Booking given(LocalDateTime classStart, BookingStatus status) {
            Booking booking = booking(omar, classStart, status);
            when(bookingRepository.findFirstByMember_IdAndGymClass_IdAndStatusIn(
                    eq(MEMBER_ID), eq(CLASS_ID), anyCollection())).thenReturn(Optional.of(booking));
            return booking;
        }

        @ParameterizedTest(name = "{0} minutes from class start")
        @ValueSource(longs = {-30, 0, 10})
        @DisplayName("Inside the window: booking is ATTENDED and the time is saved")
        void checkedIn(long minutesFromStart) {
            Booking booking = given(NOW.minusMinutes(minutesFromStart), BookingStatus.CONFIRMED);

            service.checkIn(MEMBER_ID, CLASS_ID);

            assertEquals(BookingStatus.ATTENDED, booking.getStatus());
            assertEquals(NOW, booking.getCheckedInAt());
            verify(bookingRepository).save(booking);
        }

        @ParameterizedTest(name = "{0} minutes from class start -> {1}")
        @CsvSource({
                "-31, Check-in opens 30 minutes before class",
                "11, Check-in closed 10 minutes after class start"
        })
        @DisplayName("Outside the window: rejected, booking unchanged")
        void outsideWindow(long minutesFromStart, String message) {
            Booking booking = given(NOW.minusMinutes(minutesFromStart), BookingStatus.CONFIRMED);

            assertRejected(message, () -> service.checkIn(MEMBER_ID, CLASS_ID));

            assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
            verify(bookingRepository, never()).save(any(Booking.class));
        }

        @Test
        @DisplayName("No booking for this class: rejected")
        void noBooking() {
            when(bookingRepository.findFirstByMember_IdAndGymClass_IdAndStatusIn(
                    eq(MEMBER_ID), eq(CLASS_ID), anyCollection())).thenReturn(Optional.empty());

            assertRejected("No booking found for this class", () -> service.checkIn(MEMBER_ID, CLASS_ID));
        }

        @Test
        @DisplayName("Second check-in: rejected")
        void alreadyCheckedIn() {
            given(NOW, BookingStatus.ATTENDED);

            assertRejected("Already checked in", () -> service.checkIn(MEMBER_ID, CLASS_ID));
        }

        @Test
        @DisplayName("Bug fix: cancelled class -> check-in rejected, booking unchanged")
        void cancelledClass() {
            Booking booking = given(NOW, BookingStatus.CONFIRMED);
            booking.getGymClass().setStatus(ClassStatus.CANCELLED);

            assertRejected("This class is no longer available", () -> service.checkIn(MEMBER_ID, CLASS_ID));

            assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        }

        @Test
        @DisplayName("Front desk: email is trimmed and lower-cased before the search")
        void byEmail() {
            Booking booking = given(NOW, BookingStatus.CONFIRMED);
            when(memberRepository.findByEmail("omar@gym.com")).thenReturn(Optional.of(omar));

            service.checkInByEmail("  Omar@GYM.com ", CLASS_ID);

            assertEquals(BookingStatus.ATTENDED, booking.getStatus());
        }

        @Test
        @DisplayName("Front desk: unknown email rejected")
        void unknownEmail() {
            when(memberRepository.findByEmail("nobody@gym.com")).thenReturn(Optional.empty());

            assertRejected("Member not found", () -> service.checkInByEmail("nobody@gym.com", CLASS_ID));
        }
    }
}
