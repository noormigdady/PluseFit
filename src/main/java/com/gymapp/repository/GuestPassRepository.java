package com.gymapp.repository;

import com.gymapp.domain.GuestPass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface GuestPassRepository extends JpaRepository<GuestPass, Long> {

    long countByMember_IdAndVisitDateBetween(Long memberId, LocalDate from, LocalDate to);

    List<GuestPass> findByMember_IdOrderByVisitDateDesc(Long memberId);
}
