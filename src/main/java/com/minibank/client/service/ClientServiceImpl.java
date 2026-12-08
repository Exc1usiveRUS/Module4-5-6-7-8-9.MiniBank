package com.minibank.client.service;

import com.minibank.account.dto.AccountDto;
import com.minibank.account.mapper.AccountMapper;
import com.minibank.account.repository.AccountRepository;
import com.minibank.client.dto.ClientDto;
import com.minibank.client.dto.ClientNewDto;
import com.minibank.client.dto.ClientWithAccountsDto;
import com.minibank.client.mapper.ClientMapper;
import com.minibank.client.model.Client;
import com.minibank.client.repository.ClientRepository;
import com.minibank.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;

    @Override
    @Transactional
    public ClientDto createClient(ClientNewDto clientDto) {
        if (isBlank(clientDto.getName()) || isBlank(clientDto.getEmail())) {
            throw new IllegalArgumentException("Нужно указать name и email");
        }
        Client client = new Client(clientDto.getName().trim(), clientDto.getEmail().trim());
        return ClientMapper.toClientDto(clientRepository.save(client));
    }

    @Override
    public ClientDto getClient(Long clientId) {
        return ClientMapper.toClientDto(findClient(clientId));
    }

    @Override
    public List<AccountDto> getClientAccounts(Long clientId) {
        findClient(clientId);
        return accountRepository.findAllByClientIdOrderById(clientId).stream()
                .map(AccountMapper::toAccountDto)
                .toList();
    }

    @Override
    public List<ClientWithAccountsDto> getClients(boolean joinFetch) {
        List<Client> clients = joinFetch
                ? clientRepository.findAllWithAccounts()
                : clientRepository.findAllByOrderById();
        return clients.stream().map(ClientMapper::toClientWithAccountsDto).toList();
    }

    private Client findClient(Long clientId) {
        return clientRepository.findById(clientId)
                .orElseThrow(() -> new NotFoundException("Клиент не найден: " + clientId));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
