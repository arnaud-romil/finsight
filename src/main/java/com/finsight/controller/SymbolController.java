package com.finsight.controller;

import com.finsight.dto.CreateSymbolRequest;
import com.finsight.dto.SymbolResponse;
import com.finsight.model.Symbol;
import com.finsight.service.SymbolService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/symbols")
public class SymbolController {

    private final SymbolService symbolService;

    public SymbolController(SymbolService symbolService) {
        this.symbolService = symbolService;
    }

    @GetMapping
    public List<SymbolResponse> findAll() {
        return symbolService.findAll().stream()
                .map(SymbolController::toResponse)
                .toList();
    }

    @PostMapping
    public ResponseEntity<SymbolResponse> create(@Valid @RequestBody CreateSymbolRequest request) {
        Symbol created = symbolService.create(request);
        SymbolResponse response = toResponse(created);

        java.net.URI location = java.net.URI.create("/api/symbols/" + created.id());

        return ResponseEntity.created(location).body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        symbolService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static SymbolResponse toResponse(Symbol symbol) {
        return new SymbolResponse(
                symbol.id(),
                symbol.code(),
                symbol.name(),
                symbol.country(),
                symbol.exchange(),
                symbol.currency(),
                symbol.type(),
                symbol.isin());
    }
}
