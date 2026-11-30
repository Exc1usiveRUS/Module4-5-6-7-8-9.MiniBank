package com.minibank.client.controller;

import com.minibank.account.dto.AccountDto;
import com.minibank.client.dto.ClientDto;
import com.minibank.client.dto.ClientNewDto;
import com.minibank.client.dto.ClientWithAccountsDto;
import com.minibank.client.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/clients")
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientDto createClient(@RequestBody ClientNewDto clientDto) {
        return clientService.createClient(clientDto);
    }

    @GetMapping("/{clientId}")
    public ClientDto getClient(@PathVariable Long clientId) {
        return clientService.getClient(clientId);
    }

    @GetMapping("/{clientId}/accounts")
    public List<AccountDto> getClientAccounts(@PathVariable Long clientId) {
        return clientService.getClientAccounts(clientId);
    }

    @GetMapping
    public List<ClientWithAccountsDto> getClients(@RequestParam(required = false) String fetch) {
        return clientService.getClients("join".equals(fetch));
    }
}
