package com.minibank;

import com.minibank.dto.TransferRequest;
import com.minibank.exception.AccountNotFountException;
import com.minibank.exception.InsufficientFundsException;
import com.minibank.service.TransferService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.TransactionTimedOutException;

import java.math.BigDecimal;

@ConfigurationPropertiesScan
@SpringBootApplication
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

    @Bean
    public CommandLineRunner run(TransferService transferService) {
        return args -> {
            Thread t1 = new Thread(() -> {
                try {
                    transferService.transfer(new TransferRequest(
                            104L,
                            105L,
                            new BigDecimal(1000)
                    ));
                } catch (AccountNotFountException e) {
                    throw new RuntimeException(e);
                } catch (InsufficientFundsException e) {
                    throw new RuntimeException(e);
                } catch (PessimisticLockingFailureException | TransactionTimedOutException e) {
                    log.error("Произошел дедлок или превышено время ожидания блокировки БД при переводе со счета 104 на счет 105", e);
                    throw new RuntimeException("Сервис временно перегружен, попробуйте повторить операцию", e);
                }
            });
            Thread t2 = new Thread(() -> {
                try {
                    transferService.transfer(new TransferRequest(
                            105L,
                            104L,
                            new BigDecimal(1000)
                    ));
                } catch (AccountNotFountException e) {
                    throw new RuntimeException(e);
                } catch (InsufficientFundsException e) {
                    throw new RuntimeException(e);
                } catch (PessimisticLockingFailureException | TransactionTimedOutException e) {
                    log.error("Произошел дедлок или превышено время ожидания блокировки БД при переводе со счета 105 на счет 104", e);
                    throw new RuntimeException("Сервис временно перегружен, попробуйте повторить операцию", e);
                }
            });
            t1.start();
            t2.start();
        };
    }
}
