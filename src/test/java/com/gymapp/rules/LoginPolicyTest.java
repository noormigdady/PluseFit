
package com.gymapp.rules;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoginPolicyTest {

    private final LoginPolicy loginPolicy = new LoginPolicy();

    @Test
    void shouldNotLockBeforeFifthFailedAttempt() {
        assertFalse(loginPolicy.shouldLock(4));
    }

    @Test
    void shouldLockAtFifthFailedAttempt() {
        assertTrue(loginPolicy.shouldLock(5));
    }

    @Test
    void shouldLockAfterFifthFailedAttempt() {
        assertTrue(loginPolicy.shouldLock(6));
    }

    @Test
    void shouldReturnOneAttemptLeft() {
        assertEquals(1, loginPolicy.attemptsLeft(4));
    }

    @Test
    void shouldReturnZeroAttemptsLeftAtLimit() {
        assertEquals(0, loginPolicy.attemptsLeft(5));
    }

    @Test
    void shouldNotReturnNegativeAttemptsLeft() {
        assertEquals(0, loginPolicy.attemptsLeft(6));
    }

    @Test
    void shouldShowSingularFailureMessage() {
        assertEquals(
                "Invalid credentials, 1 attempt left",
                loginPolicy.failureMessage(4)
        );
    }

    @Test
    void shouldShowPluralFailureMessage() {
        assertEquals(
                "Invalid credentials, 3 attempts left",
                loginPolicy.failureMessage(2)
        );
    }
}
