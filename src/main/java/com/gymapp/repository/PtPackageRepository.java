package com.gymapp.repository;

import com.gymapp.domain.PtPackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PtPackageRepository extends JpaRepository<PtPackage, Long> {

    List<PtPackage> findByMember_IdOrderByPurchasedAtDesc(Long memberId);
}
