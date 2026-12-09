package com.gymapp.repository;

import com.gymapp.domain.Membership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    List<Membership> findByMember_IdOrderByStartDateDesc(Long memberId);

    List<Membership> findByMember_IdAndPaidTrue(Long memberId);

    List<Membership> findByMember_IdAndPaidFalse(Long memberId);
}
