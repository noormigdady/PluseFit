
package com.gymapp.service;

import com.gymapp.domain.*;
import com.gymapp.exception.*;
import com.gymapp.repository.*;
import com.gymapp.rules.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private GymClassRepository gymClassRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MembershipService membershipService;

    @Mock
    private NotificationService notificationService;

    private final BookingRules bookingRules = new BookingRules();

    @Mock
    private CancellationPolicy cancellationPolicy;

    @Mock
    private NoShowPolicy noShowPolicy;

    @Mock
    private CheckInPolicy checkInPolicy;

    private BookingService service;

    private Clock clock;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(
            Instant.parse("2026-12-31T10:00:00Z"),
            ZoneId.of("Asia/Amman")
        );

        service = new BookingService(
            bookingRepository,
            gymClassRepository,
            memberRepository,
            membershipService,
            notificationService,
            bookingRules,
            cancellationPolicy,
            noShowPolicy,
            checkInPolicy,
            clock
        );
    }

    @Test
    void bookingRejectedWhenTooLate() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStartTime())
                .thenReturn(java.time.LocalDateTime.now(clock).plusMinutes(59));
        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(true);

        when(bookingRepository
                .findFirstByMember_IdAndGymClass_IdAndStatusIn(
                        eq(1L), eq(1L), anySet()))
                .thenReturn(java.util.Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.book(1L, 1L)
        );

        assertEquals("Bookings close 1 hour before class", exception.getMessage());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    @Test
    void bookingRejectedWhenClassIsFull() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(gymClass.getStartTime())
                .thenReturn(java.time.LocalDateTime.now(clock).plusHours(2));

        when(gymClass.getCapacity()).thenReturn(10);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(true);

        when(bookingRepository
                .findFirstByMember_IdAndGymClass_IdAndStatusIn(
                        eq(1L), eq(1L), anySet()))
                .thenReturn(java.util.Optional.empty());

        when(bookingRepository
                .countByGymClass_IdAndStatusIn(eq(1L), anySet()))
                .thenReturn(10L);

        assertThrows(
                ClassFullException.class,
                () -> service.book(1L, 1L)
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    @Test
    void bookingAddedToWaitlistWhenClassIsFull() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(gymClass.getStartTime())
                .thenReturn(LocalDateTime.now(clock).plusMinutes(1));

        when(gymClass.getCapacity()).thenReturn(10);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(true);

        when(bookingRepository
                .findFirstByMember_IdAndGymClass_IdAndStatusIn(
                        eq(1L), eq(1L), anySet()))
                .thenReturn(java.util.Optional.empty());

        when(bookingRepository
                .countByGymClass_IdAndStatusIn(eq(1L), anySet()))
                .thenReturn(10L);

        when(bookingRepository
                .countByGymClass_IdAndStatus(
                        eq(1L), eq(BookingStatus.WAITLISTED)))
                .thenReturn(0L);

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        int position = service.joinWaitlist(1L, 1L);

        assertEquals(1, position);

        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void bookingRejectedWhenMemberIsBlocked() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(member.getBlockedUntil())
                .thenReturn(java.time.LocalDate.now(clock).plusDays(1));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> service.book(1L, 1L)
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    @Test
    void bookingRejectedWhenMembershipIsInactive() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(member.getBlockedUntil())
                .thenReturn(java.time.LocalDate.now(clock).minusDays(1));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.book(1L, 1L)
        );

        assertEquals("Active membership required", exception.getMessage());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    @Test
    void bookingRejectedWhenMemberAlreadyBookedClass() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);
        Booking existingBooking = mock(Booking.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(member.getBlockedUntil())
                .thenReturn(java.time.LocalDate.now(clock).minusDays(1));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(true);

        when(bookingRepository
                .findFirstByMember_IdAndGymClass_IdAndStatusIn(
                        eq(1L), eq(1L), anySet()))
                .thenReturn(java.util.Optional.of(existingBooking));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.book(1L, 1L)
        );

        assertEquals("You already booked this class", exception.getMessage());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    @Test
    void bookingRejectedWhenMemberLimitReached() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        java.time.LocalDateTime now =
                java.time.LocalDateTime.now(clock);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(gymClass.getStartTime())
                .thenReturn(now.plusHours(2));

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(true);

        when(bookingRepository
                .findFirstByMember_IdAndGymClass_IdAndStatusIn(
                        eq(1L), eq(1L), anySet()))
                .thenReturn(java.util.Optional.empty());

        when(bookingRepository
                .countByMember_IdAndStatusAndGymClass_StartTimeAfter(
                        eq(1L),
                        eq(BookingStatus.CONFIRMED),
                        any()))
                .thenReturn(5L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.book(1L, 1L)
        );

        assertEquals("You can hold at most 5 bookings", exception.getMessage());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    // Requirement #13: Successful Booking

    @Test
    void bookingSuccessfully() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(gymClass.getStartTime())
                .thenReturn(java.time.LocalDateTime.now(clock).plusHours(2));

        when(gymClass.getCapacity()).thenReturn(10);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(true);

        when(bookingRepository
                .findFirstByMember_IdAndGymClass_IdAndStatusIn(
                        eq(1L), eq(1L), anySet()))
                .thenReturn(java.util.Optional.empty());

        when(bookingRepository
                .countByGymClass_IdAndStatusIn(eq(1L), anySet()))
                .thenReturn(4L);

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Booking result = service.book(1L, 1L);

        assertNotNull(result);
        assertEquals(BookingStatus.CONFIRMED, result.getStatus());

        verify(bookingRepository).save(any(Booking.class));
    }

    // Requirement #15: Reject waitlist when class has space

    @Test
    void waitlistRejectedWhenClassHasSpace() {

        GymClass gymClass = mock(GymClass.class);
        Member member = mock(Member.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.SCHEDULED);

        when(gymClass.getStartTime())
                .thenReturn(LocalDateTime.now(clock).plusMinutes(1));

        when(gymClass.getCapacity()).thenReturn(10);

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(member));

        when(noShowPolicy.isBlocked(any(), any()))
                .thenReturn(false);

        when(membershipService.isActive(1L))
                .thenReturn(true);

        when(bookingRepository
                .findFirstByMember_IdAndGymClass_IdAndStatusIn(
                        eq(1L), eq(1L), anySet()))
                .thenReturn(java.util.Optional.empty());

        when(bookingRepository
                .countByGymClass_IdAndStatusIn(eq(1L), anySet()))
                .thenReturn(4L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.joinWaitlist(1L, 1L)
        );

        assertEquals(
                "Class has free spots, book directly",
                exception.getMessage()
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    // Requirement #15: Promote first waitlisted member

    @Test
    void firstWaitlistedMemberIsPromoted() {

        GymClass gymClass = mock(GymClass.class);
        Booking firstBooking = mock(Booking.class);
        Booking secondBooking = mock(Booking.class);
        Member member = mock(Member.class);

        when(gymClass.getId()).thenReturn(1L);
        when(gymClass.getName()).thenReturn("Yoga");

        when(firstBooking.getMember()).thenReturn(member);
        when(member.getId()).thenReturn(1L);
        when(membershipService.isActive(1L)).thenReturn(true);

        when(bookingRepository
                .findByGymClass_IdAndStatusOrderByCreatedAtAsc(
                        1L, BookingStatus.WAITLISTED))
                .thenReturn(java.util.List.of(
                        firstBooking, secondBooking));

        service.promoteFromWaitlist(gymClass);

        verify(firstBooking).setStatus(BookingStatus.CONFIRMED);

        verify(bookingRepository).save(firstBooking);

        verify(notificationService).notify(member,
                "A spot opened in Yoga. Your booking is confirmed.");

        verify(secondBooking, never())
                .setStatus(BookingStatus.CONFIRMED);

        verify(bookingRepository, never())
                .save(secondBooking);
    }
        // Requirement #13: Reject unknown class
    @Test
    void bookingRejectedWhenClassNotFound() {
        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.book(1L, 1L)
        );

        assertEquals("Class not found", exception.getMessage());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    // Requirement #13: Reject cancelled class
    @Test
    void bookingRejectedWhenClassIsCancelled() {
        GymClass gymClass = mock(GymClass.class);

        when(gymClassRepository.findById(1L))
                .thenReturn(java.util.Optional.of(gymClass));

        when(gymClass.getStatus())
                .thenReturn(ClassStatus.CANCELLED);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.book(1L, 1L)
        );

        assertEquals(
                "This class is no longer available",
                exception.getMessage()
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    // Requirement #15: Empty waitlist
    @Test
    void emptyWaitlistDoesNotPromoteAnyone() {
        GymClass gymClass = mock(GymClass.class);

        when(gymClass.getId()).thenReturn(1L);

        when(bookingRepository
                .findByGymClass_IdAndStatusOrderByCreatedAtAsc(
                        1L, BookingStatus.WAITLISTED))
                .thenReturn(java.util.List.of());

        service.promoteFromWaitlist(gymClass);

        verify(bookingRepository, never())
                .save(any(Booking.class));

        verifyNoInteractions(notificationService);
    }

    // Requirement #15: Waitlist closes when the class starts
    @ParameterizedTest(name = "{0} minutes after class start")
    @ValueSource(longs = {0, 1, 120})
    void waitlistRejectedWhenClassHasStarted(long minutesAfterStart) {
        GymClass gymClass = yoga(LocalDateTime.now(clock).minusMinutes(minutesAfterStart));

        when(gymClassRepository.findById(5L))
                .thenReturn(java.util.Optional.of(gymClass));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.joinWaitlist(1L, 5L)
        );

        assertEquals("Class has already started", exception.getMessage());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    // Requirements #14 and #15: Members who can no longer book are not promoted

    @Test
    void promotionSkipsMemberWithFiveBookings() {
        Booking first = waitlisted(1L);
        Booking second = waitlisted(2L);
        when(membershipService.isActive(1L)).thenReturn(true);
        when(membershipService.isActive(2L)).thenReturn(true);
        givenActiveBookings(1L, 5L);
        givenActiveBookings(2L, 4L);

        promote(first, second);

        assertOnlySecondPromoted(first, second);
    }

    @Test
    void promotionSkipsBlockedMember() {
        Booking first = waitlisted(1L);
        Booking second = waitlisted(2L);
        LocalDate today = LocalDate.now(clock);
        first.getMember().setBlockedUntil(today.plusDays(3));
        when(noShowPolicy.isBlocked(today.plusDays(3), today)).thenReturn(true);
        when(noShowPolicy.isBlocked(null, today)).thenReturn(false);
        when(membershipService.isActive(2L)).thenReturn(true);

        promote(first, second);

        assertOnlySecondPromoted(first, second);
    }

    @Test
    void promotionSkipsMemberWithoutActiveMembership() {
        Booking first = waitlisted(1L);
        Booking second = waitlisted(2L);
        when(membershipService.isActive(1L)).thenReturn(false);
        when(membershipService.isActive(2L)).thenReturn(true);

        promote(first, second);

        assertOnlySecondPromoted(first, second);
    }

    @Test
    void nobodyIsPromotedWhenNoWaitingMemberCanBook() {
        Booking only = waitlisted(1L);
        when(membershipService.isActive(1L)).thenReturn(false);

        promote(only);

        assertEquals(BookingStatus.WAITLISTED, only.getStatus());
        verify(bookingRepository, never()).save(any(Booking.class));
        verifyNoInteractions(notificationService);
    }

    private GymClass yoga(LocalDateTime start) {
        GymClass gymClass = new GymClass("Yoga", new Trainer("Hana"), start, 60, 10);
        gymClass.setId(5L);
        return gymClass;
    }

    private Booking waitlisted(long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        Member member = new Member("Test Member", 30, "member" + memberId + "@gym.com", "hash",
                Role.MEMBER, now.toLocalDate());
        member.setId(memberId);
        return new Booking(member, yoga(now.plusDays(1)), BookingStatus.WAITLISTED, now);
    }

    private void givenActiveBookings(long memberId, long count) {
        when(bookingRepository.countByMember_IdAndStatusAndGymClass_StartTimeAfter(
                memberId, BookingStatus.CONFIRMED, LocalDateTime.now(clock)))
                .thenReturn(count);
    }

    private void promote(Booking... waitlist) {
        when(bookingRepository.findByGymClass_IdAndStatusOrderByCreatedAtAsc(5L, BookingStatus.WAITLISTED))
                .thenReturn(List.of(waitlist));
        service.promoteFromWaitlist(waitlist[0].getGymClass());
    }

    private void assertOnlySecondPromoted(Booking first, Booking second) {
        assertEquals(BookingStatus.WAITLISTED, first.getStatus());
        assertEquals(BookingStatus.CONFIRMED, second.getStatus());
        verify(bookingRepository).save(second);
        verify(bookingRepository, never()).save(first);
        verify(notificationService).notify(second.getMember(),
                "A spot opened in Yoga. Your booking is confirmed.");
    }
}
