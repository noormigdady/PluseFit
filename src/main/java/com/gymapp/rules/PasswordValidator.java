package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

/**
 * Requirement #2: password rules.
 */
public class PasswordValidator {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 20;

    public void validate(String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw new BusinessException("Password must be 8–20 characters");
        }
        boolean hasUpper = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isLetter(c)) {
                hasSpecial = true;
            }
        }
        if (!hasUpper) {
            throw new BusinessException("Password must contain an uppercase letter");
        }
        if (!hasDigit) {
            throw new BusinessException("Password must contain at least one digit");
        }
        if (!hasSpecial) {
            throw new BusinessException("Password must contain a special character");
        }
    }
}
