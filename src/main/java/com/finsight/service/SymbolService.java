package com.finsight.service;

import com.finsight.dto.CreateSymbolRequest;
import com.finsight.model.Symbol;
import com.finsight.repository.SymbolRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class SymbolService {

    private final SymbolRepository symbolRepository;

    public SymbolService(SymbolRepository symbolRepository) {
        this.symbolRepository = symbolRepository;
    }

    public List<Symbol> findAll() {
        return symbolRepository.findAll();
    }

    public List<Symbol> findByIds(List<Long> ids) {
        return symbolRepository.findByIds(ids);
    }

    public Symbol findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Symbol id must not be null.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("Symbol id must be positive.");
        }
        return symbolRepository.findById(id)
                .orElseThrow(() -> new SymbolNotFoundException(id));
    }

    public Symbol create(CreateSymbolRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Symbol data is required.");
        }

        String code = normalize(request.code()).toUpperCase(Locale.ROOT);
        String name = normalize(request.name());
        String country = normalize(request.country());
        String exchange = normalize(request.exchange()).toUpperCase(Locale.ROOT);
        String currency = normalize(request.currency()).toUpperCase(Locale.ROOT);
        String type = normalize(request.type());
        String isin = normalize(request.isin()).toUpperCase(Locale.ROOT);

        validateRequired("code", code, 20);
        validateRequired("name", name, 255);
        validateRequired("country", country, 100);
        validateRequired("exchange", exchange, 20);
        validateRequired("currency", currency, 10);
        validateRequired("type", type, 50);
        validateRequired("isin", isin, 12);

        if (symbolRepository.findByCode(code).isPresent()) {
            throw new SymbolAlreadyExistsException("A symbol with code '" + code + "' already exists.");
        }
        if (symbolRepository.findByIsin(isin).isPresent()) {
            throw new SymbolAlreadyExistsException("A symbol with ISIN '" + isin + "' already exists.");
        }

        Symbol symbol = new Symbol(null, code, name, country, exchange, currency, type, isin);
        try {
            return symbolRepository.save(symbol);
        } catch (DuplicateKeyException exception) {
            if (symbolRepository.findByCode(code).isPresent()) {
                throw new SymbolAlreadyExistsException("A symbol with code '" + code + "' already exists.");
            }
            if (symbolRepository.findByIsin(isin).isPresent()) {
                throw new SymbolAlreadyExistsException("A symbol with ISIN '" + isin + "' already exists.");
            }
            throw exception;
        }
    }

    public void delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Symbol id must not be null.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("Symbol id must be positive.");
        }
        if (symbolRepository.findById(id).isEmpty()) {
            throw new SymbolNotFoundException(id);
        }

        if (!symbolRepository.deleteById(id)) {
            throw new SymbolNotFoundException(id);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private void validateRequired(String field, String value, int maxLength) {
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank.");
        }
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(field + " must not exceed " + maxLength + " characters.");
        }
    }
}
