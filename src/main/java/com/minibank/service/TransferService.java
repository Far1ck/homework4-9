package com.minibank.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minibank.configuration.TransferProperties;
import com.minibank.dto.TransactionEvent;
import com.minibank.dto.TransferRequest;
import com.minibank.entity.Account;
import com.minibank.entity.Transaction;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.InsufficientFundsException;
import com.minibank.repository.AccountRepository;
import com.minibank.repository.TransactionRepository;
import org.springframework.transaction.annotation.Transactional;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final TransferProperties transferProperties;
    private final ObjectMapper objectMapper;
    private final KafkaProducer<String, String> kafkaProducer;
    private final Logger log = LoggerFactory.getLogger(TransferService.class);

    public TransferService(AccountRepository accountRepository, TransactionRepository transactionRepository, TransferProperties transferProperties, ObjectMapper objectMapper, KafkaProducer<String, String> kafkaProducer) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.transferProperties = transferProperties;
        this.objectMapper = objectMapper;
        this.kafkaProducer = kafkaProducer;
    }

    @Transactional
    public void transfer(TransferRequest request) throws AccountNotFountException, InsufficientFundsException {
        if (Objects.equals(request.fromAccountId(), request.toAccountId())) {
            throw new IllegalArgumentException("Cannot transfer money to the same account");
        }
        if (request.amount().compareTo(transferProperties.threshold()) > 0) {
            throw new IllegalArgumentException("The upper limit for a single fund transfer has been exceeded");
        }
        //Long firstId = Math.min(request.fromAccountId(), request.toAccountId());
        //Long secondId = Math.max(request.fromAccountId(), request.toAccountId());

        // Чтобы починить, надо удалить две строчки ниже и раскомментировать две строчки выше
        Long firstId = request.fromAccountId();
        Long secondId = request.toAccountId();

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

        TransactionEvent event = new TransactionEvent(
                UUID.randomUUID(),
                request.fromAccountId(),
                request.toAccountId(),
                request.amount(),
                now
        );

        try {
            String json = objectMapper.writeValueAsString(event);
            ProducerRecord<String, String> record = new ProducerRecord<>(
                    "transaction-events",
                    String.valueOf(request.fromAccountId()),
                    json
            );
            kafkaProducer.send(record, (metadata, exception) -> {
                if (exception != null) {
                    log.error("Failed to send transaction event {} to Kafka: {}", event.eventId(), exception.getMessage(), exception);
                } else {
                    log.info("Transaction event {} sent to topic {}, partition {}, offset {}",
                            event.eventId(), metadata.topic(), metadata.partition(), metadata.offset());
                }
            });
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event", e);
        }
    }
}
