
package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationValidatorTest {

    private final RegistrationValidator validator =
            new RegistrationValidator();

    @Test
    void shouldRejectNullName() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> validator.validate(null, 25, "ahmad@test.com")
        );

        assertEquals(
                "Name must be 3–50 characters",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullAge() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> validator.validate("Ahmad Ali", null, "ahmad@test.com")
        );

        assertEquals(
                "Age must be between 16 and 70",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullEmail() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> validator.validate("Ahmad Ali", 25, null)
        );

        assertEquals(
                "Please enter a valid email",
                exception.getMessage()
        );
    }
}
