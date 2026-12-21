package com.minibank;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ConcurrentDemonstration {
    public static void main(String[] args) {

        // Последовательный запуск
        long startSync = System.currentTimeMillis();
        String result1 = callExternalService("Сервис А");
        String result2 = callExternalService("Сервис Б");
        long endSync = System.currentTimeMillis();

        System.out.println("Последовательный результат: " + result1 + " + " + result2);
        System.out.println("Время по очереди: " + (endSync - startSync) + " мс\n");


        // Асинхронный запуск
        ExecutorService executor = Executors.newFixedThreadPool(2);

        long startAsync = System.currentTimeMillis();
        CompletableFuture<String> future1 = CompletableFuture.supplyAsync(
                () -> callExternalService("Сервис А"), executor
        );
        CompletableFuture<String> future2 = CompletableFuture.supplyAsync(
                () -> callExternalService("Сервис Б"), executor
        );
        String asyncResult = future1.thenCombine(future2, (r1, r2) -> r1 + " + " + r2)
                .join();
        long endAsync = System.currentTimeMillis();

        System.out.println("Асинхронный результат: " + asyncResult);
        System.out.println("Время асинхронно: " + (endAsync - startAsync) + " мс");

        executor.shutdown();
    }

    /* Результат:
       Последовательный результат: Ответ от Сервис А + Ответ от Сервис Б
       Время по очереди: 4010 мс

       Асинхронный результат: Ответ от Сервис А + Ответ от Сервис Б
       Время асинхронно: 2012 мс */

    private static String callExternalService(String serviceName) {
        try {
            TimeUnit.MILLISECONDS.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Поток прерван", e);
        }
        return "Ответ от " + serviceName;
    }
}
