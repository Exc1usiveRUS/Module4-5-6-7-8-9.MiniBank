package com.minibank.client.mapper;

import com.minibank.account.model.Account;
import com.minibank.client.dto.ClientDto;
import com.minibank.client.dto.ClientWithAccountsDto;
import com.minibank.client.model.Client;

public class ClientMapper {

    public static ClientDto toClientDto(Client client) {
        return ClientDto.builder()
                .id(client.getId())
                .name(client.getName())
                .email(client.getEmail())
                .build();
    }

    public static ClientWithAccountsDto toClientWithAccountsDto(Client client) {
        return ClientWithAccountsDto.builder()
                .id(client.getId())
                .email(client.getEmail())
                .accounts(client.getAccounts().stream().map(Account::getAccountNumber).toList())
                .build();
    }
}
