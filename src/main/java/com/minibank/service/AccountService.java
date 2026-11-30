package com.minibank.service;

import com.minibank.dto.AccountResponse;
import com.minibank.dto.OpenAccountRequest;
import com.minibank.entity.Account;
import com.minibank.entity.Client;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.ClientNotFoundException;
import com.minibank.repository.AccountRepository;
import com.minibank.repository.ClientRepository;
import org.springframework.stereotype.Service;

import static com.minibank.dto.mapper.AccountMapper.accountToResponse;

@Service
public class AccountService {
    private final AccountRepository accountRepository;
    private final ClientRepository clientRepository;

    public AccountService(AccountRepository accountRepository, ClientRepository clientRepository) {
        this.accountRepository = accountRepository;
        this.clientRepository = clientRepository;
    }

    public AccountResponse openAccount(OpenAccountRequest request) throws ClientNotFoundException {
        Client client = clientRepository.findById(request.clientId()).orElseThrow(() -> new ClientNotFoundException("Client not found: " + request.clientId()));
        return accountToResponse(accountRepository.save(new Account(null, client, request.accountNumber(), request.balance())));
    }

    public AccountResponse getAccount(Long accountId) throws AccountNotFountException {
        return accountToResponse(accountRepository.findById(accountId).orElseThrow(() -> new AccountNotFountException("Account not found: " + accountId)));
    }
}
