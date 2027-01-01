package com.gymapp.service;

import com.gymapp.domain.Member;
import com.gymapp.domain.Notification;
import com.gymapp.domain.Role;
import com.gymapp.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);

    private NotificationRepository notificationRepository;
    private NotificationService service;
    private Member member;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        service = new NotificationService(notificationRepository, CLOCK);
        member = new Member("Omar Ali", 30, "omar@gym.com", "hash", Role.MEMBER, LocalDate.of(2026, 1, 1));
    }

    @Test
    void notifySavesMessageForMember() {
        service.notify(member, "Your booking is confirmed.");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertSame(member, saved.getMember());
        assertEquals("Your booking is confirmed.", saved.getMessage());
        assertEquals(LocalDateTime.of(2026, 12, 15, 10, 0), saved.getCreatedAt());
    }

    @Test
    void recentReturnsMemberNotifications() {
        List<Notification> notifications = List.of(new Notification(member, "Hello", LocalDateTime.now(CLOCK)));
        when(notificationRepository.findTop10ByMember_IdOrderByCreatedAtDesc(1L)).thenReturn(notifications);

        assertEquals(notifications, service.recent(1L));
    }
}
