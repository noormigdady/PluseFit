package com.gymapp.service;

import com.gymapp.domain.Member;
import com.gymapp.domain.PtPackage;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.MemberRepository;
import com.gymapp.repository.PtPackageRepository;
import com.gymapp.rules.PricingRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Requirement #19: personal training packages.
 */
@Service
@Transactional
public class PersonalTrainingService {

    private final PtPackageRepository ptPackageRepository;
    private final MemberRepository memberRepository;
    private final MembershipService membershipService;
    private final PricingRules pricingRules;
    private final Clock clock;

    public PersonalTrainingService(PtPackageRepository ptPackageRepository, MemberRepository memberRepository,
                                   MembershipService membershipService, PricingRules pricingRules, Clock clock) {
        this.ptPackageRepository = ptPackageRepository;
        this.memberRepository = memberRepository;
        this.membershipService = membershipService;
        this.pricingRules = pricingRules;
        this.clock = clock;
    }

    public BigDecimal quote(int sessions) {
        return pricingRules.ptPackagePrice(sessions);
    }

    public PtPackage buy(Long memberId, Integer sessions) {
        if (!membershipService.isActive(memberId)) {
            throw new BusinessException("Active membership required");
        }
        if (sessions == null) {
            throw new BusinessException("Packages are 1 to 20 sessions");
        }
        BigDecimal price = pricingRules.ptPackagePrice(sessions);
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException("Member not found"));
        return ptPackageRepository.save(new PtPackage(member, sessions, price, LocalDateTime.now(clock)));
    }

    @Transactional(readOnly = true)
    public List<PtPackage> history(Long memberId) {
        return ptPackageRepository.findByMember_IdOrderByPurchasedAtDesc(memberId);
    }
}
