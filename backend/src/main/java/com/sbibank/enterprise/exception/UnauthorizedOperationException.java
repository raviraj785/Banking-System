package com.sbibank.enterprise.exception;

public class UnauthorizedOperationException extends BankingException {
    public UnauthorizedOperationException(String message) {
        super("UNAUTHORIZED_OPERATION", message);
    }
}
