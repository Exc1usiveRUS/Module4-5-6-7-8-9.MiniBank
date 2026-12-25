package com.minibank.concurrency;

import com.minibank.client.model.Client;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class AccountConcurrencyTest {

    private static final int THREADS = 100;
    private static final BigDecimal INITIAL = new BigDecimal("1000");
    private static final BigDecimal AMOUNT = BigDecimal.TEN;
    private static final BigDecimal TOTAL = AMOUNT.multiply(BigDecimal.valueOf(THREADS));

    private final Client client = new Client("Alex", "alex@example.org");

    @Test
    void beforeDepositLosesUpdates() throws Exception {
        UnsafeAccount account = accountWithConcurrentReads();
        runConcurrently(() -> account.deposit(AMOUNT));
        report("BEFORE deposit", INITIAL.add(TOTAL), account.getBalance());
        assertThat(account.getBalance()).isEqualByComparingTo(INITIAL.add(AMOUNT));
    }

    @Test
    void beforeWithdrawLosesUpdates() throws Exception {
        UnsafeAccount account = accountWithConcurrentReads();
        runConcurrently(() -> account.withdraw(AMOUNT));
        report("BEFORE withdraw", INITIAL.subtract(TOTAL), account.getBalance());
        assertThat(account.getBalance()).isEqualByComparingTo(INITIAL.subtract(AMOUNT));
    }

    @Test
    void afterDepositKeepsAllUpdates() throws Exception {
        SynchronizedAccount account = new SynchronizedAccount(client, "A1");
        account.setBalance(INITIAL);
        runConcurrently(() -> account.deposit(AMOUNT));
        report("AFTER deposit", INITIAL.add(TOTAL), account.getBalance());
        assertThat(account.getBalance()).isEqualByComparingTo(INITIAL.add(TOTAL));
    }

    @Test
    void afterWithdrawKeepsAllUpdates() throws Exception {
        SynchronizedAccount account = new SynchronizedAccount(client, "A1");
        account.setBalance(INITIAL);
        runConcurrently(() -> account.withdraw(AMOUNT));
        report("AFTER withdraw", INITIAL.subtract(TOTAL), account.getBalance());
        assertThat(account.getBalance()).isEqualByComparingTo(INITIAL.subtract(TOTAL));
    }

    private UnsafeAccount accountWithConcurrentReads() {
        // Force one legal interleaving: all workers read before any worker writes.
        CountDownLatch reads = new CountDownLatch(THREADS);
        UnsafeAccount account = new UnsafeAccount(client, "A1") {
            @Override
            public BigDecimal getBalance() {
                BigDecimal snapshot = super.getBalance();
                reads.countDown();
                await(reads);
                return snapshot;
            }
        };
        account.setBalance(INITIAL);
        return account;
    }

    private void runConcurrently(Runnable operation) throws Exception {
        CountDownLatch ready = new CountDownLatch(THREADS);
        try (var pool = Executors.newFixedThreadPool(THREADS)) {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                tasks.add(pool.submit(() -> {
                    ready.countDown();
                    await(ready);
                    operation.run();
                }));
            }
            for (Future<?> task : tasks) {
                task.get(30, TimeUnit.SECONDS);
            }
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(15, TimeUnit.SECONDS)) {
                throw new AssertionError("Не все потоки дошли до точки синхронизации");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    private void report(String scenario, BigDecimal expected, BigDecimal actual) {
        System.out.printf("%s | threads=%d | initial=%s | amount=%s | expected=%s | actual=%s | lost=%s%n",
                scenario, THREADS, INITIAL, AMOUNT, expected, actual,
                expected.subtract(actual).abs().divide(AMOUNT));
    }
}
