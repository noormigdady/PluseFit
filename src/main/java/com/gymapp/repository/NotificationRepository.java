package com.gymapp.repository;

import com.gymapp.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop10ByMember_IdOrderByCreatedAtDesc(Long memberId);
}
