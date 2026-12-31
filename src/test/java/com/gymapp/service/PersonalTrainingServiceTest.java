
package com.gymapp.service;

import com.gymapp.domain.Member;
import com.gymapp.domain.PtPackage;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.MemberRepository;
import com.gymapp.repository.PtPackageRepository;
import com.gymapp.rules.PricingRules;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PersonalTrainingServiceTest {

    @Mock
    private PtPackageRepository ptPackageRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MembershipService membershipService;

    @Mock
    private PricingRules pricingRules;

    private PersonalTrainingService service;

    private final Long memberId = 1L;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-01-01T10:00:00Z"),
                ZoneOffset.UTC
        );

        service = new PersonalTrainingService(
                ptPackageRepository,
                memberRepository,
                membershipService,
                pricingRules,
                clock
        );
    }

    // Test 1: Quote package price
    @Test
    void quoteReturnsCorrectPrice() {
        when(pricingRules.ptPackagePrice(10))
                .thenReturn(new BigDecimal("135.00"));

        BigDecimal result = service.quote(10);

        assertEquals(new BigDecimal("135.00"), result);
    }

    // Test 2: Buy package successfully
    @Test
    void buyPackageSuccessfully() {
        Member member = mock(Member.class);

        when(membershipService.isActive(memberId))
                .thenReturn(true);

        when(pricingRules.ptPackagePrice(10))
                .thenReturn(new BigDecimal("135.00"));

        when(memberRepository.findById(memberId))
                .thenReturn(Optional.of(member));

        when(ptPackageRepository.save(any(PtPackage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PtPackage result = service.buy(memberId, 10);

        assertNotNull(result);

        verify(ptPackageRepository).save(any(PtPackage.class));
    }

    // Test 3: Reject inactive membership
    @Test
    void buyRejectsInactiveMembership() {
        when(membershipService.isActive(memberId))
                .thenReturn(false);

        assertThrows(
                BusinessException.class,
                () -> service.buy(memberId, 10)
        );

        verify(ptPackageRepository, never())
                .save(any(PtPackage.class));
    }

    // Test 4: Reject null sessions
    @Test
    void buyRejectsNullSessions() {
        when(membershipService.isActive(memberId))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> service.buy(memberId, null)
        );

        verify(ptPackageRepository, never())
                .save(any(PtPackage.class));
    }

    // Test 5: Reject member not found
    @Test
    void buyRejectsUnknownMember() {
        when(membershipService.isActive(memberId))
                .thenReturn(true);

        when(pricingRules.ptPackagePrice(10))
                .thenReturn(new BigDecimal("135.00"));

        when(memberRepository.findById(memberId))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> service.buy(memberId, 10)
        );

        verify(ptPackageRepository, never())
                .save(any(PtPackage.class));
    }

    // Test 6: Retrieve purchase history
    @Test
    void historyReturnsMemberPackages() {
        List<PtPackage> packages = List.of(
                mock(PtPackage.class),
                mock(PtPackage.class)
        );

        when(ptPackageRepository
                .findByMember_IdOrderByPurchasedAtDesc(memberId))
                .thenReturn(packages);

        List<PtPackage> result = service.history(memberId);

        assertEquals(2, result.size());

        verify(ptPackageRepository)
                .findByMember_IdOrderByPurchasedAtDesc(memberId);
    }

}
