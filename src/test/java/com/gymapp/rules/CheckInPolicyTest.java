package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class CheckInPolicyTest {

    private final CheckInPolicy policy = new CheckInPolicy();

    @ParameterizedTest
    @ValueSource(longs = {-30, -15, 0, 5, 10})
    @DisplayName("Inside the window is accepted")
    void insideWindow(long minutes) {
        assertDoesNotThrow(() -> policy.validate(minutes));
    }

    @ParameterizedTest
    @ValueSource(longs = {-31, -100})
    @DisplayName("Too early is rejected")
    void tooEarly(long minutes) {
        BusinessException e = assertThrows(BusinessException.class, () -> policy.validate(minutes));
        assertEquals("Check-in opens 30 minutes before class", e.getMessage());
    }

    @ParameterizedTest
    @ValueSource(longs = {11, 60})
    @DisplayName("Too late is rejected")
    void tooLate(long minutes) {
        BusinessException e = assertThrows(BusinessException.class, () -> policy.validate(minutes));
        assertEquals("Check-in closed 10 minutes after class start", e.getMessage());
    }
}