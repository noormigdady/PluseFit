package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class PasswordValidatorTest {

    private static final String LENGTH_MESSAGE = "Password must be 8–20 characters";

    private final PasswordValidator validator = new PasswordValidator();

    /** Checks that the password is rejected by the expected rule. */
    private void assertRejected(String password, String message) {
        BusinessException e = assertThrows(BusinessException.class, () -> validator.validate(password));
        assertEquals(message, e.getMessage());
    }

    @Test
    @DisplayName("Valid password is accepted")
    void validPassword() {
        assertDoesNotThrow(() -> validator.validate("Secure@123"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Abc@123"})   // null, empty, 7 chars
    @DisplayName("Null, empty or too short is rejected")
    void tooShort(String pw) {
        assertRejected(pw, LENGTH_MESSAGE);
    }

    @Test
    @DisplayName("Length boundaries 8 and 20 accepted")
    void lengthBoundariesValid() {
        assertDoesNotThrow(() -> validator.validate("Abcd@123"));                         // 8
        assertDoesNotThrow(() -> validator.validate("Aa@1" + "x".repeat(16)));            // 20
    }

    @Test
    @DisplayName("Length 21 rejected")
    void tooLong() {
        assertRejected("Aa@1" + "x".repeat(17), LENGTH_MESSAGE);                          // 21
    }

    @ParameterizedTest
    @CsvSource({
            "secure@123, Password must contain an uppercase letter",
            "Secure@abc, Password must contain at least one digit",
            "Secure1234, Password must contain a special character"
    })
    @DisplayName("Missing uppercase, digit or special is rejected")
    void missingCharacterType(String pw, String message) {
        assertRejected(pw, message);
    }
}
