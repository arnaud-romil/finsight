package com.finsight.controller;

import com.finsight.service.SymbolPriceImportService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/prices")
public class SymbolPriceImportController {

    private final SymbolPriceImportService importService;
    private final String apiToken;

    public SymbolPriceImportController(
            SymbolPriceImportService importService,
            @Value("${eodhd.api.token:}") String apiToken) {
        this.importService = importService;
        this.apiToken = apiToken;
    }

    @PostMapping("/import")
    public Map<String, String> importPrices() {
        if (apiToken == null || apiToken.isBlank()) {
            throw new ImportUnavailableException("Aucun token EODHD configuré. Import des cours impossible.");
        }

        importService.importDailyPrices();
        return Map.of("message", "Import des cours terminé.");
    }

    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    static class ImportUnavailableException extends RuntimeException {
        ImportUnavailableException(String message) {
            super(message);
        }
    }
}
