package com.minibank.service;

import com.minibank.dto.AccountResponse;
import com.minibank.dto.OpenAccountRequest;
import com.minibank.entity.Account;
import com.minibank.entity.Client;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.ClientNotFoundException;
import com.minibank.repository.AccountRepository;
import com.minibank.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ClientRepository clientRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void openAccount_WhenClientExists_ShouldSaveAccountAndReturnResponse() throws ClientNotFoundException {
        Long clientId = 1L;
        BigDecimal initialBalance = new BigDecimal("1000.00");
        OpenAccountRequest request = new OpenAccountRequest(clientId, "40817810099910004312", initialBalance);

        Client existingClient = new Client(clientId, "Иван Иванов", "ivan@example.com");
        Account savedAccount = new Account(10L, existingClient, "40817810099910004312", initialBalance);

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(existingClient));
        when(accountRepository.save(any(Account.class))).thenReturn(savedAccount);

        AccountResponse response = accountService.openAccount(request);

        assertNotNull(response);
        assertEquals(10L, response.id());
        assertEquals("40817810099910004312", response.accountNumber());
        assertEquals(initialBalance, response.balance());

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(accountCaptor.capture());

        Account capturedAccount = accountCaptor.getValue();
        assertNull(capturedAccount.getId());
        assertEquals(existingClient, capturedAccount.getClient());
        assertEquals("40817810099910004312", capturedAccount.getAccountNumber());
        assertEquals(initialBalance, capturedAccount.getBalance());
    }

    @Test
    void openAccount_WhenClientDoesNotExist_ShouldThrowClientNotFoundException() {
        Long clientId = 99L;
        OpenAccountRequest request = new OpenAccountRequest(clientId, "40817810099910004312", BigDecimal.ZERO);

        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());

        ClientNotFoundException exception = assertThrows(
                ClientNotFoundException.class,
                () -> accountService.openAccount(request)
        );

        assertEquals("Client not found: " + clientId, exception.getMessage());

        verify(accountRepository, never()).save(any());
    }

    @Test
    void getAccount_WhenAccountExists_ShouldReturnAccountResponse() throws AccountNotFountException {
        Long accountId = 10L;
        BigDecimal balance = new BigDecimal("500.50");
        Client client = new Client(1L, "Иван Иванов", "ivan@example.com");
        Account account = new Account(accountId, client, "40817810099910004312", balance);

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        AccountResponse response = accountService.getAccount(accountId);

        assertNotNull(response);
        assertEquals(accountId, response.id());
        assertEquals("40817810099910004312", response.accountNumber());
        assertEquals(balance, response.balance());
        verify(accountRepository, times(1)).findById(accountId);
    }

    @Test
    void getAccount_WhenAccountDoesNotExist_ShouldThrowAccountNotFountException() {
        Long accountId = 99L;
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        AccountNotFountException exception = assertThrows(
                AccountNotFountException.class,
                () -> accountService.getAccount(accountId)
        );

        assertEquals("Account not found: " + accountId, exception.getMessage());
        verify(accountRepository, times(1)).findById(accountId);
    }
}
