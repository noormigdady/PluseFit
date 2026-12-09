package com.gymapp.rules;

/**
 * Requirement #3: account lock after repeated failed logins.
 */
public class LoginPolicy {

    public static final int MAX_FAILED_ATTEMPTS = 5;

    /** True when the failure count after this attempt reaches the limit. */
    public boolean shouldLock(int failuresAfterAttempt) {
        return failuresAfterAttempt >= MAX_FAILED_ATTEMPTS;
    }

    public int attemptsLeft(int failuresAfterAttempt) {
        return Math.max(0, MAX_FAILED_ATTEMPTS - failuresAfterAttempt);
    }

    /** Message shown after a wrong password that did not lock the account. */
    public String failureMessage(int failuresAfterAttempt) {
        int left = attemptsLeft(failuresAfterAttempt);
        return "Invalid credentials, " + left + (left == 1 ? " attempt left" : " attempts left");
    }
}
