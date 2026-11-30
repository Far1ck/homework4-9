package com.minibank.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record OpenAccountRequest(
        @NotNull(message = "Client ID must not be empty")
        @Positive(message = "Client ID must be positive")
        Long clientId,

        @NotBlank(message = "The account number must not be empty")
        String accountNumber,

        @DecimalMin(value = "0.0", message = "The balance can not be negative")
        @Digits(integer = 12, fraction = 2, message = "Invalid amount format (maximum 2 decimal places)")
        BigDecimal balance) {

    public OpenAccountRequest {
        if (balance == null) {
            balance = BigDecimal.ZERO;
        }
    }
}
