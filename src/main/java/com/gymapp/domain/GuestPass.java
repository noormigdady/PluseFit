package com.gymapp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "guest_passes")
public class GuestPass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Member member;

    @Column(nullable = false)
    private String guestName;

    private int guestAge;

    @Column(nullable = false)
    private LocalDate visitDate;

    protected GuestPass() {
        // for JPA
    }

    public GuestPass(Member member, String guestName, int guestAge, LocalDate visitDate) {
        this.member = member;
        this.guestName = guestName;
        this.guestAge = guestAge;
        this.visitDate = visitDate;
    }

    public Long getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public String getGuestName() {
        return guestName;
    }

    public int getGuestAge() {
        return guestAge;
    }

    public LocalDate getVisitDate() {
        return visitDate;
    }
}
