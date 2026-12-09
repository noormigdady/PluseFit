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

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Membership membership;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** Only the last 4 digits are stored, never the full card number. */
    @Column(length = 4)
    private String cardLast4;

    private LocalDateTime paidAt;

    protected Payment() {
        // for JPA
    }

    public Payment(Membership membership, BigDecimal amount, String cardLast4, LocalDateTime paidAt) {
        this.membership = membership;
        this.amount = amount;
        this.cardLast4 = cardLast4;
        this.paidAt = paidAt;
    }

    public Long getId() {
        return id;
    }

    public Membership getMembership() {
        return membership;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCardLast4() {
        return cardLast4;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
