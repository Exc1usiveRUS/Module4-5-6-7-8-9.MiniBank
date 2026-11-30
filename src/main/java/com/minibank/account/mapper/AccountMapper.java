package com.minibank.account.mapper;

import com.minibank.account.dto.AccountDto;
import com.minibank.account.model.Account;

public class AccountMapper {

    public static AccountDto toAccountDto(Account account) {
        return AccountDto.builder()
                .id(account.getId())
                .clientId(account.getClient().getId())
                .accountNumber(account.getAccountNumber())
                .balance(account.getBalance())
                .build();
    }
}
