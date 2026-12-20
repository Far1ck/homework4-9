package com.minibank.service;

import com.minibank.configuration.TransferProperties;
import com.minibank.dto.TransferRequest;
import com.minibank.entity.Account;
import com.minibank.entity.Client;
import com.minibank.entity.Transaction;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.InsufficientFundsException;
import com.minibank.repository.AccountRepository;
import com.minibank.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TransferServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private TransferProperties transferProperties;

    @InjectMocks
    private TransferService transferService;

    @Test
    void transfer_WhenValidRequest_ShouldUpdateBalancesAndSaveTwoTransactions() throws AccountNotFountException, InsufficientFundsException {

        Long fromId = 1L;
        Long toId = 2L;
        BigDecimal amount = new BigDecimal("200.00");
        TransferRequest request = new TransferRequest(fromId, toId, amount);

        Client client = new Client(1L, "Иван", "ivan@example.com");
        Account fromAccount = new Account(fromId, client, "40817810000000000001", new BigDecimal("500.00"));
        Account toAccount = new Account(toId, client, "40817810000000000002", new BigDecimal("100.00"));

        when(transferProperties.threshold()).thenReturn(new BigDecimal("1000.00"));
        when(accountRepository.findByIdWithLock(fromId)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findByIdWithLock(toId)).thenReturn(Optional.of(toAccount));


        transferService.transfer(request);

        assertEquals(new BigDecimal("300.00"), fromAccount.getBalance());
        assertEquals(new BigDecimal("300.00"), toAccount.getBalance());

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, times(2)).save(transactionCaptor.capture());

        List<Transaction> savedTransactions = transactionCaptor.getAllValues();

        Transaction outTx = savedTransactions.get(0);
        assertNull(outTx.getId());
        assertEquals(fromAccount, outTx.getAccount());
        assertEquals(new BigDecimal("-200.00"), outTx.getAmount());
        assertEquals("TRANSFER_OUT", outTx.getType());
        assertNotNull(outTx.getTimestamp());

        Transaction inTx = savedTransactions.get(1);
        assertNull(inTx.getId());
        assertEquals(toAccount, inTx.getAccount());
        assertEquals(new BigDecimal("200.00"), inTx.getAmount());
        assertEquals("TRANSFER_IN", inTx.getType());
        assertEquals(outTx.getTimestamp(), inTx.getTimestamp());
    }

    @Test
    void transfer_WhenFromIdGreaterThanToId_ShouldLockAccountsInAscendingOrder() throws AccountNotFountException, InsufficientFundsException {

        Long fromId = 5L;
        Long toId = 2L;
        BigDecimal amount = new BigDecimal("50.00");
        TransferRequest request = new TransferRequest(fromId, toId, amount);

        Client client = new Client(1L, "Иван", "ivan@example.com");
        Account fromAccount = new Account(fromId, client, "40817810000000000005", new BigDecimal("100.00"));
        Account toAccount = new Account(toId, client, "40817810000000000002", new BigDecimal("100.00"));

        when(transferProperties.threshold()).thenReturn(new BigDecimal("1000.00"));
        when(accountRepository.findByIdWithLock(toId)).thenReturn(Optional.of(toAccount));
        when(accountRepository.findByIdWithLock(fromId)).thenReturn(Optional.of(fromAccount));

        transferService.transfer(request);

        InOrder inOrder = inOrder(accountRepository);
        inOrder.verify(accountRepository).findByIdWithLock(2L);
        inOrder.verify(accountRepository).findByIdWithLock(5L);

        assertEquals(new BigDecimal("50.00"), fromAccount.getBalance());
        assertEquals(new BigDecimal("150.00"), toAccount.getBalance());
    }

    @Test
    void transfer_WhenSameAccount_ShouldThrowIllegalArgumentException() {
        TransferRequest request = new TransferRequest(1L, 1L, new BigDecimal("100.00"));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(request)
        );

        assertEquals("Cannot transfer money to the same account", exception.getMessage());
        verifyNoInteractions(accountRepository, transactionRepository);
    }

    @Test
    void transfer_WhenAmountExceedsThreshold_ShouldThrowIllegalArgumentException() {

        TransferRequest request = new TransferRequest(1L, 2L, new BigDecimal("1000.01"));
        when(transferProperties.threshold()).thenReturn(new BigDecimal("1000.00"));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(request)
        );

        assertEquals("The upper limit for a single fund transfer has been exceeded", exception.getMessage());
        verifyNoInteractions(accountRepository, transactionRepository);
    }

    @Test
    void transfer_WhenAccountNotFound_ShouldThrowAccountNotFountException() {

        Long fromId = 1L;
        Long toId = 99L;
        TransferRequest request = new TransferRequest(fromId, toId, new BigDecimal("100.00"));

        Client client = new Client(1L, "Иван", "ivan@example.com");
        Account fromAccount = new Account(fromId, client, "40817810000000000001", new BigDecimal("500.00"));

        when(transferProperties.threshold()).thenReturn(new BigDecimal("1000.00"));
        when(accountRepository.findByIdWithLock(fromId)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findByIdWithLock(toId)).thenReturn(Optional.empty());

        AccountNotFountException exception = assertThrows(
                AccountNotFountException.class,
                () -> transferService.transfer(request)
        );

        assertEquals("Account not found: " + toId, exception.getMessage());
        assertEquals(new BigDecimal("500.00"), fromAccount.getBalance());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void transfer_WhenInsufficientFunds_ShouldThrowInsufficientFundsException() {

        Long fromId = 1L;
        Long toId = 2L;
        TransferRequest request = new TransferRequest(fromId, toId, new BigDecimal("600.00"));

        Client client = new Client(1L, "Иван", "ivan@example.com");
        Account fromAccount = new Account(fromId, client, "40817810000000000001", new BigDecimal("500.00"));
        Account toAccount = new Account(toId, client, "40817810000000000002", new BigDecimal("100.00"));

        when(transferProperties.threshold()).thenReturn(new BigDecimal("1000.00"));
        when(accountRepository.findByIdWithLock(fromId)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findByIdWithLock(toId)).thenReturn(Optional.of(toAccount));

        InsufficientFundsException exception = assertThrows(
                InsufficientFundsException.class,
                () -> transferService.transfer(request)
        );

        assertEquals("Insufficient funds on account " + fromId, exception.getMessage());
        assertEquals(new BigDecimal("500.00"), fromAccount.getBalance());
        assertEquals(new BigDecimal("100.00"), toAccount.getBalance());
        verify(transactionRepository, never()).save(any());
    }
}
