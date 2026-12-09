package com.gymapp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A personal training package (Requirement #19). */
@Entity
@Table(name = "pt_packages")
public class PtPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Member member;

    private int sessions;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    private LocalDateTime purchasedAt;

    protected PtPackage() {
        // for JPA
    }

    public PtPackage(Member member, int sessions, BigDecimal totalPrice, LocalDateTime purchasedAt) {
        this.member = member;
        this.sessions = sessions;
        this.totalPrice = totalPrice;
        this.purchasedAt = purchasedAt;
    }

    public Long getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public int getSessions() {
        return sessions;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public LocalDateTime getPurchasedAt() {
        return purchasedAt;
    }
}
