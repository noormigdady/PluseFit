package com.gymapp.service;

import com.gymapp.domain.GuestPass;
import com.gymapp.domain.Member;
import com.gymapp.domain.Role;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.GuestPassRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.rules.GuestPassRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Service tests for Requirement #10. The real GuestPassRules is used; the repositories are mocked. */
@DisplayName("Requirement #10: Guest passes (GuestPassService)")
class GuestPassServiceTest {

    private static final long MEMBER_ID = 1L;
    /** Fixed "today": 15 Dec 2026, 10:00 in Amman. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T07:00:00Z"), ZoneId.of("Asia/Amman"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);
    private static final LocalDate MONTH_START = LocalDate.of(2026, 12, 1);
    private static final LocalDate MONTH_END = LocalDate.of(2026, 12, 31);

    private GuestPassRepository guestPassRepository;
    private MemberRepository memberRepository;
    private MembershipService membershipService;
    private GuestPassService service;
    private Member member;

    @BeforeEach
    void setUp() {
        guestPassRepository = mock(GuestPassRepository.class);
        memberRepository = mock(MemberRepository.class);
        membershipService = mock(MembershipService.class);
        service = new GuestPassService(guestPassRepository, memberRepository, membershipService,
                new GuestPassRules(), CLOCK);

        member = new Member("Omar Ali", 30, "omar@gym.com", "hash", Role.MEMBER, TODAY.minusYears(1));
        member.setId(MEMBER_ID);
        when(membershipService.isActive(MEMBER_ID)).thenReturn(true);
        when(memberRepository.findById(MEMBER_ID)).thenReturn(Optional.of(member));
        when(guestPassRepository.save(any(GuestPass.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void givenPassesUsedThisMonth(long count) {
        when(guestPassRepository.countByMember_IdAndVisitDateBetween(MEMBER_ID, MONTH_START, MONTH_END))
                .thenReturn(count);
    }

    private void assertRejected(String message, String guestName, Integer guestAge) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.issue(MEMBER_ID, guestName, guestAge));
        assertEquals(message, e.getMessage());
        verify(guestPassRepository, never()).save(any(GuestPass.class));
    }

    @Test
    @DisplayName("Valid guest: pass is saved with the trimmed name, age and today's date")
    void passIssued() {
        GuestPass pass = service.issue(MEMBER_ID, "  Sara  ", 16);

        assertSame(member, pass.getMember());
        assertEquals("Sara", pass.getGuestName());
        assertEquals(16, pass.getGuestAge());
        assertEquals(TODAY, pass.getVisitDate());
        verify(guestPassRepository).save(pass);
    }

    @Test
    @DisplayName("1 pass used this month: second pass accepted")
    void secondPassAccepted() {
        givenPassesUsedThisMonth(1);

        assertNotNull(service.issue(MEMBER_ID, "Sara", 20));
    }

    @Test
    @DisplayName("2 passes used this month: third pass rejected, nothing saved")
    void thirdPassRejected() {
        givenPassesUsedThisMonth(2);

        assertRejected("Monthly guest pass limit (2) reached", "Sara", 20);
    }

    @Test
    @DisplayName("Guest aged 15 rejected, nothing saved")
    void guestTooYoung() {
        assertRejected("Guests must be 16 or older", "Sara", 15);
    }

    @Test
    @DisplayName("Member without an active membership rejected, nothing saved")
    void inactiveMember() {
        when(membershipService.isActive(MEMBER_ID)).thenReturn(false);

        assertRejected("Only active members can bring guests", "Sara", 20);
    }

    @Test
    @DisplayName("Unknown member rejected, nothing saved")
    void unknownMember() {
        when(memberRepository.findById(MEMBER_ID)).thenReturn(Optional.empty());

        assertRejected("Member not found", "Sara", 20);
    }

    @Test
    @DisplayName("Passes are counted from the first to the last day of the current month")
    void countsCurrentMonth() {
        givenPassesUsedThisMonth(2);

        assertEquals(2, service.usedThisMonth(MEMBER_ID));
        verify(guestPassRepository).countByMember_IdAndVisitDateBetween(MEMBER_ID, MONTH_START, MONTH_END);
    }

    @Test
    @DisplayName("History returns the member's passes")
    void history() {
        List<GuestPass> passes = List.of(new GuestPass(member, "Sara", 20, TODAY));
        when(guestPassRepository.findByMember_IdOrderByVisitDateDesc(MEMBER_ID)).thenReturn(passes);

        assertEquals(passes, service.history(MEMBER_ID));
    }
}
