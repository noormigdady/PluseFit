package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class PasswordValidatorTest {

    private final PasswordValidator validator = new PasswordValidator();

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
        assertThrows(BusinessException.class, () -> validator.validate(pw));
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
        assertThrows(BusinessException.class,
                () -> validator.validate("Aa@1" + "x".repeat(17)));                       // 21
    }

    @ParameterizedTest
    @ValueSource(strings = {"secure@123", "Secure@abc", "Secure1234"})
    @DisplayName("Missing uppercase, digit or special is rejected")
    void missingCharacterType(String pw) {
        assertThrows(BusinessException.class, () -> validator.validate(pw));
    }
}