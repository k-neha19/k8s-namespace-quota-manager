package com.example.quotamanager.exception;

public class QuotaNotFoundException extends RuntimeException {

    public QuotaNotFoundException(String namespace) {
        super("Quota config not found for namespace: " + namespace);
    }
}

