package com.sbibank.enterprise.exception;

public class AccountFrozenException extends BankingException {
    public AccountFrozenException(String message) {
        super("ACCOUNT_FROZEN", message);
    }
}
