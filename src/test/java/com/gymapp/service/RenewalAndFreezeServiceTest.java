package com.gymapp.service;

import com.gymapp.domain.FreezeRecord;
import com.gymapp.domain.Member;
import com.gymapp.domain.Membership;
import com.gymapp.domain.MembershipState;
import com.gymapp.domain.PlanType;
import com.gymapp.domain.Role;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.FreezeRecordRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.repository.MembershipRepository;
import com.gymapp.repository.PaymentRepository;
import com.gymapp.rules.FreezeRules;
import com.gymapp.rules.MembershipRules;
import com.gymapp.rules.PaymentValidator;
import com.gymapp.rules.PricingRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Service tests for Requirements #6, #7 (renewal) and #8, #9 (freezing).
 * They check that MembershipService uses the rules correctly inside the app:
 * the discounted price and new dates of a renewal, and the new expiry date and
 * yearly freeze count of a freeze. The real rule classes are used; only the
 * database repositories are replaced with Mockito mocks.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("MembershipService: renewal (#6, #7) and freezing (#8, #9)")
class RenewalAndFreezeServiceTest {

    private static final long MEMBER_ID = 1L;
    /** Fixed "today": 29 Dec 2026, 10:00 in Amman. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-29T07:00:00Z"), ZoneId.of("Asia/Amman"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    @Mock
    private MembershipRepository membershipRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private FreezeRecordRepository freezeRecordRepository;
    @Mock
    private MemberRepository memberRepository;

    private MembershipService service;
    private Member sara;

    @BeforeEach
    void setUp() {
        service = new MembershipService(membershipRepository, paymentRepository, freezeRecordRepository,
                memberRepository, new MembershipRules(), new PaymentValidator(), new PricingRules(),
                new FreezeRules(), CLOCK);
        sara = new Member("Sara Khalil", 28, "sara@gym.com", "hash", Role.MEMBER, TODAY.minusMonths(5));
        sara.setId(MEMBER_ID);
        when(memberRepository.findById(MEMBER_ID)).thenReturn(Optional.of(sara));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    /** A paid membership of Sara's. */
    private Membership paid(PlanType plan, LocalDate start, LocalDate expiry) {
        Membership membership = new Membership(sara, plan, start, expiry, plan.getPrice());
        membership.setPaid(true);
        return membership;
    }

    private void givenPaidMemberships(Membership... memberships) {
        when(membershipRepository.findByMember_IdAndPaidTrue(MEMBER_ID)).thenReturn(List.of(memberships));
    }

    private void givenFreezesUsedThisYear(long count) {
        when(freezeRecordRepository.countByMember_IdAndStartDateAfter(eq(MEMBER_ID), any(LocalDate.class)))
                .thenReturn(count);
    }

    private void assertRejected(String message, org.junit.jupiter.api.function.Executable action) {
        BusinessException e = assertThrows(BusinessException.class, action);
        assertEquals(message, e.getMessage());
    }

    @Nested
    @Tag("requirement-6")
    @Tag("requirement-7")
    @DisplayName("Renewal: discount and new dates")
    class Renewal {

        @Test
        @DisplayName("S-1: 24-month member renews ANNUAL 10 days before expiry -> 270.00 JOD, 10%, starts on old expiry")
        void loyalAnnualRenewal() {
            sara.setMemberSince(TODAY.minusMonths(24));
            givenPaidMemberships(paid(PlanType.ANNUAL, TODAY.minusMonths(12).plusDays(10), TODAY.plusDays(10)));

            Membership renewal = service.renew(MEMBER_ID, PlanType.ANNUAL);

            assertAll(
                    () -> assertEquals(new BigDecimal("270.00"), renewal.getPrice()),
                    () -> assertEquals(10, renewal.getDiscountPercent()),
                    () -> assertEquals(LocalDate.of(2027, 1, 8), renewal.getStartDate()),
                    () -> assertEquals(LocalDate.of(2028, 1, 8), renewal.getExpiryDate()),
                    () -> assertTrue(renewal.isRenewal()),
                    () -> assertFalse(renewal.isPaid())
            );
            verify(membershipRepository).save(renewal);
        }

        @Test
        @DisplayName("S-2: 18-month member renews MONTHLY -> 28.50 JOD, 5%")
        void fivePercentRenewal() {
            sara.setMemberSince(TODAY.minusMonths(18));
            givenPaidMemberships(paid(PlanType.MONTHLY, TODAY.minusDays(20), TODAY.plusDays(10)));

            Membership renewal = service.renew(MEMBER_ID, PlanType.MONTHLY);

            assertAll(
                    () -> assertEquals(new BigDecimal("28.50"), renewal.getPrice()),
                    () -> assertEquals(5, renewal.getDiscountPercent()),
                    () -> assertEquals(LocalDate.of(2027, 2, 8), renewal.getExpiryDate())
            );
        }

        @Test
        @DisplayName("S-3: 5-month member renews MONTHLY -> 30.00 JOD, no discount")
        void noDiscountRenewal() {
            givenPaidMemberships(paid(PlanType.MONTHLY, TODAY.minusDays(20), TODAY.plusDays(10)));

            Membership renewal = service.renew(MEMBER_ID, PlanType.MONTHLY);

            assertAll(
                    () -> assertEquals(new BigDecimal("30.00"), renewal.getPrice()),
                    () -> assertEquals(0, renewal.getDiscountPercent())
            );
        }

        @Test
        @DisplayName("S-4: membership expired 20 days ago -> new period starts today")
        void expiredRenewsFromToday() {
            givenPaidMemberships(paid(PlanType.MONTHLY, TODAY.minusDays(51), TODAY.minusDays(20)));

            Membership renewal = service.renew(MEMBER_ID, PlanType.MONTHLY);

            assertAll(
                    () -> assertEquals(TODAY, renewal.getStartDate()),
                    () -> assertEquals(LocalDate.of(2027, 1, 29), renewal.getExpiryDate())
            );
        }

        @Test
        @DisplayName("S-5: expires in 45 days -> Renewal opens 30 days before expiry, nothing saved")
        void tooEarly() {
            givenPaidMemberships(paid(PlanType.QUARTERLY, TODAY.minusDays(45), TODAY.plusDays(45)));
            assertRejected("Renewal opens 30 days before expiry", () -> service.renew(MEMBER_ID, PlanType.MONTHLY));
            verify(membershipRepository, never()).save(any());
        }

        @Test
        @DisplayName("S-6: expired 90 days ago -> Please buy a new membership")
        void tooLate() {
            givenPaidMemberships(paid(PlanType.MONTHLY, TODAY.minusDays(121), TODAY.minusDays(90)));
            assertRejected("Please buy a new membership", () -> service.renew(MEMBER_ID, PlanType.MONTHLY));
        }

        @Test
        @DisplayName("S-7: member has never paid for a plan -> No membership to renew")
        void nothingToRenew() {
            assertRejected("No membership to renew. Please buy a plan",
                    () -> service.renew(MEMBER_ID, PlanType.MONTHLY));
        }

        @Test
        @DisplayName("S-8: several paid memberships -> renewal starts after the latest expiry")
        void usesLatestExpiry() {
            givenPaidMemberships(
                    paid(PlanType.MONTHLY, TODAY.minusMonths(3), TODAY.minusMonths(2)),
                    paid(PlanType.MONTHLY, TODAY.minusDays(20), TODAY.plusDays(10)));

            assertEquals(TODAY.plusDays(10), service.renew(MEMBER_ID, PlanType.MONTHLY).getStartDate());
        }

        @Test
        @DisplayName("S-9: an older unpaid renewal is replaced by the new one")
        void replacesUnpaidRenewal() {
            givenPaidMemberships(paid(PlanType.MONTHLY, TODAY.minusDays(20), TODAY.plusDays(10)));
            List<Membership> unpaid = List.of(new Membership(sara, PlanType.MONTHLY, TODAY.plusDays(10),
                    TODAY.plusDays(41), PlanType.MONTHLY.getPrice()));
            when(membershipRepository.findByMember_IdAndPaidFalse(MEMBER_ID)).thenReturn(unpaid);

            service.renew(MEMBER_ID, PlanType.MONTHLY);

            verify(membershipRepository).deleteAll(unpaid);
        }
    }

    @Nested
    @Tag("requirement-8")
    @DisplayName("Freeze: new expiry date and freeze record")
    class Freeze {

        @Test
        @DisplayName("S-10: freeze 30 days -> FROZEN, expiry 2027-03-01 moves to 2027-03-31, freeze recorded")
        void validFreeze() {
            Membership current = paid(PlanType.QUARTERLY, TODAY.minusDays(10), LocalDate.of(2027, 3, 1));
            givenPaidMemberships(current);

            service.freeze(MEMBER_ID, 30);

            ArgumentCaptor<FreezeRecord> record = ArgumentCaptor.forClass(FreezeRecord.class);
            verify(freezeRecordRepository).save(record.capture());
            assertAll(
                    () -> assertEquals(MembershipState.FROZEN, current.stateOn(TODAY)),
                    () -> assertEquals(LocalDate.of(2027, 1, 28), current.getFrozenUntil()),
                    () -> assertEquals(LocalDate.of(2027, 3, 31), current.getExpiryDate()),
                    () -> assertEquals(TODAY, record.getValue().getStartDate()),
                    () -> assertEquals(30, record.getValue().getDays())
            );
        }

        @Test
        @DisplayName("S-11: a paid future membership moves back by the same 14 days")
        void upcomingMembershipShifts() {
            Membership current = paid(PlanType.MONTHLY, TODAY.minusDays(10), LocalDate.of(2027, 3, 1));
            Membership upcoming = paid(PlanType.MONTHLY, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 4, 1));
            givenPaidMemberships(current, upcoming);

            service.freeze(MEMBER_ID, 14);

            assertAll(
                    () -> assertEquals(LocalDate.of(2027, 3, 15), current.getExpiryDate()),
                    () -> assertEquals(LocalDate.of(2027, 3, 15), upcoming.getStartDate()),
                    () -> assertEquals(LocalDate.of(2027, 4, 15), upcoming.getExpiryDate())
            );
        }

        @Test
        @DisplayName("S-12: freeze 5 days -> rejected, expiry date unchanged, nothing saved")
        void tooShortChangesNothing() {
            Membership current = paid(PlanType.MONTHLY, TODAY.minusDays(10), LocalDate.of(2027, 1, 19));
            givenPaidMemberships(current);

            assertRejected("Freeze must be between 7 and 90 days", () -> service.freeze(MEMBER_ID, 5));

            assertEquals(LocalDate.of(2027, 1, 19), current.getExpiryDate());
            verify(membershipRepository, never()).save(any());
            verify(freezeRecordRepository, never()).save(any());
        }

        @Test
        @DisplayName("S-13: only an expired membership -> Only active memberships can be frozen")
        void noActiveMembership() {
            givenPaidMemberships(paid(PlanType.MONTHLY, TODAY.minusDays(60), TODAY.minusDays(29)));
            assertRejected("Only active memberships can be frozen", () -> service.freeze(MEMBER_ID, 14));
        }
    }

    @Nested
    @Tag("requirement-9")
    @DisplayName("Yearly freeze count")
    class YearlyCount {

        @Test
        @DisplayName("S-14: freezes are counted from the last 12 months (since 2025-12-29)")
        void countsLastTwelveMonths() {
            when(freezeRecordRepository.countByMember_IdAndStartDateAfter(MEMBER_ID, LocalDate.of(2025, 12, 29)))
                    .thenReturn(2L);
            assertEquals(2, service.freezesUsedThisYear(MEMBER_ID));
        }

        @Test
        @DisplayName("S-15: 1 freeze used this year -> second freeze accepted")
        void secondFreezeAccepted() {
            Membership current = paid(PlanType.MONTHLY, TODAY.minusDays(10), LocalDate.of(2027, 1, 19));
            givenPaidMemberships(current);
            givenFreezesUsedThisYear(1);

            service.freeze(MEMBER_ID, 14);

            assertEquals(LocalDate.of(2027, 2, 2), current.getExpiryDate());
            verify(freezeRecordRepository).save(any(FreezeRecord.class));
        }

        @Test
        @DisplayName("S-16: 2 freezes used this year -> Maximum of 2 freezes per year reached, nothing saved")
        void thirdFreezeRejected() {
            Membership current = paid(PlanType.MONTHLY, TODAY.minusDays(10), LocalDate.of(2027, 1, 19));
            givenPaidMemberships(current);
            givenFreezesUsedThisYear(2);

            assertRejected("Maximum of 2 freezes per year reached", () -> service.freeze(MEMBER_ID, 14));

            assertEquals(LocalDate.of(2027, 1, 19), current.getExpiryDate());
            verify(freezeRecordRepository, never()).save(any());
        }
    }
}
