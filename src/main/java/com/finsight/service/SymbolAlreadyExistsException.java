package com.finsight.service;

public class SymbolAlreadyExistsException extends RuntimeException {

    public SymbolAlreadyExistsException(String message) {
        super(message);
    }
}
