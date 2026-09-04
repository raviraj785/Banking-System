package com.sbibank.enterprise.exception;

public class ResourceNotFoundException extends BankingException {
    public ResourceNotFoundException(String message) {
        super("RESOURCE_NOT_FOUND", message);
    }
}
