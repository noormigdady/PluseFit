package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class CancellationPolicyTest {

    private final CancellationPolicy policy = new CancellationPolicy();

    @Test
    @DisplayName("Negative minutes: class already started")
    void alreadyStarted() {
        BusinessException e = assertThrows(BusinessException.class, () -> policy.fee(-1));
        assertEquals("Class has already started", e.getMessage());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 60, 119})
    @DisplayName("Under 2 hours: very late fee 5.00")
    void veryLate(long minutes) {
        assertEquals(CancellationPolicy.VERY_LATE_FEE, policy.fee(minutes));
    }

    @ParameterizedTest
    @ValueSource(longs = {120, 600, 1440})
    @DisplayName("2 hours up to 1 day: late fee 2.00")
    void late(long minutes) {
        assertEquals(CancellationPolicy.LATE_FEE, policy.fee(minutes));
    }

    @ParameterizedTest
    @ValueSource(longs = {1441, 5000})
    @DisplayName("More than 1 day: free")
    void free(long minutes) {
        assertEquals(CancellationPolicy.FREE, policy.fee(minutes));
    }
}