package com.gymapp.service;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import com.gymapp.domain.ClassStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.domain.Trainer;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.BookingRepository;
import com.gymapp.repository.GymClassRepository;
import com.gymapp.repository.TrainerRepository;
import com.gymapp.rules.CancellationPolicy;
import com.gymapp.rules.ClassRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Requirements #11 (create class) and #12 (class time and trainer schedule).
 */
@Service
@Transactional
public class ClassService {

    /** How far ahead the member timetable shows classes. */
    static final int TIMETABLE_DAYS = 14;

    private final GymClassRepository gymClassRepository;
    private final TrainerRepository trainerRepository;
    private final BookingRepository bookingRepository;
    private final ClassRules classRules;
    private final Clock clock;

    public ClassService(GymClassRepository gymClassRepository, TrainerRepository trainerRepository,
                        BookingRepository bookingRepository, ClassRules classRules, Clock clock) {
        this.gymClassRepository = gymClassRepository;
        this.trainerRepository = trainerRepository;
        this.bookingRepository = bookingRepository;
        this.classRules = classRules;
        this.clock = clock;
    }

    public GymClass createClass(String name, Long trainerId, LocalDateTime start,
                                Integer capacity, Integer durationMinutes) {
        classRules.validateDetails(name, capacity, durationMinutes);
        Trainer trainer = trainerRepository.findById(trainerId == null ? -1L : trainerId)
                .orElseThrow(() -> new BusinessException("Please choose a trainer"));
        classRules.validateTime(start, durationMinutes, LocalDateTime.now(clock));

        LocalDateTime end = start.plusMinutes(durationMinutes);
        for (GymClass existing : gymClassRepository.findByTrainer_IdAndStatus(trainer.getId(), ClassStatus.SCHEDULED)) {
            if (classRules.overlaps(start, end, existing.getStartTime(), existing.getEndTime())) {
                throw new BusinessException("Trainer is already booked at this time");
            }
        }
        return gymClassRepository.save(new GymClass(name.trim(), trainer, start, durationMinutes, capacity));
    }

    /** Cancels the class and, free of charge, every confirmed or waitlisted booking in it. */
    public void cancelClass(Long classId) {
        GymClass gymClass = findClass(classId);
        gymClass.setStatus(ClassStatus.CANCELLED);
        gymClassRepository.save(gymClass);
        cancelBookings(classId, BookingStatus.CONFIRMED);
        cancelBookings(classId, BookingStatus.WAITLISTED);
    }

    private void cancelBookings(Long classId, BookingStatus status) {
        for (Booking booking : bookingRepository.findByGymClass_IdAndStatusOrderByCreatedAtAsc(classId, status)) {
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setFee(CancellationPolicy.FREE);
            bookingRepository.save(booking);
        }
    }

    public Trainer addTrainer(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Trainer name is required");
        }
        return trainerRepository.save(new Trainer(name.trim()));
    }

    @Transactional(readOnly = true)
    public List<GymClass> upcomingClasses() {
        LocalDateTime now = LocalDateTime.now(clock);
        return gymClassRepository.findByStatusAndStartTimeBetweenOrderByStartTimeAsc(
                ClassStatus.SCHEDULED, now.minusHours(2), now.plusDays(TIMETABLE_DAYS));
    }

    @Transactional(readOnly = true)
    public List<GymClass> allClasses() {
        return gymClassRepository.findAllByOrderByStartTimeDesc();
    }

    @Transactional(readOnly = true)
    public List<Trainer> trainers() {
        return trainerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public GymClass findClass(Long classId) {
        return gymClassRepository.findById(classId)
                .orElseThrow(() -> new BusinessException("Class not found"));
    }
}
