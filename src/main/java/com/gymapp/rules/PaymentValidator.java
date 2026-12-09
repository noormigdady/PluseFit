package com.gymapp.rules;

import com.gymapp.exception.BusinessException;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Requirement #5: card payment rules.
 */
public class PaymentValidator {

    public static final int CARD_LENGTH = 16;

    public void validate(String cardNumber, YearMonth cardExpiry, BigDecimal amount,
                         BigDecimal price, YearMonth currentMonth) {
        String digits = cardNumber == null ? "" : cardNumber.replace(" ", "");
        if (!digits.matches("\\d{" + CARD_LENGTH + "}")) {
            throw new BusinessException("Card number must be 16 digits");
        }
        if (cardExpiry == null) {
            throw new BusinessException("Card expiry is required");
        }
        if (cardExpiry.isBefore(currentMonth)) {
            throw new BusinessException("Card has expired");
        }
        if (amount == null || amount.compareTo(price) != 0) {
            throw new BusinessException("Amount does not match the plan price");
        }
    }
}
