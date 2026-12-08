package com.finsight.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.finsight.dto.SymbolEvolutionResponse;
import com.finsight.service.SymbolEvolutionService;
import com.finsight.service.SymbolService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SymbolEvolutionControllerTest {

    @Test
    void delegatesEvolutionRequest() {
        SymbolService symbolService = mock(SymbolService.class);
        SymbolEvolutionService evolutionService = mock(SymbolEvolutionService.class);
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 31);
        SymbolEvolutionResponse expected = new SymbolEvolutionResponse(
                1L, "GOLD", "Gold", "PA", "USD", from, to, List.of());
        when(evolutionService.evolve(1L, from, to)).thenReturn(expected);

        SymbolEvolutionResponse response = new SymbolController(symbolService, evolutionService)
                .evolve(1L, from, to);

        verify(evolutionService).evolve(1L, from, to);
        assertThat(response).isSameAs(expected);
    }
}
