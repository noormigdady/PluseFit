
package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class ClassRulesTest {

    private final ClassRules rules = new ClassRules();

    // Requirement #11: Create a Class Tests

    @Test
    @DisplayName("Valid class details are accepted")
    void validClassDetails() {
        assertDoesNotThrow(
            () -> rules.validateDetails("Yoga", 15, 60)
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void missingClassName(String name) {
        BusinessException e = assertThrows(
            BusinessException.class,
            () -> rules.validateDetails(name, 15, 60)
        );
        assertEquals("Class name is required", e.getMessage());
    }

    @Test
    void capacityBoundariesAreAccepted() {
        assertDoesNotThrow(
            () -> rules.validateDetails("Yoga", 1, 60)
        );
        assertDoesNotThrow(
            () -> rules.validateDetails("Yoga", 30, 60)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 31})
    void capacityOutsideRange(int capacity) {
        assertThrows(
            BusinessException.class,
            () -> rules.validateDetails("Yoga", capacity, 60)
        );
    }

    @Test
    void nullCapacity() {
        assertThrows(
            BusinessException.class,
            () -> rules.validateDetails("Yoga", null, 60)
        );
    }

    @Test
    void durationBoundariesAreAccepted() {
        assertDoesNotThrow(
            () -> rules.validateDetails("Yoga", 15, 30)
        );
        assertDoesNotThrow(
            () -> rules.validateDetails("Yoga", 15, 120)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {29, 121})
    void durationOutsideRange(int duration) {
        assertThrows(
            BusinessException.class,
            () -> rules.validateDetails("Yoga", 15, duration)
        );
    }

    @Test
    void nullDuration() {
        assertThrows(
            BusinessException.class,
            () -> rules.validateDetails("Yoga", 15, null)
        );
    }
}
