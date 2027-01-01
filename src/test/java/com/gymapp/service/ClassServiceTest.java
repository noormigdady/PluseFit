
package com.gymapp.service;

import com.gymapp.domain.ClassStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.domain.Trainer;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.GymClassRepository;
import com.gymapp.repository.TrainerRepository;
import com.gymapp.rules.ClassRules;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClassServiceTest {

    @Mock
    private GymClassRepository gymClassRepository;

    @Mock
    private TrainerRepository trainerRepository;

    @Mock
    private ClassRules classRules;

    private ClassService service;

    private final Long trainerId = 1L;
    private final Long classId = 10L;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-01-01T10:00:00Z"),
                ZoneOffset.UTC
        );

        service = new ClassService(
                gymClassRepository,
                trainerRepository,
                classRules,
                clock
        );
    }

    // Test 1: Create class successfully
    @Test
    void createClassSuccessfully() {

        Trainer trainer = mock(Trainer.class);

        when(trainerRepository.findById(trainerId))
                .thenReturn(Optional.of(trainer));

        when(trainer.getId()).thenReturn(trainerId);

        when(gymClassRepository
                .findByTrainer_IdAndStatus(
                        trainerId, ClassStatus.SCHEDULED))
                .thenReturn(List.of());

        when(gymClassRepository.save(any(GymClass.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GymClass result = service.createClass(
                "Yoga",
                trainerId,
                LocalDateTime.of(2026, 1, 2, 10, 0),
                60,
                15
        );

        assertNotNull(result);

        verify(gymClassRepository).save(any(GymClass.class));
    }

    // Test 2: Reject unknown trainer
    @Test
    void createClassRejectsUnknownTrainer() {

        when(trainerRepository.findById(trainerId))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> service.createClass(
                        "Yoga",
                        trainerId,
                        LocalDateTime.of(2026, 1, 2, 10, 0),
                        60,
                        15
                )
        );

        verify(gymClassRepository, never())
                .save(any(GymClass.class));
    }

    // Test 3: Cancel class successfully
    @Test
    void cancelClassSuccessfully() {

        GymClass gymClass = mock(GymClass.class);

        when(gymClassRepository.findById(classId))
                .thenReturn(Optional.of(gymClass));

        service.cancelClass(classId);

        verify(gymClass).setStatus(ClassStatus.CANCELLED);

        verify(gymClassRepository).save(gymClass);
    }

    // Test 4: Add trainer successfully
    @Test
    void addTrainerSuccessfully() {

        when(trainerRepository.save(any(Trainer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Trainer result = service.addTrainer("John");

        assertNotNull(result);

        verify(trainerRepository).save(any(Trainer.class));
    }

    // Test 5: Reject empty trainer name
    @Test
    void addTrainerRejectsBlankName() {

        assertThrows(
                BusinessException.class,
                () -> service.addTrainer(" ")
        );

        verify(trainerRepository, never())
                .save(any(Trainer.class));
    }

    // Test 6: Retrieve upcoming classes
    @Test
    void upcomingClassesReturnsList() {

        List<GymClass> classes = List.of(
                mock(GymClass.class),
                mock(GymClass.class)
        );

        when(gymClassRepository
                .findByStatusAndStartTimeBetweenOrderByStartTimeAsc(
                        eq(ClassStatus.SCHEDULED),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)
                ))
                .thenReturn(classes);

        List<GymClass> result = service.upcomingClasses();

        assertEquals(2, result.size());
    }

    // Test 7: Retrieve all classes
    @Test
    void allClassesReturnsList() {

        List<GymClass> classes = List.of(
                mock(GymClass.class),
                mock(GymClass.class)
        );

        when(gymClassRepository.findAllByOrderByStartTimeDesc())
                .thenReturn(classes);

        List<GymClass> result = service.allClasses();

        assertEquals(2, result.size());
    }

    // Test 8: Reject unknown class ID
    @Test
    void findClassRejectsUnknownId() {

        when(gymClassRepository.findById(classId))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> service.findClass(classId)
        );
    }
}
