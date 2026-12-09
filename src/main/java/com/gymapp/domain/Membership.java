package com.gymapp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "memberships")
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlanType planType;

    @Column(nullable = false)
    private LocalDate startDate;

    /** Last valid day of the membership. */
    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private int discountPercent;

    private boolean paid;

    private boolean renewal;

    /** Frozen until (not including) this date. Null = never frozen. */
    private LocalDate frozenUntil;

    protected Membership() {
        // for JPA
    }

    public Membership(Member member, PlanType planType, LocalDate startDate, LocalDate expiryDate, BigDecimal price) {
        this.member = member;
        this.planType = planType;
        this.startDate = startDate;
        this.expiryDate = expiryDate;
        this.price = price;
    }

    /** Works out the membership's state on the given day. */
    public MembershipState stateOn(LocalDate today) {
        if (!paid) {
            return MembershipState.PENDING;
        }
        if (today.isAfter(expiryDate)) {
            return MembershipState.EXPIRED;
        }
        if (today.isBefore(startDate)) {
            return MembershipState.UPCOMING;
        }
        if (frozenUntil != null && today.isBefore(frozenUntil)) {
            return MembershipState.FROZEN;
        }
        return MembershipState.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Member getMember() {
        return member;
    }

    public PlanType getPlanType() {
        return planType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(int discountPercent) {
        this.discountPercent = discountPercent;
    }

    public boolean isPaid() {
        return paid;
    }

    public void setPaid(boolean paid) {
        this.paid = paid;
    }

    public boolean isRenewal() {
        return renewal;
    }

    public void setRenewal(boolean renewal) {
        this.renewal = renewal;
    }

    public LocalDate getFrozenUntil() {
        return frozenUntil;
    }

    public void setFrozenUntil(LocalDate frozenUntil) {
        this.frozenUntil = frozenUntil;
    }
}
