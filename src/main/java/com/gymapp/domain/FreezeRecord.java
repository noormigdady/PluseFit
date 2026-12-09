package com.gymapp.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "freeze_records")
public class FreezeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Member member;

    @ManyToOne(optional = false)
    private Membership membership;

    private LocalDate startDate;

    private int days;

    protected FreezeRecord() {
        // for JPA
    }

    public FreezeRecord(Member member, Membership membership, LocalDate startDate, int days) {
        this.member = member;
        this.membership = membership;
        this.startDate = startDate;
        this.days = days;
    }

    public Long getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public Membership getMembership() {
        return membership;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public int getDays() {
        return days;
    }
}
