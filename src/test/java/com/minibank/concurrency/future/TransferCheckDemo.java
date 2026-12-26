package com.minibank.concurrency.future;

import com.minibank.concurrency.future.TransferCheckService.Transfer;

import java.math.BigDecimal;
import java.util.Scanner;
import java.util.concurrent.Executors;

public class TransferCheckDemo {

    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        System.out.println("Введите задержки в миллисекундах. Enter оставляет значение по умолчанию(в скобках).");
        long client = readNumber(input, "Проверка клиента", 200, 0);
        long fraud = readNumber(input, "Антифрод", 300, 0);
        long limit = readNumber(input, "Проверка лимита", 400, 0);
        long runs = readNumber(input, "Количество прогонов", 5, 1);

        TransferCheckService service = new TransferCheckService(client, fraud, limit);
        System.out.printf("%nПроверка клиента: %d ms | Антифрод: %d ms | Проверка лимита: %d ms | Потоков: 3 | Прогонов: %d%n",
                client, fraud, limit, runs);
        for (long i = 0; i < runs; i++) {
            runOnce(service, i + 1);
        }
    }

    private static long readNumber(Scanner input, String label, long defaultValue, long minimum) {
        while (true) {
            System.out.printf("%s [%d]: ", label, defaultValue);
            if (!input.hasNextLine()) {
                return defaultValue;
            }
            String line = input.nextLine().trim();
            if (line.isEmpty()) {
                return defaultValue;
            }
            try {
                long value = Long.parseLong(line);
                if (value >= minimum) {
                    return value;
                }
                System.out.println("Минимальное значение: " + minimum);
            } catch (NumberFormatException e) {
                System.out.println("Ошибка: введите целое число.");
            }
        }
    }

    private static void runOnce(TransferCheckService service, long run) {
        Transfer transfer = new Transfer(true, false, new BigDecimal("5000"));
        try (var executor = Executors.newFixedThreadPool(3)) {
            long start = System.nanoTime();
            boolean sequential = service.checkSequentially(transfer);
            long sequentialNanos = System.nanoTime() - start;

            start = System.nanoTime();
            boolean parallel = service.checkInParallel(transfer, executor).join();
            long parallelNanos = System.nanoTime() - start;

            if (sequential != parallel) {
                throw new IllegalStateException("Результаты проверок не совпали");
            }
            System.out.printf("Прогон %d | Последовательно: %.1f мс | Параллельно: %.1f мс | Ускорение: x%.2f%n",
                    run, sequentialNanos / 1_000_000.0, parallelNanos / 1_000_000.0,
                    (double) sequentialNanos / parallelNanos);
        }
    }
}
