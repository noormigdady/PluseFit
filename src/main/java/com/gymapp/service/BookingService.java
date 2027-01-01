package com.gymapp.service;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import com.gymapp.domain.ClassStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.domain.Member;
import com.gymapp.exception.BusinessException;
import com.gymapp.exception.ClassFullException;
import com.gymapp.repository.BookingRepository;
import com.gymapp.repository.GymClassRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.rules.BookingRules;
import com.gymapp.rules.CancellationPolicy;
import com.gymapp.rules.CheckInPolicy;
import com.gymapp.rules.NoShowPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Requirements #13 (booking window), #14 (limits), #15 (waitlist), #16 (cancellation),
 * #17 (no-shows) and #18 (check-in).
 */
@Service
@Transactional
public class BookingService {

    /** Bookings that take a spot in the class. */
    static final Set<BookingStatus> TAKES_SPOT = EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.ATTENDED);
    /** Bookings that stop the member booking the same class again. */
    static final Set<BookingStatus> OPEN_STATUSES =
            EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.WAITLISTED, BookingStatus.ATTENDED);

    private final BookingRepository bookingRepository;
    private final GymClassRepository gymClassRepository;
    private final MemberRepository memberRepository;
    private final MembershipService membershipService;
    private final NotificationService notificationService;
    private final BookingRules bookingRules;
    private final CancellationPolicy cancellationPolicy;
    private final NoShowPolicy noShowPolicy;
    private final CheckInPolicy checkInPolicy;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, GymClassRepository gymClassRepository,
                          MemberRepository memberRepository, MembershipService membershipService,
                          NotificationService notificationService, BookingRules bookingRules,
                          CancellationPolicy cancellationPolicy, NoShowPolicy noShowPolicy,
                          CheckInPolicy checkInPolicy, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.gymClassRepository = gymClassRepository;
        this.memberRepository = memberRepository;
        this.membershipService = membershipService;
        this.notificationService = notificationService;
        this.bookingRules = bookingRules;
        this.cancellationPolicy = cancellationPolicy;
        this.noShowPolicy = noShowPolicy;
        this.checkInPolicy = checkInPolicy;
        this.clock = clock;
    }

    // ---------- Requirements #13 and #14 ----------

    public Booking book(Long memberId, Long classId) {
        LocalDateTime now = LocalDateTime.now(clock);
        GymClass gymClass = findOpenClass(classId);
        Member member = checkMemberCanBook(memberId, classId);

        bookingRules.checkWindow(ChronoUnit.MINUTES.between(now, gymClass.getStartTime()));
        bookingRules.checkMemberLimit(bookingRepository.countByMember_IdAndStatusAndGymClass_StartTimeAfter(
                memberId, BookingStatus.CONFIRMED, now));
        long booked = bookingRepository.countByGymClass_IdAndStatusIn(classId, TAKES_SPOT);
        if (!bookingRules.hasSpace(booked, gymClass.getCapacity())) {
            throw new ClassFullException();
        }
        return bookingRepository.save(new Booking(member, gymClass, BookingStatus.CONFIRMED, now));
    }

    // ---------- Requirement #15 ----------

    /** Adds the member to the class waitlist and returns their position. */
    public int joinWaitlist(Long memberId, Long classId) {
        LocalDateTime now = LocalDateTime.now(clock);
        GymClass gymClass = findOpenClass(classId);
        if (!gymClass.getStartTime().isAfter(now)) {
            throw new BusinessException("Class has already started");
        }
        Member member = checkMemberCanBook(memberId, classId);
        long booked = bookingRepository.countByGymClass_IdAndStatusIn(classId, TAKES_SPOT);
        if (bookingRules.hasSpace(booked, gymClass.getCapacity())) {
            throw new BusinessException("Class has free spots, book directly");
        }
        int position = bookingRules.waitlistPosition(
                bookingRepository.countByGymClass_IdAndStatus(classId, BookingStatus.WAITLISTED));
        bookingRepository.save(new Booking(member, gymClass, BookingStatus.WAITLISTED, now));
        return position;
    }

    // ---------- Requirement #16 ----------

    /** Cancels a booking and returns the fee charged. */
    public BigDecimal cancel(Long memberId, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .filter(b -> b.getMember().getId().equals(memberId))
                .orElseThrow(() -> new BusinessException("Booking not found"));
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException("Booking is already cancelled");
        }
        if (booking.getStatus() == BookingStatus.WAITLISTED) {
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setFee(CancellationPolicy.FREE);
            bookingRepository.save(booking);
            return CancellationPolicy.FREE;
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessException("This booking can no longer be cancelled");
        }
        if (isClassCancelled(booking)) {
            // The gym cancelled the class: no fee, and nobody to promote.
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setFee(CancellationPolicy.FREE);
            bookingRepository.save(booking);
            return CancellationPolicy.FREE;
        }
        long minutes = ChronoUnit.MINUTES.between(LocalDateTime.now(clock), booking.getGymClass().getStartTime());
        BigDecimal fee = cancellationPolicy.fee(minutes);
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setFee(fee);
        bookingRepository.save(booking);
        promoteFromWaitlist(booking.getGymClass());
        return fee;
    }

    /**
     * Gives a freed spot to the first member on the waitlist who can still book.
     * Members who cannot (blocked, no active membership, 5 bookings) are skipped and keep their place.
     */
    void promoteFromWaitlist(GymClass gymClass) {
        List<Booking> waitlist = bookingRepository.findByGymClass_IdAndStatusOrderByCreatedAtAsc(
                gymClass.getId(), BookingStatus.WAITLISTED);
        for (Booking next : waitlist) {
            if (canBePromoted(next.getMember())) {
                next.setStatus(BookingStatus.CONFIRMED);
                bookingRepository.save(next);
                notificationService.notify(next.getMember(),
                        "A spot opened in " + gymClass.getName() + ". Your booking is confirmed.");
                return;
            }
        }
    }

    private boolean canBePromoted(Member member) {
        LocalDateTime now = LocalDateTime.now(clock);
        return !noShowPolicy.isBlocked(member.getBlockedUntil(), now.toLocalDate())
                && membershipService.isActive(member.getId())
                && bookingRules.isUnderMemberLimit(
                        bookingRepository.countByMember_IdAndStatusAndGymClass_StartTimeAfter(
                                member.getId(), BookingStatus.CONFIRMED, now));
    }

    // ---------- Requirement #17 ----------

    /**
     * Marks confirmed bookings as NO_SHOW once the check-in window has closed,
     * then blocks members who reach the no-show limit. Bookings of cancelled classes are skipped.
     * Returns how many bookings were marked.
     */
    public int processNoShows() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        List<Booking> missed = bookingRepository.findByStatusAndGymClass_StartTimeBefore(
                        BookingStatus.CONFIRMED, now.minusMinutes(CheckInPolicy.CLOSES_MINUTES_AFTER))
                .stream()
                .filter(booking -> !isClassCancelled(booking))
                .toList();
        Set<Member> affected = new LinkedHashSet<>();
        for (Booking booking : missed) {
            booking.setStatus(BookingStatus.NO_SHOW);
            bookingRepository.save(booking);
            affected.add(booking.getMember());
        }
        for (Member member : affected) {
            applyNoShowBlock(member, today);
        }
        return missed.size();
    }

    void applyNoShowBlock(Member member, LocalDate today) {
        if (noShowPolicy.isBlocked(member.getBlockedUntil(), today)) {
            return;
        }
        List<LocalDate> noShowDates = bookingRepository.findByMember_IdAndStatus(member.getId(), BookingStatus.NO_SHOW)
                .stream()
                .map(b -> b.getGymClass().getStartTime().toLocalDate())
                .toList();
        if (noShowPolicy.shouldBlock(noShowPolicy.countRecent(noShowDates, today))) {
            LocalDate until = noShowPolicy.blockedUntil(today);
            member.setBlockedUntil(until);
            memberRepository.save(member);
            notificationService.notify(member, "Booking blocked until " + until + " after 3 no-shows");
        }
    }

    // ---------- Requirement #18 ----------

    public Booking checkIn(Long memberId, Long classId) {
        Booking booking = bookingRepository.findFirstByMember_IdAndGymClass_IdAndStatusIn(memberId, classId,
                        EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.ATTENDED))
                .orElseThrow(() -> new BusinessException("No booking found for this class"));
        if (booking.getStatus() == BookingStatus.ATTENDED) {
            throw new BusinessException("Already checked in");
        }
        if (isClassCancelled(booking)) {
            throw new BusinessException("This class is no longer available");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        checkInPolicy.validate(ChronoUnit.MINUTES.between(booking.getGymClass().getStartTime(), now));
        booking.setStatus(BookingStatus.ATTENDED);
        booking.setCheckedInAt(now);
        return bookingRepository.save(booking);
    }

    /** Front-desk check-in by member email. */
    public Booking checkInByEmail(String email, Long classId) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        Member member = memberRepository.findByEmail(normalized)
                .orElseThrow(() -> new BusinessException("Member not found"));
        return checkIn(member.getId(), classId);
    }

    // ---------- queries ----------

    @Transactional(readOnly = true)
    public List<Booking> memberBookings(Long memberId) {
        return bookingRepository.findByMember_IdOrderByCreatedAtDesc(memberId);
    }

    @Transactional(readOnly = true)
    public long bookedCount(Long classId) {
        return bookingRepository.countByGymClass_IdAndStatusIn(classId, TAKES_SPOT);
    }

    @Transactional(readOnly = true)
    public long waitlistCount(Long classId) {
        return bookingRepository.countByGymClass_IdAndStatus(classId, BookingStatus.WAITLISTED);
    }

    // ---------- helpers ----------

    private boolean isClassCancelled(Booking booking) {
        return booking.getGymClass().getStatus() == ClassStatus.CANCELLED;
    }

    private GymClass findOpenClass(Long classId) {
        GymClass gymClass = gymClassRepository.findById(classId)
                .orElseThrow(() -> new BusinessException("Class not found"));
        if (gymClass.getStatus() == ClassStatus.CANCELLED) {
            throw new BusinessException("This class is no longer available");
        }
        return gymClass;
    }

    /** Checks block, membership and duplicates; returns the member. */
    private Member checkMemberCanBook(Long memberId, Long classId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException("Member not found"));
        if (noShowPolicy.isBlocked(member.getBlockedUntil(), LocalDate.now(clock))) {
            throw new BusinessException("Booking blocked until " + member.getBlockedUntil());
        }
        if (!membershipService.isActive(memberId)) {
            throw new BusinessException("Active membership required");
        }
        if (bookingRepository.findFirstByMember_IdAndGymClass_IdAndStatusIn(memberId, classId, OPEN_STATUSES)
                .isPresent()) {
            throw new BusinessException("You already booked this class");
        }
        return member;
    }
}
