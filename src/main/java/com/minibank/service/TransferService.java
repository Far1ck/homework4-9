package com.minibank.service;

import com.minibank.configuration.TransferProperties;
import com.minibank.dto.TransferRequest;
import com.minibank.entity.Account;
import com.minibank.entity.Transaction;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.InsufficientFundsException;
import com.minibank.repository.AccountRepository;
import com.minibank.repository.TransactionRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final TransferProperties transferProperties;

    public TransferService(AccountRepository accountRepository, TransactionRepository transactionRepository, TransferProperties transferProperties) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.transferProperties = transferProperties;
    }

    @Transactional
    public void transfer(TransferRequest request) throws AccountNotFountException, InsufficientFundsException {
        if (Objects.equals(request.fromAccountId(), request.toAccountId())) {
            throw new IllegalArgumentException("Cannot transfer money to the same account");
        }
        if (request.amount().compareTo(transferProperties.threshold()) > 0) {
            throw new IllegalArgumentException("The upper limit for a single fund transfer has been exceeded");
        }
        Long firstId = Math.min(request.fromAccountId(), request.toAccountId());
        Long secondId = Math.max(request.fromAccountId(), request.toAccountId());

        Account first = accountRepository.findByIdWithLock(firstId).orElseThrow(() -> new AccountNotFountException("Account not found: " + firstId));
        Account second = accountRepository.findByIdWithLock(secondId).orElseThrow(() -> new AccountNotFountException("Account not found: " + secondId));

        Account from = Objects.equals(firstId, request.fromAccountId()) ? first : second;
        Account to = Objects.equals(firstId, request.toAccountId()) ? first : second;


        if (from.getBalance().compareTo(request.amount()) < 0) {
            throw new InsufficientFundsException("Insufficient funds on account " + request.fromAccountId());
        }

        LocalDateTime now = LocalDateTime.now();

        from.setBalance(from.getBalance().subtract(request.amount()));
        transactionRepository.save(new Transaction(null, from, request.amount().negate(), "TRANSFER_OUT", now));
        to.setBalance(to.getBalance().add(request.amount()));
        transactionRepository.save(new Transaction(null, to, request.amount(), "TRANSFER_IN", now));
    }
}
