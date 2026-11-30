package com.minibank.transfer.service;

import com.minibank.transfer.dto.DepositDto;
import com.minibank.transfer.dto.TransferDto;

public interface TransferService {

    void transfer(TransferDto transferDto);

    void deposit(Long accountId, DepositDto depositDto);
}
