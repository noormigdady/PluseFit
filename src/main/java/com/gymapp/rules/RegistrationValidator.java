package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

/**
 * Requirement #1: member registration rules.
 */
public class RegistrationValidator {

    public static final int MIN_AGE = 16;
    public static final int MAX_AGE = 70;
    public static final int MIN_NAME_LENGTH = 3;
    public static final int MAX_NAME_LENGTH = 50;

    private static final String EMAIL_PATTERN = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    public void validate(String fullName, Integer age, String email) {
        String name = fullName == null ? "" : fullName.trim();
        if (name.length() < MIN_NAME_LENGTH || name.length() > MAX_NAME_LENGTH) {
            throw new BusinessException("Name must be 3–50 characters");
        }
        if (age == null || age < MIN_AGE || age > MAX_AGE) {
            throw new BusinessException("Age must be between 16 and 70");
        }
        if (email == null || !email.trim().matches(EMAIL_PATTERN)) {
            throw new BusinessException("Please enter a valid email");
        }
    }
}
