package com.gymapp.repository;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByMember_IdOrderByCreatedAtDesc(Long memberId);

    Optional<Booking> findFirstByMember_IdAndGymClass_IdAndStatusIn(Long memberId, Long classId,
                                                                    Collection<BookingStatus> statuses);

    long countByGymClass_IdAndStatusIn(Long classId, Collection<BookingStatus> statuses);

    long countByGymClass_IdAndStatus(Long classId, BookingStatus status);

    long countByMember_IdAndStatusAndGymClass_StartTimeAfter(Long memberId, BookingStatus status,
                                                             LocalDateTime after);

    List<Booking> findByGymClass_IdAndStatusOrderByCreatedAtAsc(Long classId, BookingStatus status);

    List<Booking> findByStatusAndGymClass_StartTimeBefore(BookingStatus status, LocalDateTime before);

    List<Booking> findByMember_IdAndStatus(Long memberId, BookingStatus status);

    List<Booking> findByGymClass_StartTimeBetween(LocalDateTime from, LocalDateTime to);
}
