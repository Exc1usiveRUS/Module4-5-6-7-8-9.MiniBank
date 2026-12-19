package com.minibank.transfer.event;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferEvent(UUID eventId, Long fromAccountId, Long toAccountId, BigDecimal amount) {
    public static final String TOPIC = "transaction-events";
    public static final String DLQ = "transaction-events-dlq";
}
