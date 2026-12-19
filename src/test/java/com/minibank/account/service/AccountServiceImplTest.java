package com.minibank.account.service;

import com.minibank.account.dto.AccountNewDto;
import com.minibank.account.repository.AccountRepository;
import com.minibank.client.repository.ClientRepository;
import com.minibank.exceptions.NotFoundException;
import com.minibank.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    @Mock
    private AccountRepository accounts;
    @Mock
    private ClientRepository clients;
    @Mock
    private TransactionRepository transactions;
    @InjectMocks
    private AccountServiceImpl service;

    @Test
    void rejectsMissingClientId() {
        assertThatThrownBy(() -> service.openAccount(new AccountNewDto(null, "A1")))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(clients, accounts, transactions);
    }

    @Test
    void rejectsUnknownClient() {
        when(clients.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.openAccount(new AccountNewDto(1L, "A1")))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(accounts, transactions);
    }
}
