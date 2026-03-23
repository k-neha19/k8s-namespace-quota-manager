package com.example.quotamanager.exception;

public class QuotaAlreadyExistsException extends RuntimeException {

    public QuotaAlreadyExistsException(String namespace) {
        super("Quota config already exists for namespace: " + namespace);
    }
}

