package com.minibank.concurrency;

import com.minibank.account.model.Account;
import com.minibank.client.model.Client;
import com.minibank.exceptions.InsufficientFundsException;

import java.math.BigDecimal;

class UnsafeAccount extends Account {

    UnsafeAccount(Client client, String accountNumber) {
        super(client, accountNumber);
    }

    void deposit(BigDecimal amount) {
        BigDecimal current = getBalance();
        setBalance(current.add(amount));
    }

    void withdraw(BigDecimal amount) {
        BigDecimal current = getBalance();
        if (current.compareTo(amount) < 0) {
            throw new InsufficientFundsException("Недостаточно средств");
        }
        setBalance(current.subtract(amount));
    }
}
