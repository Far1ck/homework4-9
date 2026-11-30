package com.minibank.dto;

import java.math.BigDecimal;

public record AccountResponse(Long id, String accountNumber, Client client, BigDecimal balance) {

    public record Client(Long id, String name, String email) {
    }
}
