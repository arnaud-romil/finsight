package com.finsight.service;

public class SymbolNotFoundException extends RuntimeException {

    public SymbolNotFoundException(Long id) {
        super("Symbol with id " + id + " was not found.");
    }
}
