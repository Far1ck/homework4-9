package com.minibank.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record TransactionEvent(
        UUID eventId,
        Long fromAccountId,
        Long toAccountId,
        BigDecimal amount,
        LocalDateTime timestamp
) {}
