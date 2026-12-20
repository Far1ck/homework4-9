package com.minibank.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minibank.dto.TransferRequest;
import com.minibank.entity.Account;
import com.minibank.entity.Client;
import com.minibank.entity.Transaction;
import com.minibank.repository.AccountRepository;
import com.minibank.repository.ClientRepository;
import com.minibank.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
public class TransferIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private AccountRepository accountRepository;

    @SpyBean
    private TransactionRepository transactionRepository;

    private Account fromAccount;
    private Account toAccount;

    @BeforeEach
    void setUp() {
        // Очищаем таблицы в правильном порядке (учитывая внешние ключи)
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        clientRepository.deleteAll();

        Client client = clientRepository.save(new Client(null, "Иван Иванов", "ivan@example.com"));
        fromAccount = accountRepository.save(new Account(null, client, "40817810000000000001", new BigDecimal("500.00")));
        toAccount = accountRepository.save(new Account(null, client, "40817810000000000002", new BigDecimal("100.00")));
    }

    @Test
    void transfer_WhenValidRequest_ShouldTransferMoneyAndCommitToDatabase() throws Exception {

        TransferRequest request = new TransferRequest(
                fromAccount.getId(),
                toAccount.getId(),
                new BigDecimal("200.00")
        );

        mockMvc.perform(post("/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().string("The funds have been successfully transferred: 200.00"));

        Account updatedFrom = accountRepository.findById(fromAccount.getId()).orElseThrow();
        Account updatedTo = accountRepository.findById(toAccount.getId()).orElseThrow();

        assertEquals(0, new BigDecimal("300.00").compareTo(updatedFrom.getBalance()));
        assertEquals(0, new BigDecimal("300.00").compareTo(updatedTo.getBalance()));

        List<Transaction> transactions = transactionRepository.findAll();
        assertEquals(2, transactions.size());
    }

    @Test
    void transfer_WhenInsufficientFunds_ShouldReturn400AndNotChangeBalances() throws Exception {

        TransferRequest request = new TransferRequest(
                fromAccount.getId(),
                toAccount.getId(),
                new BigDecimal("900.00")
        );

        mockMvc.perform(post("/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Insufficient funds on account " + fromAccount.getId()));

        Account unchangedFrom = accountRepository.findById(fromAccount.getId()).orElseThrow();
        Account unchangedTo = accountRepository.findById(toAccount.getId()).orElseThrow();

        assertEquals(0, new BigDecimal("500.00").compareTo(unchangedFrom.getBalance()));
        assertEquals(0, new BigDecimal("100.00").compareTo(unchangedTo.getBalance()));
        assertEquals(0, transactionRepository.count());
    }

    @Test
    void transfer_WhenAccountNotFound_ShouldReturn404() throws Exception {

        Long nonExistentId = 99999L;
        TransferRequest request = new TransferRequest(
                fromAccount.getId(),
                nonExistentId,
                new BigDecimal("100.00")
        );

        mockMvc.perform(post("/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Account not found: " + nonExistentId));
    }

    @Test
    void transfer_WhenDatabaseFailsMidTransaction_ShouldRollbackAllChanges() throws Exception {

        TransferRequest request = new TransferRequest(
                fromAccount.getId(),
                toAccount.getId(),
                new BigDecimal("200.00")
        );

        // Имитируем внезапный сбой БД в самом конце метода transfer при сохранении второй транзакции (TRANSFER_IN).
        // К этому моменту балансы обоих счетов в памяти уже изменены, а первая транзакция (TRANSFER_OUT) уже сохранена
        doThrow(new RuntimeException("Simulated DB connection drop"))
                .when(transactionRepository)
                .save(argThat(tx -> "TRANSFER_IN".equals(tx.getType()))); // поправьте геттер, если называется иначе

        mockMvc.perform(post("/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"));

        Account rolledBackFrom = accountRepository.findById(fromAccount.getId()).orElseThrow();
        Account rolledBackTo = accountRepository.findById(toAccount.getId()).orElseThrow();

        assertEquals(0, new BigDecimal("500.00").compareTo(rolledBackFrom.getBalance()));
        assertEquals(0, new BigDecimal("100.00").compareTo(rolledBackTo.getBalance()));
        assertEquals(0, transactionRepository.count());
    }
}
