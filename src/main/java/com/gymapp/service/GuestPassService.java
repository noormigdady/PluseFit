package com.gymapp.service;

import com.gymapp.domain.GuestPass;
import com.gymapp.domain.Member;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.GuestPassRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.rules.GuestPassRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Requirement #10: guest passes.
 */
@Service
@Transactional
public class GuestPassService {

    private final GuestPassRepository guestPassRepository;
    private final MemberRepository memberRepository;
    private final MembershipService membershipService;
    private final GuestPassRules guestPassRules;
    private final Clock clock;

    public GuestPassService(GuestPassRepository guestPassRepository, MemberRepository memberRepository,
                            MembershipService membershipService, GuestPassRules guestPassRules, Clock clock) {
        this.guestPassRepository = guestPassRepository;
        this.memberRepository = memberRepository;
        this.membershipService = membershipService;
        this.guestPassRules = guestPassRules;
        this.clock = clock;
    }

    public GuestPass issue(Long memberId, String guestName, Integer guestAge) {
        guestPassRules.validate(membershipService.isActive(memberId), usedThisMonth(memberId), guestName, guestAge);
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException("Member not found"));
        return guestPassRepository.save(new GuestPass(member, guestName.trim(), guestAge, LocalDate.now(clock)));
    }

    @Transactional(readOnly = true)
    public int usedThisMonth(Long memberId) {
        YearMonth month = YearMonth.now(clock);
        return (int) guestPassRepository.countByMember_IdAndVisitDateBetween(memberId,
                month.atDay(1), month.atEndOfMonth());
    }

    @Transactional(readOnly = true)
    public List<GuestPass> history(Long memberId) {
        return guestPassRepository.findByMember_IdOrderByVisitDateDesc(memberId);
    }
}
