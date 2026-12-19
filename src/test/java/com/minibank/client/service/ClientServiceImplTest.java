package com.minibank.client.service;

import com.minibank.account.dto.AccountDto;
import com.minibank.account.model.Account;
import com.minibank.account.repository.AccountRepository;
import com.minibank.account.service.AccountService;
import com.minibank.client.model.Client;
import com.minibank.client.repository.ClientRepository;
import com.minibank.exceptions.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    @Mock
    private ClientRepository clients;
    @Mock
    private AccountRepository accounts;
    @Mock
    private AccountService accountService;
    @InjectMocks
    private ClientServiceImpl service;

    @Test
    void loadsAccountsDirectlyFromRepository() {
        Client client = new Client("Alex", "alex@example.org");
        when(clients.findById(1L)).thenReturn(Optional.of(client));
        when(accounts.findAllByClientIdOrderById(1L))
                .thenReturn(List.of(new Account(client, "A1"), new Account(client, "A2")));

        assertThat(service.getClientAccounts(1L)).extracting(AccountDto::getAccountNumber)
                .containsExactly("A1", "A2");

        verify(clients).findById(1L);
        verify(accounts).findAllByClientIdOrderById(1L);
        verifyNoMoreInteractions(clients, accounts, accountService);
    }

    @Test
    void skipsAccountLookupForUnknownClient() {
        when(clients.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getClientAccounts(1L)).isInstanceOf(NotFoundException.class);

        verifyNoInteractions(accounts, accountService);
    }
}
