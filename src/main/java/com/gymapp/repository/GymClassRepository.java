package com.gymapp.repository;

import com.gymapp.domain.ClassStatus;
import com.gymapp.domain.GymClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface GymClassRepository extends JpaRepository<GymClass, Long> {

    List<GymClass> findByStatusAndStartTimeBetweenOrderByStartTimeAsc(ClassStatus status,
                                                                       LocalDateTime from, LocalDateTime to);

    List<GymClass> findByTrainer_IdAndStatus(Long trainerId, ClassStatus status);

    List<GymClass> findAllByOrderByStartTimeDesc();
}
