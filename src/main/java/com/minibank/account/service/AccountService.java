package com.minibank.account.service;

import com.minibank.account.dto.AccountDto;
import com.minibank.account.dto.AccountNewDto;
import com.minibank.transaction.dto.TransactionDto;

import java.time.LocalDateTime;
import java.util.List;

public interface AccountService {

    AccountDto openAccount(AccountNewDto accountDto);

    AccountDto getAccount(Long accountId);

    void deleteAccount(Long accountId);

    List<TransactionDto> getTransactions(Long accountId, LocalDateTime from, LocalDateTime to);
}
