package com.gymapp.service;

import com.gymapp.domain.Member;
import com.gymapp.domain.Membership;
import com.gymapp.domain.PlanType;
import com.gymapp.domain.Role;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.MemberRepository;
import com.gymapp.repository.MembershipRepository;
import com.gymapp.repository.PaymentRepository;
import com.gymapp.repository.FreezeRecordRepository;
import com.gymapp.rules.MembershipRules;
import com.gymapp.rules.PaymentValidator;
import com.gymapp.rules.PricingRules;
import com.gymapp.rules.FreezeRules;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.gymapp.domain.Payment;
import java.time.YearMonth;
import java.math.BigDecimal;
import org.springframework.test.util.ReflectionTestUtils;

class MembershipServiceTest {

    private MembershipRepository membershipRepository;
    private MemberRepository memberRepository;
    private PaymentRepository paymentRepository;
    private MembershipService membershipService;

    private final Long memberId = 1L;
    private final LocalDate today = LocalDate.of(2026, 12, 25);

    private Member member;

@BeforeEach
void setUp() {

    membershipRepository = mock(MembershipRepository.class);
    memberRepository = mock(MemberRepository.class);
    paymentRepository = mock(PaymentRepository.class);

    FreezeRecordRepository freezeRecordRepository =
            mock(FreezeRecordRepository.class);

    MembershipRules membershipRules = new MembershipRules();
    PaymentValidator paymentValidator = new PaymentValidator();
    PricingRules pricingRules = mock(PricingRules.class);
    FreezeRules freezeRules = mock(FreezeRules.class);

    Clock clock = Clock.fixed(
            Instant.parse("2026-12-25T00:00:00Z"),
            ZoneOffset.UTC
    );

    membershipService = new MembershipService(
            membershipRepository,
            paymentRepository,
            freezeRecordRepository,
            memberRepository,
            membershipRules,
            paymentValidator,
            pricingRules,
            freezeRules,
            clock
    );
    

    member = new Member(
            "Test Member",
            25,
            "test@example.com",
            "Password123!",
            Role.MEMBER,
            today
    );
    ReflectionTestUtils.setField(member, "id", memberId);

    when(membershipRepository.findByMember_IdAndPaidTrue(memberId))
            .thenReturn(new ArrayList<>());

    when(membershipRepository.findByMember_IdAndPaidFalse(memberId))
            .thenReturn(new ArrayList<>());

    when(memberRepository.findById(memberId))
            .thenReturn(Optional.of(member));

    when(membershipRepository.save(any(Membership.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
}

    @Test
    void purchaseMonthlyPlanSuccessfully() {
        Membership result = membershipService.purchase(
                memberId, PlanType.MONTHLY, today
        );

        assertNotNull(result);
        assertEquals(PlanType.MONTHLY, result.getPlanType());
        assertEquals(30.00, result.getPrice().doubleValue());
        assertEquals(today, result.getStartDate());
        assertEquals(today.plusMonths(1), result.getExpiryDate());

        verify(membershipRepository).save(any(Membership.class));
    }

    @Test
    void purchaseQuarterlyPlanSuccessfully() {
        Membership result = membershipService.purchase(
                memberId, PlanType.QUARTERLY, today
        );

        assertEquals(PlanType.QUARTERLY, result.getPlanType());
        assertEquals(80.00, result.getPrice().doubleValue());
        assertEquals(today.plusMonths(3), result.getExpiryDate());
    }

    @Test
    void purchaseAnnualPlanSuccessfully() {
        Membership result = membershipService.purchase(
                memberId, PlanType.ANNUAL, today
        );

        assertEquals(PlanType.ANNUAL, result.getPlanType());
        assertEquals(300.00, result.getPrice().doubleValue());
        assertEquals(today.plusMonths(12), result.getExpiryDate());
    }

    @Test
    void rejectNullPlan() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> membershipService.purchase(memberId, null, today)
        );

        assertEquals("Invalid plan type", exception.getMessage());
        verify(membershipRepository, never()).save(any());
    }

    @Test
    void rejectNullStartDate() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> membershipService.purchase(
                        memberId, PlanType.MONTHLY, null
                )
        );

        assertEquals("Start date is required", exception.getMessage());
    }

    @Test
    void rejectPastStartDate() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> membershipService.purchase(
                        memberId, PlanType.MONTHLY, today.minusDays(1)
                )
        );

        assertEquals(
                "Start date cannot be in the past",
                exception.getMessage()
        );
    }

    @Test
    void acceptTodayAsStartDate() {
        Membership result = membershipService.purchase(
                memberId, PlanType.MONTHLY, today
        );

        assertEquals(today, result.getStartDate());
    }

    @Test
    void acceptStartDateThirtyDaysAhead() {
        LocalDate startDate = today.plusDays(30);

        Membership result = membershipService.purchase(
                memberId, PlanType.MONTHLY, startDate
        );

        assertEquals(startDate, result.getStartDate());
    }

    @Test
    void rejectStartDateMoreThanThirtyDaysAhead() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> membershipService.purchase(
                        memberId, PlanType.MONTHLY, today.plusDays(31)
                )
        );

        assertEquals(
                "Start date must be within the next 30 days",
                exception.getMessage()
        );
    }

    @Test
    void rejectPurchaseWhenActiveMembershipExists() {
        Membership activeMembership = new Membership(
                member,
                PlanType.MONTHLY,
                today.minusDays(1),
                today.plusMonths(1),
                PlanType.MONTHLY.getPrice()
        );

        activeMembership.setPaid(true);

        when(membershipRepository.findByMember_IdAndPaidTrue(memberId))
                .thenReturn(List.of(activeMembership));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> membershipService.purchase(
                        memberId, PlanType.ANNUAL, today
                )
        );

        assertEquals(
                "You already have an active membership",
                exception.getMessage()
        );

        verify(membershipRepository, never()).save(any());
    }

    @Test
    void rejectPurchaseWhenMemberDoesNotExist() {
        when(memberRepository.findById(memberId))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> membershipService.purchase(
                        memberId, PlanType.MONTHLY, today
                )
        );

        assertEquals("Member not found", exception.getMessage());
    }

    @Test
    void deleteOldUnpaidMembershipsBeforeNewPurchase() {
        Membership oldMembership = new Membership(
                member,
                PlanType.MONTHLY,
                today.minusDays(10),
                today.plusMonths(1),
                PlanType.MONTHLY.getPrice()
        );

        when(membershipRepository.findByMember_IdAndPaidFalse(memberId))
                .thenReturn(List.of(oldMembership));

        membershipService.purchase(
                memberId, PlanType.QUARTERLY, today
        );

        verify(membershipRepository).deleteAll(
                List.of(oldMembership)
        );

        verify(membershipRepository).save(any(Membership.class));
    }

    @Test
    void doNotDeleteWhenNoOldUnpaidMembershipsExist() {
        membershipService.purchase(
                memberId, PlanType.MONTHLY, today
        );

        verify(membershipRepository, never()).deleteAll(anyList());
    }
    @Test
void payMembershipSuccessfully() {
    Long membershipId = 10L;

    Membership membership = new Membership(
            member,
            PlanType.MONTHLY,
            today,
            today.plusMonths(1),
            PlanType.MONTHLY.getPrice()
    );

    when(membershipRepository.findById(membershipId))
            .thenReturn(Optional.of(membership));

    Membership result = membershipService.pay(
            memberId,
            membershipId,
            "1234 5678 1234 5678",
            java.time.YearMonth.of(2027, 5),
            new BigDecimal("30.00")
    );

    assertTrue(result.isPaid());

    verify(membershipRepository).save(membership);
    verify(paymentRepository).save(any(Payment.class));
}

@Test
void rejectPaymentForAlreadyPaidMembership() {
    Long membershipId = 10L;

    Membership membership = new Membership(
            member,
            PlanType.MONTHLY,
            today,
            today.plusMonths(1),
            PlanType.MONTHLY.getPrice()
    );
    membership.setPaid(true);

    when(membershipRepository.findById(membershipId))
            .thenReturn(Optional.of(membership));

    BusinessException ex = assertThrows(
            BusinessException.class,
            () -> membershipService.pay(
                    memberId, membershipId,
                    "1234567812345678",
                    java.time.YearMonth.of(2027, 5),
                    new BigDecimal("30.00")
            )
    );

    assertEquals("Membership is already paid", ex.getMessage());
    verify(paymentRepository, never()).save(any(Payment.class));
}

@Test
void rejectPaymentForAnotherMembersMembership() {
    Long membershipId = 10L;

    Member anotherMember = new Member(
            "Another Member", 30, "another@example.com",
            "Password123!", Role.MEMBER, today
    );
    ReflectionTestUtils.setField(anotherMember, "id", 2L);

    Membership membership = new Membership(
            anotherMember,
            PlanType.MONTHLY,
            today,
            today.plusMonths(1),
            PlanType.MONTHLY.getPrice()
    );

    when(membershipRepository.findById(membershipId))
            .thenReturn(Optional.of(membership));

    BusinessException ex = assertThrows(
            BusinessException.class,
            () -> membershipService.pay(
                    memberId, membershipId,
                    "1234567812345678",
                    java.time.YearMonth.of(2027, 5),
                    new BigDecimal("30.00")
            )
    );

    assertEquals("Membership not found", ex.getMessage());
}

@Test
void rejectPaymentForMissingMembership() {
    when(membershipRepository.findById(10L))
            .thenReturn(Optional.empty());

    assertThrows(BusinessException.class, () ->
            membershipService.pay(
                    memberId, 10L,
                    "1234567812345678",
                    java.time.YearMonth.of(2027, 5),
                    new BigDecimal("30.00")
            )
    );
}
}
