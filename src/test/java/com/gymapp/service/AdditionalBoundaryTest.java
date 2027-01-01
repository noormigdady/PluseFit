package com.gymapp.service;

import com.gymapp.domain.Member;
import com.gymapp.domain.Membership;
import com.gymapp.domain.PlanType;
import com.gymapp.domain.Role;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.FreezeRecordRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.repository.MembershipRepository;
import com.gymapp.repository.PaymentRepository;
import com.gymapp.rules.FreezeRules;
import com.gymapp.rules.LoginPolicy;
import com.gymapp.rules.MembershipRules;
import com.gymapp.rules.MembershipRules.RenewalStart;
import com.gymapp.rules.NoShowPolicy;
import com.gymapp.rules.PaymentValidator;
import com.gymapp.rules.PricingRules;
import com.gymapp.rules.ReportRules;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Extra boundary tests for several requirements.
 * They also show the JUnit 5 features that the other test classes do not use: @BeforeAll, @AfterAll, @AfterEach,
 * @MethodSource, @TestFactory, @RepeatedTest, @Timeout, @TestMethodOrder and assumptions.
 */
@Tag("boundary")
@TestMethodOrder(MethodOrderer.DisplayName.class)
@DisplayName("Additional boundary tests")
class AdditionalBoundaryTest {

    private static final long MEMBER_ID = 1L;
    private static final String AMMAN = "Asia/Amman";
    /** Fixed "today": 1 Jan 2027, 10:00 in Amman. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-01T07:00:00Z"), ZoneId.of(AMMAN));
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);
    private static final int MANY = 100_000;

    /** Large list that is slow to build, so it is created once for all tests. */
    private static List<LocalDate> manyNoShows;

    private MembershipRepository membershipRepository;
    private MembershipService membershipService;

    @BeforeAll
    static void createSharedData() {
        manyNoShows = new ArrayList<>();
        for (int i = 0; i < MANY; i++) {
            manyNoShows.add(TODAY);
        }
    }

    @AfterAll
    static void releaseSharedData() {
        manyNoShows = null;
    }

    @BeforeEach
    void setUp() {
        membershipRepository = mock(MembershipRepository.class);
        membershipService = new MembershipService(membershipRepository, mock(PaymentRepository.class),
                mock(FreezeRecordRepository.class), mock(MemberRepository.class), new MembershipRules(),
                new PaymentValidator(), new PricingRules(), new FreezeRules(), CLOCK);
    }

    @AfterEach
    void sharedDataIsUnchanged() {
        assertEquals(MANY, manyNoShows.size());
    }

    // ---------- Requirement #3 ----------

    @RepeatedTest(value = 5, name = "#3: wrong password {currentRepetition} of {totalRepetitions}")
    @DisplayName("#3: only the fifth wrong password locks the account")
    void onlyFifthFailureLocks(RepetitionInfo repetition) {
        int failures = repetition.getCurrentRepetition();

        assertEquals(failures == repetition.getTotalRepetitions(), new LoginPolicy().shouldLock(failures));
    }

    // ---------- Requirement #4 ----------

    @TestFactory
    @DisplayName("#4: expiry date of a plan that starts on 31 January")
    Stream<DynamicTest> expiryFromEndOfMonth() {
        MembershipRules rules = new MembershipRules();
        LocalDate start = LocalDate.of(2027, 1, 31);

        return Stream.of(
                dynamicTest("MONTHLY -> 28 February 2027",
                        () -> assertEquals(LocalDate.of(2027, 2, 28), rules.expiryFor(start, PlanType.MONTHLY))),
                dynamicTest("QUARTERLY -> 30 April 2027",
                        () -> assertEquals(LocalDate.of(2027, 4, 30), rules.expiryFor(start, PlanType.QUARTERLY))),
                dynamicTest("ANNUAL -> 31 January 2028",
                        () -> assertEquals(LocalDate.of(2028, 1, 31), rules.expiryFor(start, PlanType.ANNUAL))));
    }

    static Stream<Arguments> membershipsAroundToday() {
        return Stream.of(
                Arguments.of("last valid day is today", TODAY, null, true),
                Arguments.of("last valid day was yesterday", TODAY.minusDays(1), null, false),
                Arguments.of("freeze ended today", TODAY.plusDays(30), TODAY, true),
                Arguments.of("freeze ends tomorrow", TODAY.plusDays(30), TODAY.plusDays(1), false));
    }

    @ParameterizedTest(name = "{0} -> active: {3}")
    @MethodSource("membershipsAroundToday")
    @DisplayName("#4: active membership check around today")
    void activeMembership(String description, LocalDate expiry, LocalDate frozenUntil, boolean active) {
        Member member = new Member("Omar Ali", 30, "omar@gym.com", "hash", Role.MEMBER, TODAY.minusYears(1));
        Membership membership = new Membership(member, PlanType.MONTHLY, TODAY.minusDays(20), expiry,
                PlanType.MONTHLY.getPrice());
        membership.setPaid(true);
        membership.setFrozenUntil(frozenUntil);
        when(membershipRepository.findByMember_IdAndPaidTrue(MEMBER_ID)).thenReturn(List.of(membership));

        assertEquals(active, membershipService.isActive(MEMBER_ID));
    }

    // ---------- Requirement #5 ----------

    @ParameterizedTest(name = "pay {0} JOD for a 30.00 JOD plan -> accepted: {1}")
    @CsvSource({"29.99, false", "30.00, true", "30.01, false"})
    @DisplayName("#5: amount just below, equal to and just above the price")
    void amountAroundPrice(BigDecimal amount, boolean accepted) {
        PaymentValidator validator = new PaymentValidator();
        YearMonth month = YearMonth.from(TODAY);
        BigDecimal price = PlanType.MONTHLY.getPrice();

        if (accepted) {
            assertDoesNotThrow(() -> validator.validate("1234567812345678", month, amount, price, month));
        } else {
            BusinessException e = assertThrows(BusinessException.class,
                    () -> validator.validate("1234567812345678", month, amount, price, month));
            assertEquals("Amount does not match the plan price", e.getMessage());
        }
    }

    // ---------- Requirement #7 ----------

    static Stream<Arguments> renewalsAroundExpiry() {
        return Stream.of(
                Arguments.of(0L, RenewalStart.FROM_OLD_EXPIRY),
                Arguments.of(-1L, RenewalStart.FROM_TODAY));
    }

    @ParameterizedTest(name = "{0} days until expiry -> {1}")
    @MethodSource("renewalsAroundExpiry")
    @DisplayName("#7: renewal on the expiry day and one day after")
    void renewalAroundExpiry(long daysUntilExpiry, RenewalStart expected) {
        assertEquals(expected, new MembershipRules().checkRenewal(daysUntilExpiry));
    }

    // ---------- Requirement #17 ----------

    @Test
    @Timeout(2)
    @DisplayName("#17: counting 100,000 no-shows takes less than 2 seconds")
    void countsManyNoShowsQuickly() {
        assertEquals(MANY, new NoShowPolicy().countRecent(manyNoShows, TODAY));
    }

    @Test
    @DisplayName("#17: a block ends at midnight in Amman, not in UTC")
    void blockEndsAtMidnightInAmman() {
        assumeTrue(ZoneId.getAvailableZoneIds().contains(AMMAN), "Time zone data for Amman is needed");
        Instant justAfterMidnight = Instant.parse("2026-12-31T21:30:00Z"); // 1 Jan, 00:30 in Amman
        LocalDate todayInAmman = LocalDate.ofInstant(justAfterMidnight, ZoneId.of(AMMAN));

        assertFalse(new NoShowPolicy().isBlocked(LocalDate.of(2027, 1, 1), todayInAmman));
    }

    // ---------- Requirement #20 ----------

    @Test
    @DisplayName("#20: report for one day is accepted")
    void oneDayReport() {
        assertDoesNotThrow(() -> new ReportRules().validateRange(TODAY, TODAY));
    }

    @Test
    @DisplayName("#20: start date one day after the end date is rejected")
    void startOneDayAfterEnd() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> new ReportRules().validateRange(TODAY.plusDays(1), TODAY));
        assertEquals("Start date must not be after end date", e.getMessage());
    }
}
