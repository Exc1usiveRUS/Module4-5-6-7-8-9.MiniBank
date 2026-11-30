package com.minibank.transaction.mapper;

import com.minibank.transaction.dto.TransactionDto;
import com.minibank.transaction.model.Transaction;

public class TransactionMapper {

    public static TransactionDto toTransactionDto(Transaction transaction) {
        return TransactionDto.builder()
                .id(transaction.getId())
                .accountId(transaction.getAccount().getId())
                .amount(transaction.getAmount())
                .type(transaction.getType())
                .timestamp(transaction.getTimestamp())
                .build();
    }
}
