package com.finsight.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;

import com.finsight.dto.CreateSymbolRequest;
import com.finsight.dto.SymbolResponse;
import com.finsight.model.Symbol;
import com.finsight.service.SymbolAlreadyExistsException;
import com.finsight.service.SymbolNotFoundException;
import com.finsight.service.SymbolService;
import com.finsight.service.SymbolEvolutionService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class SymbolControllerTest {

    @Test
    void returnsDashboardSymbols() {
        SymbolService symbolService = mock(SymbolService.class);
        when(symbolService.findAll()).thenReturn(List.of(
                new Symbol(1L, "GOLD", "Gold", "France", "PA", "USD", "ETF", "FR0001")));

        SymbolEvolutionService symbolEvolutionService = mock(SymbolEvolutionService.class);
        SymbolController controller = new SymbolController(symbolService, symbolEvolutionService);

        assertThat(controller.findAll()).singleElement().satisfies(symbol -> {
            assertThat(symbol.id()).isEqualTo(1L);
            assertThat(symbol.code()).isEqualTo("GOLD");
            assertThat(symbol.name()).isEqualTo("Gold");
            assertThat(symbol.country()).isEqualTo("France");
            assertThat(symbol.exchange()).isEqualTo("PA");
            assertThat(symbol.currency()).isEqualTo("USD");
            assertThat(symbol.type()).isEqualTo("ETF");
            assertThat(symbol.isin()).isEqualTo("FR0001");
        });
    }

    @Test
    void createsSymbolAndReturnsCreatedResponse() {
        SymbolService symbolService = mock(SymbolService.class);
        CreateSymbolRequest request = new CreateSymbolRequest(
                "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock", "US0378331005");
        Symbol created = new Symbol(42L, "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock", "US0378331005");
        when(symbolService.create(request)).thenReturn(created);

        SymbolEvolutionService symbolEvolutionService = mock(SymbolEvolutionService.class);
        SymbolController controller = new SymbolController(symbolService, symbolEvolutionService);
        ResponseEntity<SymbolResponse> response = controller.create(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(42L);
        assertThat(response.getBody().code()).isEqualTo("AAPL");
        assertThat(response.getHeaders().getLocation()).isNotNull();
    }

    @Test
    void propagatesSymbolAlreadyExistsException() {
        SymbolService symbolService = mock(SymbolService.class);
        CreateSymbolRequest request = new CreateSymbolRequest(
                "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock", "US0378331005");
        when(symbolService.create(request)).thenThrow(
                new SymbolAlreadyExistsException("A symbol with code 'AAPL' already exists."));

        SymbolEvolutionService symbolEvolutionService = mock(SymbolEvolutionService.class);
        SymbolController controller = new SymbolController(symbolService, symbolEvolutionService);

        assertThatThrownBy(() -> controller.create(request))
                .isInstanceOf(SymbolAlreadyExistsException.class);
    }

    @Test
    void deletesSymbolAndReturnsNoContent() {
        SymbolService symbolService = mock(SymbolService.class);
        SymbolEvolutionService symbolEvolutionService = mock(SymbolEvolutionService.class);
        SymbolController controller = new SymbolController(symbolService, symbolEvolutionService);

        ResponseEntity<Void> response = controller.delete(42L);

        verify(symbolService).delete(42L);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
    }

    @Test
    void propagatesSymbolNotFoundException() {
        SymbolService symbolService = mock(SymbolService.class);
        doThrow(new SymbolNotFoundException(404L)).when(symbolService).delete(404L);
        SymbolEvolutionService symbolEvolutionService = mock(SymbolEvolutionService.class);
        SymbolController controller = new SymbolController(symbolService, symbolEvolutionService);

        assertThatThrownBy(() -> controller.delete(404L))
                .isInstanceOf(SymbolNotFoundException.class);
    }
}
