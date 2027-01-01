package com.gymapp.service;

import com.gymapp.domain.ClassStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.domain.Trainer;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.BookingRepository;
import com.gymapp.repository.GymClassRepository;
import com.gymapp.repository.TrainerRepository;
import com.gymapp.rules.ClassRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Requirement #12: Class time and trainer schedule (service part).
 * Method under test: ClassService.createClass(...) - the trainer lookup and the loop that
 * rejects a class overlapping one of the trainer's scheduled classes.
 * The repositories are replaced with Mockito mocks, so no database is needed.
 */
@Tag("requirement-12")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Requirement #12: Class time and trainer schedule (ClassService)")
class ClassScheduleServiceTest {

    /** 29 Dec 2026 10:00 in Amman (UTC+3). */
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-29T07:00:00Z"), ZoneId.of("Asia/Amman"));
    /** The new class: 30 Dec 18:00, 60 minutes. */
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 30, 18, 0);
    private static final String BUSY = "Trainer is already booked at this time";

    @Mock
    private GymClassRepository gymClassRepository;
    @Mock
    private TrainerRepository trainerRepository;
    @Mock
    private BookingRepository bookingRepository;

    private ClassService service;
    private Trainer hana;

    @BeforeEach
    void setUp() {
        service = new ClassService(gymClassRepository, trainerRepository, bookingRepository,
                new ClassRules(), FIXED_CLOCK);
        hana = new Trainer("Hana");
        hana.setId(1L);
        when(trainerRepository.findById(1L)).thenReturn(Optional.of(hana));
        when(gymClassRepository.save(any(GymClass.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    /** Hana already teaches one class at the given hours on 30 Dec. */
    private void givenHanaTeaches(int startHour, int startMinute, int minutes) {
        GymClass existing = new GymClass("Spin", hana, LocalDateTime.of(2026, 12, 30, startHour, startMinute), minutes, 10);
        when(gymClassRepository.findByTrainer_IdAndStatus(1L, ClassStatus.SCHEDULED)).thenReturn(List.of(existing));
    }

    private GymClass createHiit(Long trainerId) {
        return service.createClass("HIIT", trainerId, START, 15, 60);
    }

    @Nested
    @DisplayName("Equivalence partitions (trainer schedule)")
    class EquivalencePartitions {

        @Test
        @DisplayName("12-1-6: trainer has no clashing class -> class scheduled")
        void trainerFree() {
            givenHanaTeaches(16, 0, 60);
            GymClass created = createHiit(1L);
            assertAll(
                    () -> assertEquals("HIIT", created.getName()),
                    () -> assertEquals(ClassStatus.SCHEDULED, created.getStatus())
            );
        }

        @Test
        @DisplayName("12-1-4: trainer already teaching 18:30-19:30 -> " + BUSY)
        void trainerBusy() {
            givenHanaTeaches(18, 30, 60);
            BusinessException e = assertThrows(BusinessException.class, () -> createHiit(1L));
            assertEquals(BUSY, e.getMessage());
            verify(gymClassRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Table 12-3: Statement coverage (createClass)")
    class StatementCoverage {

        @Test
        @DisplayName("12-3-6: no trainer chosen reaches the orElseThrow line")
        void noTrainer() {
            BusinessException e = assertThrows(BusinessException.class, () -> createHiit(null));
            assertEquals("Please choose a trainer", e.getMessage());
        }

        @Test
        @DisplayName("12-3-7: trainer's other class 17:00-18:00 -> loop finishes and the class is saved")
        void saved() {
            givenHanaTeaches(17, 0, 60);
            assertEquals("HIIT", createHiit(1L).getName());
            verify(gymClassRepository).save(any(GymClass.class));
        }

        @Test
        @DisplayName("12-3-8: trainer's other class 18:30-19:30 reaches the overlap throw")
        void overlapThrow() {
            givenHanaTeaches(18, 30, 60);
            BusinessException e = assertThrows(BusinessException.class, () -> createHiit(1L));
            assertEquals(BUSY, e.getMessage());
        }
    }

    @Nested
    @DisplayName("Table 12-4: Branch coverage (createClass)")
    class BranchCoverage {

        @Test
        @DisplayName("12-4-10: D5 (trainerId == null) true")
        void d5True() {
            BusinessException e = assertThrows(BusinessException.class, () -> createHiit(null));
            assertEquals("Please choose a trainer", e.getMessage());
        }

        @Test
        @DisplayName("12-4-11: D5 false, loop runs once and ends, D7 (overlap) false")
        void d7False() {
            givenHanaTeaches(17, 0, 60);
            assertEquals(ClassStatus.SCHEDULED, createHiit(1L).getStatus());
        }

        @Test
        @DisplayName("12-4-12: D7 (overlap) true")
        void d7True() {
            givenHanaTeaches(18, 30, 60);
            BusinessException e = assertThrows(BusinessException.class, () -> createHiit(1L));
            assertEquals(BUSY, e.getMessage());
        }
    }
}
