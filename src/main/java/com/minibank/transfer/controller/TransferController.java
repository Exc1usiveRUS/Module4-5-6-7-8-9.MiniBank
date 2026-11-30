package com.minibank.transfer.controller;

import com.minibank.transfer.dto.DepositDto;
import com.minibank.transfer.dto.TransferDto;
import com.minibank.transfer.service.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping("/transfer")
    public void transfer(@RequestBody TransferDto transferDto) {
        transferService.transfer(transferDto);
    }

    @PostMapping("/accounts/{accountId}/deposit")
    public void deposit(@PathVariable Long accountId, @RequestBody DepositDto depositDto) {
        transferService.deposit(accountId, depositDto);
    }
}
