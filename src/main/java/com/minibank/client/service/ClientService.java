package com.minibank.client.service;

import com.minibank.account.dto.AccountDto;
import com.minibank.client.dto.ClientDto;
import com.minibank.client.dto.ClientNewDto;
import com.minibank.client.dto.ClientWithAccountsDto;

import java.util.List;

public interface ClientService {

    ClientDto createClient(ClientNewDto clientDto);

    ClientDto getClient(Long clientId);

    List<AccountDto> getClientAccounts(Long clientId);

    List<ClientWithAccountsDto> getClients(boolean joinFetch);
}
