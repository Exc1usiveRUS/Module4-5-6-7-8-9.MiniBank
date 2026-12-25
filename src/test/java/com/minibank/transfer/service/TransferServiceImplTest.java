package com.minibank.transfer.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.minibank.account.model.Account;
import com.minibank.account.repository.AccountRepository;
import com.minibank.client.model.Client;
import com.minibank.config.MiniBankProperties;
import com.minibank.exceptions.InsufficientFundsException;
import com.minibank.exceptions.NotFoundException;
import com.minibank.transaction.TransactionType;
import com.minibank.transaction.model.Transaction;
import com.minibank.transaction.repository.TransactionRepository;
import com.minibank.transfer.dto.TransferDto;
import com.minibank.transfer.event.TransferEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceImplTest {

    @Mock
    private AccountRepository accounts;
    @Mock
    private TransactionRepository transactions;
    @Mock
    private ApplicationEventPublisher events;

    private TransferServiceImpl service;
    private final Account sender = account(2L, "200");
    private final Account recipient = account(1L, "20");

    @BeforeEach
    void setUp() {
        service = new TransferServiceImpl(accounts, transactions,
                new MiniBankProperties(new BigDecimal("100")), events);
    }

    @ParameterizedTest
    @CsvSource({"30.25, 169.75, 50.25", "200, 0, 220"})
    void transfersAvailableFunds(BigDecimal amount, BigDecimal remaining, BigDecimal credited) {
        stubAccounts();

        service.transfer(new TransferDto(2L, 1L, amount));

        var order = inOrder(accounts, transactions);
        order.verify(accounts).findByIdForUpdate(1L);
        order.verify(accounts).findByIdForUpdate(2L);
        var entries = ArgumentCaptor.forClass(Transaction.class);
        order.verify(transactions, times(2)).save(entries.capture());
        Transaction debit = entries.getAllValues().getFirst();
        Transaction credit = entries.getAllValues().getLast();
        assertThat(debit.getAccount()).isSameAs(sender);
        assertThat(debit.getType()).isEqualTo(TransactionType.TRANSFER_OUT);
        assertThat(debit.getAmount()).isEqualByComparingTo(amount.negate());
        assertThat(credit.getAccount()).isSameAs(recipient);
        assertThat(credit.getType()).isEqualTo(TransactionType.TRANSFER_IN);
        assertThat(credit.getAmount()).isEqualByComparingTo(amount);
        assertThat(sender.getBalance()).isEqualByComparingTo(remaining);
        assertThat(recipient.getBalance()).isEqualByComparingTo(credited);
        var event = ArgumentCaptor.forClass(TransferEvent.class);
        verify(events).publishEvent(event.capture());
        assertThat(event.getValue().eventId()).isNotNull();
        assertThat(event.getValue().fromAccountId()).isEqualTo(2L);
        assertThat(event.getValue().toAccountId()).isEqualTo(1L);
        assertThat(event.getValue().amount()).isEqualByComparingTo(amount);
    }

    @Test
    void skipsCreditWhenDebitFails() {
        stubAccounts();
        BigDecimal amount = new BigDecimal("201");

        assertThatThrownBy(() -> service.transfer(new TransferDto(2L, 1L, amount)))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(sender.getBalance()).isEqualByComparingTo("200");
        assertThat(recipient.getBalance()).isEqualByComparingTo("20");
        verifyNoInteractions(transactions, events);
    }

    @Test
    void rejectsMissingAccountBeforeDebit() {
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(recipient));
        when(accounts.findByIdForUpdate(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.transfer(new TransferDto(2L, 1L, BigDecimal.TEN)))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(transactions, events);
    }

    @ParameterizedTest
    @CsvSource({"99.99, 0", "100.00, 1", "100.01, 1"})
    void logsLargeTransfersStartingAtThreshold(BigDecimal amount, int expectedMessages) {
        stubAccounts();
        Logger logger = (Logger) LoggerFactory.getLogger(TransferServiceImpl.class);
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        try {
            service.transfer(new TransferDto(2L, 1L, amount));

            assertThat(sender.getBalance()).isEqualByComparingTo(new BigDecimal("200").subtract(amount));
            assertThat(recipient.getBalance()).isEqualByComparingTo(new BigDecimal("20").add(amount));
            assertThat(appender.list)
                    .filteredOn(event -> event.getFormattedMessage().contains("Крупный перевод"))
                    .hasSize(expectedMessages);
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    private void stubAccounts() {
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(recipient));
        when(accounts.findByIdForUpdate(2L)).thenReturn(Optional.of(sender));
    }

    private static Account account(long id, String balance) {
        Account account = new Account(new Client("Alex", "alex@example.org"), "A" + id);
        ReflectionTestUtils.setField(account, "id", id);
        account.setBalance(new BigDecimal(balance));
        return account;
    }
}
