package com.minibank.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record TransferRequest(
        @NotNull(message = "Sender ID is required")
        @Positive(message = "Sender ID must be positive")
        Long fromAccountId,

        @NotNull(message = "Recipient ID is required")
        @Positive(message = "Recipient ID must be positive")
        Long toAccountId,

        @NotNull(message = "Transfer amount is required")
        @DecimalMin(value = "0.01", message = "Minimum transfer amount: 0.01")
        @Digits(integer = 12, fraction = 2, message = "Invalid amount format (maximum 2 decimal places)")
        BigDecimal amount) {
}
