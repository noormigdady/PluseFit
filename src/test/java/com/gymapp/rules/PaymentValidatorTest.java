package com.gymapp.rules;

import com.gymapp.exception.BusinessException;
import java.math.BigDecimal;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaymentValidatorTest {

    private final PaymentValidator validator = new PaymentValidator();
    private final YearMonth currentMonth = YearMonth.of(2026, 12);
    private final BigDecimal price = new BigDecimal("30.00");

    @Test
    void acceptValidCard() {
        assertDoesNotThrow(() -> validator.validate(
                "1234567812345678",
                YearMonth.of(2027, 5),
                price, price, currentMonth
        ));
    }

    @Test
    void rejectShortCardNumber() {
        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> validator.validate(
                        "12345678", YearMonth.of(2027, 5),
                        price, price, currentMonth
                )
        );
        assertEquals("Card number must be 16 digits", ex.getMessage());
    }

    @Test
    void rejectFifteenDigitCardNumber() {
        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> validator.validate(
                        "123456781234567", YearMonth.of(2027, 5),
                        price, price, currentMonth
                )
        );
        assertEquals("Card number must be 16 digits", ex.getMessage());
    }

    @Test
    void rejectLongCardNumber() {
        assertThrows(BusinessException.class, () ->
                validator.validate(
                        "12345678123456789", YearMonth.of(2027, 5),
                        price, price, currentMonth
                )
        );
    }

    @Test
    void rejectLettersInCardNumber() {
        assertThrows(BusinessException.class, () ->
                validator.validate(
                        "12345678123456AB", YearMonth.of(2027, 5),
                        price, price, currentMonth
                )
        );
    }

    @Test
    void acceptCardNumberWithSpaces() {
        assertDoesNotThrow(() -> validator.validate(
                "1234 5678 1234 5678",
                YearMonth.of(2027, 5),
                price, price, currentMonth
        ));
    }

    @Test
    void rejectNullExpiryDate() {
        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> validator.validate(
                        "1234567812345678", null,
                        price, price, currentMonth
                )
        );
        assertEquals("Card expiry is required", ex.getMessage());
    }

    @Test
    void rejectExpiredCard() {
        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> validator.validate(
                        "1234567812345678",
                        YearMonth.of(2026, 11),
                        price, price, currentMonth
                )
        );
        assertEquals("Card has expired", ex.getMessage());
    }

    @Test
    void acceptCardExpiringThisMonth() {
        assertDoesNotThrow(() -> validator.validate(
                "1234567812345678",
                currentMonth,
                price, price, currentMonth
        ));
    }

    @Test
    void rejectWrongAmount() {
        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> validator.validate(
                        "1234567812345678",
                        YearMonth.of(2027, 5),
                        new BigDecimal("29.00"),
                        price,
                        currentMonth
                )
        );
        assertEquals(
                "Amount does not match the plan price",
                ex.getMessage()
        );
    }

    @Test
    void rejectNullAmount() {
        assertThrows(BusinessException.class, () ->
                validator.validate(
                        "1234567812345678",
                        YearMonth.of(2027, 5),
                        null, price, currentMonth
                )
        );
    }
    
    @Test
    void rejectNullCardNumber() {
        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> validator.validate(
                        null,
                        YearMonth.of(2027, 5),
                        price, price, currentMonth
                )
        );

        assertEquals(
                "Card number must be 16 digits",
                ex.getMessage()
        );
    }

}