package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class GuestPassRulesTest {

    private final GuestPassRules rules = new GuestPassRules();

    @Test
    @DisplayName("Valid request is accepted")
    void validRequest() {
        assertDoesNotThrow(() -> rules.validate(true, 0, "Sara", 20));
    }

    @Test
    @DisplayName("Inactive member is rejected")
    void inactiveMember() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> rules.validate(false, 0, "Sara", 20));
        assertEquals("Only active members can bring guests", e.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Missing or blank guest name is rejected")
    void badName(String name) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> rules.validate(true, 0, name, 20));
        assertEquals("Guest name is required", e.getMessage());
    }

    @Test
    @DisplayName("Null age is rejected")
    void nullAge() {
        assertThrows(BusinessException.class,
                () -> rules.validate(true, 0, "Sara", null));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 15})
    @DisplayName("Age below 16 is rejected")
    void tooYoung(int age) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> rules.validate(true, 0, "Sara", age));
        assertEquals("Guests must be 16 or older", e.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {16, 17})
    @DisplayName("Age 16 and above is accepted (boundary)")
    void ageBoundaryAccepted(int age) {
        assertDoesNotThrow(() -> rules.validate(true, 0, "Sara", age));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Fewer than 2 passes used is accepted (boundary)")
    void limitBoundaryAccepted(int used) {
        assertDoesNotThrow(() -> rules.validate(true, used, "Sara", 20));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3})
    @DisplayName("2 or more passes used is rejected (boundary)")
    void limitReached(int used) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> rules.validate(true, used, "Sara", 20));
        assertEquals("Monthly guest pass limit (2) reached", e.getMessage());
    }
}