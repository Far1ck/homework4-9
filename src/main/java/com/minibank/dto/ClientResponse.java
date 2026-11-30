package com.minibank.dto;

import java.math.BigDecimal;
import java.util.List;

public record ClientResponse(Long id, String name, String email, List<Account> accounts) {

    public record Account(Long id, String accountNumber, BigDecimal balance) {
    }
}
