package com.finsight.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.finsight.service.SymbolPriceImportService;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SymbolPriceImportControllerTest {

    @Test
    void importPricesInvokesServiceWhenTokenIsConfigured() {
        SymbolPriceImportService importService = mock(SymbolPriceImportService.class);
        SymbolPriceImportController controller = new SymbolPriceImportController(importService, "test-token");

        Map<String, String> response = controller.importPrices();

        verify(importService).importDailyPrices();
        assertThat(response).containsEntry("message", "Import des cours terminé.");
    }

    @Test
    void importPricesRejectsMissingToken() {
        SymbolPriceImportService importService = mock(SymbolPriceImportService.class);
        SymbolPriceImportController controller = new SymbolPriceImportController(importService, "  ");

        assertThatThrownBy(controller::importPrices)
                .isInstanceOf(SymbolPriceImportController.ImportUnavailableException.class)
                .hasMessage("Aucun token EODHD configuré. Import des cours impossible.");
        verify(importService, never()).importDailyPrices();
    }
}
