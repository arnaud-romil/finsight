package com.finsight.controller;

import com.finsight.dto.CreateSymbolRequest;
import com.finsight.dto.SymbolEvolutionResponse;
import com.finsight.dto.SymbolResponse;
import com.finsight.model.Symbol;
import com.finsight.service.SymbolEvolutionService;
import com.finsight.service.SymbolService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;

@RestController
@RequestMapping("/api/symbols")
public class SymbolController {

    private final SymbolService symbolService;
    private final SymbolEvolutionService symbolEvolutionService;

    @Autowired
    public SymbolController(SymbolService symbolService, SymbolEvolutionService symbolEvolutionService) {
        this.symbolService = symbolService;
        this.symbolEvolutionService = symbolEvolutionService;
    }

    public SymbolController(SymbolService symbolService) {
        this(symbolService, null);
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

    @GetMapping("/{id}/evolution")
    public SymbolEvolutionResponse evolve(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return symbolEvolutionService.evolve(id, from, to);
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
