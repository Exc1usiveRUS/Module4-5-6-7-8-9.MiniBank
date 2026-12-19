package com.minibank.transfer.service;

import com.minibank.account.model.Account;
import com.minibank.account.repository.AccountRepository;
import com.minibank.config.MiniBankProperties;
import com.minibank.exceptions.InsufficientFundsException;
import com.minibank.exceptions.NotFoundException;
import com.minibank.transaction.TransactionType;
import com.minibank.transaction.model.Transaction;
import com.minibank.transaction.repository.TransactionRepository;
import com.minibank.transfer.dto.DepositDto;
import com.minibank.transfer.dto.TransferDto;
import com.minibank.transfer.event.TransferEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransferServiceImpl implements TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final MiniBankProperties properties;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public void transfer(TransferDto transferDto) {
        Long fromId = transferDto.getFromAccountId();
        Long toId = transferDto.getToAccountId();
        BigDecimal amount = transferDto.getAmount();
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("Нужно указать fromAccountId и toAccountId");
        }
        requirePositive(amount);
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Нельзя переводить деньги на тот же счёт: " + fromId);
        }

        Account first = lockAccount(Math.min(fromId, toId));
        Account second = lockAccount(Math.max(fromId, toId));
        Account from = first.getId().equals(fromId) ? first : second;
        Account to = from == first ? second : first;

        if (from.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Недостаточно средств на счёте " + fromId);
        }
        apply(from, amount.negate(), TransactionType.TRANSFER_OUT);
        apply(to, amount, TransactionType.TRANSFER_IN);
        events.publishEvent(new TransferEvent(UUID.randomUUID(), fromId, toId, amount));
        if (amount.compareTo(properties.largeTransferThreshold()) >= 0) {
            log.info("Крупный перевод: сумма достигла настроенного порога");
        }
    }

    @Override
    @Transactional
    public void deposit(Long accountId, DepositDto depositDto) {
        requirePositive(depositDto.getAmount());
        apply(lockAccount(accountId), depositDto.getAmount(), TransactionType.DEPOSIT);
    }

    private Account lockAccount(Long accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new NotFoundException("Счёт не найден: " + accountId));
    }

    private void apply(Account account, BigDecimal delta, TransactionType type) {
        account.setBalance(account.getBalance().add(delta));
        transactionRepository.save(new Transaction(account, delta, type, LocalDateTime.now()));
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
    }
}
