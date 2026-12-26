package com.minibank.concurrency;

import com.minibank.account.model.Account;
import com.minibank.client.model.Client;
import com.minibank.exceptions.InsufficientFundsException;

import java.math.BigDecimal;

class SynchronizedAccount extends Account {

    SynchronizedAccount(Client client, String accountNumber) {
        super(client, accountNumber);
    }

    synchronized void deposit(BigDecimal amount) {
        BigDecimal current = getBalance();
        setBalance(current.add(amount));
    }

    synchronized void withdraw(BigDecimal amount) {
        BigDecimal current = getBalance();
        if (current.compareTo(amount) < 0) {
            throw new InsufficientFundsException("Недостаточно средств");
        }
        setBalance(current.subtract(amount));
    }
}
