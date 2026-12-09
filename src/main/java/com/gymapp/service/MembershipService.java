package com.gymapp.service;

import com.gymapp.domain.FreezeRecord;
import com.gymapp.domain.Member;
import com.gymapp.domain.Membership;
import com.gymapp.domain.MembershipState;
import com.gymapp.domain.Payment;
import com.gymapp.domain.PlanType;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.FreezeRecordRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.repository.MembershipRepository;
import com.gymapp.repository.PaymentRepository;
import com.gymapp.rules.FreezeRules;
import com.gymapp.rules.MembershipRules;
import com.gymapp.rules.PaymentValidator;
import com.gymapp.rules.PricingRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Requirements #4 (buy plan), #5 (payment), #6 (loyalty discount), #7 (renewal),
 * #8 (freeze) and #9 (freeze limit).
 */
@Service
@Transactional
public class MembershipService {

    private static final Set<MembershipState> CURRENT_STATES =
            EnumSet.of(MembershipState.ACTIVE, MembershipState.FROZEN);
    private static final Set<MembershipState> BLOCKS_NEW_PURCHASE =
            EnumSet.of(MembershipState.ACTIVE, MembershipState.FROZEN, MembershipState.UPCOMING);

    private final MembershipRepository membershipRepository;
    private final PaymentRepository paymentRepository;
    private final FreezeRecordRepository freezeRecordRepository;
    private final MemberRepository memberRepository;
    private final MembershipRules membershipRules;
    private final PaymentValidator paymentValidator;
    private final PricingRules pricingRules;
    private final FreezeRules freezeRules;
    private final Clock clock;

    public MembershipService(MembershipRepository membershipRepository, PaymentRepository paymentRepository,
                             FreezeRecordRepository freezeRecordRepository, MemberRepository memberRepository,
                             MembershipRules membershipRules, PaymentValidator paymentValidator,
                             PricingRules pricingRules, FreezeRules freezeRules, Clock clock) {
        this.membershipRepository = membershipRepository;
        this.paymentRepository = paymentRepository;
        this.freezeRecordRepository = freezeRecordRepository;
        this.memberRepository = memberRepository;
        this.membershipRules = membershipRules;
        this.paymentValidator = paymentValidator;
        this.pricingRules = pricingRules;
        this.freezeRules = freezeRules;
        this.clock = clock;
    }

    // ---------- queries ----------

    /** The membership that covers today and is active or frozen, if any. */
    @Transactional(readOnly = true)
    public Optional<Membership> currentMembership(Long memberId) {
        LocalDate today = today();
        return membershipRepository.findByMember_IdAndPaidTrue(memberId).stream()
                .filter(m -> CURRENT_STATES.contains(m.stateOn(today)))
                .findFirst();
    }

    @Transactional(readOnly = true)
    public boolean isActive(Long memberId) {
        LocalDate today = today();
        return currentMembership(memberId)
                .map(m -> m.stateOn(today) == MembershipState.ACTIVE)
                .orElse(false);
    }

    /** The paid membership with the latest expiry date, if any. */
    @Transactional(readOnly = true)
    public Optional<Membership> latestPaid(Long memberId) {
        return membershipRepository.findByMember_IdAndPaidTrue(memberId).stream()
                .max(Comparator.comparing(Membership::getExpiryDate));
    }

    @Transactional(readOnly = true)
    public List<Membership> history(Long memberId) {
        return membershipRepository.findByMember_IdOrderByStartDateDesc(memberId);
    }

    @Transactional(readOnly = true)
    public Membership getForMember(Long memberId, Long membershipId) {
        Membership membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new BusinessException("Membership not found"));
        if (!membership.getMember().getId().equals(memberId)) {
            throw new BusinessException("Membership not found");
        }
        return membership;
    }

    @Transactional(readOnly = true)
    public int freezesUsedThisYear(Long memberId) {
        return (int) freezeRecordRepository.countByMember_IdAndStartDateAfter(memberId, today().minusYears(1));
    }

    // ---------- Requirement #4 ----------

    public Membership purchase(Long memberId, PlanType plan, LocalDate startDate) {
        membershipRules.validatePlan(plan);
        LocalDate today = today();
        boolean hasMembership = membershipRepository.findByMember_IdAndPaidTrue(memberId).stream()
                .anyMatch(m -> BLOCKS_NEW_PURCHASE.contains(m.stateOn(today)));
        if (hasMembership) {
            throw new BusinessException("You already have an active membership");
        }
        membershipRules.validateStartDate(startDate, today);
        Member member = findMember(memberId);
        removeUnpaid(memberId);
        Membership membership = new Membership(member, plan, startDate,
                membershipRules.expiryFor(startDate, plan), plan.getPrice());
        return membershipRepository.save(membership);
    }

    // ---------- Requirement #5 ----------

    public Membership pay(Long memberId, Long membershipId, String cardNumber,
                          YearMonth cardExpiry, BigDecimal amount) {
        Membership membership = getForMember(memberId, membershipId);
        if (membership.isPaid()) {
            throw new BusinessException("Membership is already paid");
        }
        paymentValidator.validate(cardNumber, cardExpiry, amount, membership.getPrice(),
                YearMonth.now(clock));
        membership.setPaid(true);
        membershipRepository.save(membership);
        String digits = cardNumber.replace(" ", "");
        paymentRepository.save(new Payment(membership, amount, digits.substring(digits.length() - 4),
                LocalDateTime.now(clock)));
        return membership;
    }

    // ---------- Requirements #6 and #7 ----------

    public Membership renew(Long memberId, PlanType plan) {
        membershipRules.validatePlan(plan);
        LocalDate today = today();
        Membership latest = latestPaid(memberId)
                .orElseThrow(() -> new BusinessException("No membership to renew. Please buy a plan"));
        long daysUntilExpiry = ChronoUnit.DAYS.between(today, latest.getExpiryDate());
        MembershipRules.RenewalStart startRule = membershipRules.checkRenewal(daysUntilExpiry);
        LocalDate start = startRule == MembershipRules.RenewalStart.FROM_OLD_EXPIRY
                ? latest.getExpiryDate() : today;

        Member member = findMember(memberId);
        long monthsAsMember = ChronoUnit.MONTHS.between(member.getMemberSince(), today);
        int discount = pricingRules.loyaltyDiscountPercent(monthsAsMember);
        BigDecimal price = pricingRules.applyDiscount(plan.getPrice(), discount);

        removeUnpaid(memberId);
        Membership renewal = new Membership(member, plan, start, membershipRules.expiryFor(start, plan), price);
        renewal.setDiscountPercent(discount);
        renewal.setRenewal(true);
        return membershipRepository.save(renewal);
    }

    // ---------- Requirements #8 and #9 ----------

    public Membership freeze(Long memberId, int days) {
        LocalDate today = today();
        Optional<Membership> current = currentMembership(memberId);
        MembershipState state = current.map(m -> m.stateOn(today)).orElse(MembershipState.EXPIRED);
        freezeRules.validate(days, state, freezesUsedThisYear(memberId));

        Membership membership = current.get();
        membership.setFrozenUntil(today.plusDays(days));
        membership.setExpiryDate(membership.getExpiryDate().plusDays(days));
        membershipRepository.save(membership);

        // Any already-paid future membership moves back by the same number of days.
        for (Membership other : membershipRepository.findByMember_IdAndPaidTrue(memberId)) {
            if (other.stateOn(today) == MembershipState.UPCOMING) {
                other.setStartDate(other.getStartDate().plusDays(days));
                other.setExpiryDate(other.getExpiryDate().plusDays(days));
                membershipRepository.save(other);
            }
        }
        freezeRecordRepository.save(new FreezeRecord(membership.getMember(), membership, today, days));
        return membership;
    }

    // ---------- helpers ----------

    private void removeUnpaid(Long memberId) {
        List<Membership> unpaid = membershipRepository.findByMember_IdAndPaidFalse(memberId);
        if (!unpaid.isEmpty()) {
            membershipRepository.deleteAll(unpaid);
        }
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException("Member not found"));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
