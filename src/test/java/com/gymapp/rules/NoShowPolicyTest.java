package com.gymapp.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NoShowPolicyTest {

    private final NoShowPolicy policy = new NoShowPolicy();
    private final LocalDate today = LocalDate.of(2026, 12, 19);

    @Test
    @DisplayName("Empty list has zero no-shows")
    void emptyList() {
        assertEquals(0, policy.countRecent(List.of(), today));
    }

    @Test
    @DisplayName("Today and 30 days ago are counted")
    void windowBoundariesCounted() {
        assertEquals(2, policy.countRecent(
                List.of(today, today.minusDays(30)), today));
    }

    @Test
    @DisplayName("31 days ago and future dates are not counted")
    void outsideWindowNotCounted() {
        assertEquals(0, policy.countRecent(
                List.of(today.minusDays(31), today.plusDays(1)), today));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    @DisplayName("Below the limit: not blocked")
    void belowLimit(int count) {
        assertFalse(policy.shouldBlock(count));
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    @DisplayName("At or above the limit: blocked")
    void atOrAboveLimit(int count) {
        assertTrue(policy.shouldBlock(count));
    }

    @Test
    @DisplayName("Block lasts 14 days")
    void blockedUntilDate() {
        assertEquals(today.plusDays(14), policy.blockedUntil(today));
    }

    @Test
    @DisplayName("No block date means not blocked")
    void noBlockDate() {
        assertFalse(policy.isBlocked(null, today));
    }

    @Test
    @DisplayName("Before the block end date: blocked")
    void beforeEnd() {
        assertTrue(policy.isBlocked(today.plusDays(1), today));
    }

    @Test
    @DisplayName("On the block end date: not blocked")
    void onEndDate() {
        assertFalse(policy.isBlocked(today, today));
    }

    @Test
    @DisplayName("After the block end date: not blocked")
    void afterEnd() {
        assertFalse(policy.isBlocked(today.minusDays(1), today));
    }
}