package com.minibank.concurrency.future;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

record TransferCheckService(long clientDelayMs, long fraudDelayMs, long limitDelayMs) {

    private static final BigDecimal TRANSFER_LIMIT = new BigDecimal("100000");

    record Transfer(boolean activeClient, boolean suspicious, BigDecimal amount) {
    }

    boolean checkSequentially(Transfer transfer) {
        boolean clientApproved = checkClient(transfer);
        boolean fraudApproved = checkFraud(transfer);
        boolean limitApproved = checkLimit(transfer);
        return clientApproved && fraudApproved && limitApproved;
    }

    CompletableFuture<Boolean> checkInParallel(Transfer transfer, Executor executor) {
        CompletableFuture<Boolean> client = CompletableFuture.supplyAsync(() -> checkClient(transfer), executor);
        CompletableFuture<Boolean> fraud = CompletableFuture.supplyAsync(() -> checkFraud(transfer), executor);
        CompletableFuture<Boolean> limit = CompletableFuture.supplyAsync(() -> checkLimit(transfer), executor);

        return client.thenCombine(fraud, (clientOk, fraudOk) -> clientOk && fraudOk)
                .thenCombine(limit, (bothOk, limitOk) -> bothOk && limitOk);
    }

    private boolean checkClient(Transfer transfer) {
        simulateDelay(clientDelayMs);
        return transfer.activeClient();
    }

    private boolean checkFraud(Transfer transfer) {
        simulateDelay(fraudDelayMs);
        return !transfer.suspicious();
    }

    private boolean checkLimit(Transfer transfer) {
        simulateDelay(limitDelayMs);
        return transfer.amount().compareTo(TRANSFER_LIMIT) <= 0;
    }

    private void simulateDelay(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Проверка перевода прервана", e);
        }
    }
}
