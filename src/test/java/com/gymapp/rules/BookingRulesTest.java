
package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class BookingRulesTest {

    private final BookingRules rules = new BookingRules();

    @Test
    @DisplayName("Booking is accepted at minimum boundary")
    void minimumBoundary() {
        assertDoesNotThrow(() -> rules.checkWindow(60));
    }

    @Test
    @DisplayName("Booking is accepted at maximum boundary")
    void maximumBoundary() {
        assertDoesNotThrow(() -> rules.checkWindow(10080));
    }

    @Test
    @DisplayName("Booking is accepted inside the window")
    void validBookingWindow() {
        assertDoesNotThrow(() -> rules.checkWindow(1440));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 30, 59})
    @DisplayName("Booking is rejected less than one hour before class")
    void tooLateBooking(long minutes) {
        assertThrows(
            BusinessException.class,
            () -> rules.checkWindow(minutes)
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {10081, 12000})
    @DisplayName("Booking is rejected more than seven days before class")
    void tooEarlyBooking(long minutes) {
        assertThrows(
            BusinessException.class,
            () -> rules.checkWindow(minutes)
        );
    }
    // Requirement 14: Booking Limits and Full Classes

    @Test
    void memberCanBookWhenBelowLimit() {
        assertDoesNotThrow(
            () -> rules.checkMemberLimit(4)
        );
    }

    @Test
    void memberCannotBookAtMaximumLimit() {
        assertThrows(
            BusinessException.class,
            () -> rules.checkMemberLimit(5)
        );
    }

    @Test
    void classHasAvailableSpace() {
        assertTrue(rules.hasSpace(4, 5));
    }

    @Test
    void classIsFull() {
        assertFalse(rules.hasSpace(5, 5));
    }

    @Test
    void classHasNoSpaceWhenOverCapacity() {
        assertFalse(rules.hasSpace(11, 10));
    }

    @Test
    void classHasSpaceJustBelowCapacity() {
        assertTrue(rules.hasSpace(9, 10));
    }

    @Test
    void classHasNoSpaceAtExactCapacity() {
        assertFalse(rules.hasSpace(10, 10));
    }

    // Requirement 15: Waitlist

    @Test
    void firstMemberGetsPositionOne() {
        assertEquals(1, rules.waitlistPosition(0));
    }

    @Test
    void lastAvailablePositionIsTen() {
        assertEquals(10, rules.waitlistPosition(9));
    }

    @Test
    void waitlistRejectsWhenFull() {
        assertThrows(
            BusinessException.class,
            () -> rules.waitlistPosition(10)
        );
    }

    @Test
    void waitlistRejectsBeyondMaximum() {
        assertThrows(
            BusinessException.class,
            () -> rules.waitlistPosition(11)
        );
    }
}
