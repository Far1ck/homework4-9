package com.minibank.dto.mapper;

import com.minibank.dto.AccountResponse;
import com.minibank.entity.Account;

public class AccountMapper {
    public static AccountResponse accountToResponse(Account account) {
        return new AccountResponse(account.getId(), account.getAccountNumber(),
                new AccountResponse.Client(account.getClient().getId(),
                        account.getClient().getName(),
                        account.getClient().getEmail()),
                account.getBalance());
    }
}
