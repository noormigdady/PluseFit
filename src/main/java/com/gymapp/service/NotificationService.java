package com.gymapp.service;

import com.gymapp.domain.Member;
import com.gymapp.domain.Notification;
import com.gymapp.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    public void notify(Member member, String message) {
        notificationRepository.save(new Notification(member, message, LocalDateTime.now(clock)));
    }

    @Transactional(readOnly = true)
    public List<Notification> recent(Long memberId) {
        return notificationRepository.findTop10ByMember_IdOrderByCreatedAtDesc(memberId);
    }
}
