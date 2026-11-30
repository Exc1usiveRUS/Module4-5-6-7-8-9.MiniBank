package com.minibank.account.service;

import com.minibank.account.dto.AccountDto;
import com.minibank.account.dto.AccountNewDto;
import com.minibank.account.mapper.AccountMapper;
import com.minibank.account.model.Account;
import com.minibank.account.repository.AccountRepository;
import com.minibank.client.model.Client;
import com.minibank.client.repository.ClientRepository;
import com.minibank.exceptions.NotFoundException;
import com.minibank.transaction.dto.TransactionDto;
import com.minibank.transaction.mapper.TransactionMapper;
import com.minibank.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final ClientRepository clientRepository;
    private final TransactionRepository transactionRepository;

    @Override
    @Transactional
    public AccountDto openAccount(AccountNewDto accountDto) {
        Long clientId = accountDto.getClientId();
        String accountNumber = accountDto.getAccountNumber();
        if (clientId == null || accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Нужно указать clientId и accountNumber");
        }
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new NotFoundException("Клиент не найден: " + clientId));
        Account account = new Account(client, accountNumber.trim());
        return AccountMapper.toAccountDto(accountRepository.save(account));
    }

    @Override
    public AccountDto getAccount(Long accountId) {
        return AccountMapper.toAccountDto(findAccount(accountId));
    }

    @Override
    @Transactional
    public void deleteAccount(Long accountId) {
        Account account = findAccount(accountId);
        account.getClient().removeAccount(account);
    }

    @Override
    public List<TransactionDto> getTransactions(Long accountId, LocalDateTime from, LocalDateTime to) {
        findAccount(accountId);
        return transactionRepository.findAllByAccountAndPeriod(accountId, from, to).stream()
                .map(TransactionMapper::toTransactionDto)
                .toList();
    }

    private Account findAccount(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new NotFoundException("Счёт не найден: " + accountId));
    }
}
