package com.gymapp.repository;

import com.gymapp.domain.FreezeRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface FreezeRecordRepository extends JpaRepository<FreezeRecord, Long> {

    long countByMember_IdAndStartDateAfter(Long memberId, LocalDate after);
}
