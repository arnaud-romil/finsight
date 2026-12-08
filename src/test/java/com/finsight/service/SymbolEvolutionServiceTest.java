package com.finsight.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.finsight.dto.SymbolEvolutionResponse;
import com.finsight.model.Symbol;
import com.finsight.model.SymbolPrice;
import com.finsight.repository.SymbolPriceRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SymbolEvolutionServiceTest {

    @Mock
    private SymbolService symbolService;

    @Mock
    private SymbolPriceRepository symbolPriceRepository;

    @Test
    void calculatesMovingAveragesFromAdjustedClose() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = from.plusDays(19);
        Symbol symbol = new Symbol(1L, "GOLD", "Gold", "France", "PA", "USD", "ETF", "FR0001");

        java.util.ArrayList<SymbolPrice> prices = new java.util.ArrayList<>();
        for (int index = 0; index < 20; index++) {
            prices.add(new SymbolPrice(1L, "GOLD", from.plusDays(index), BigDecimal.valueOf(100L + index)));
        }

        when(symbolService.findById(1L)).thenReturn(symbol);
        when(symbolPriceRepository.findEvolutionSeries(1L, from, to)).thenReturn(prices);

        SymbolEvolutionResponse response = service().evolve(1L, from, to);

        assertThat(response.points()).hasSize(20);
        assertThat(response.points().get(18).ma20()).isNull();
        assertThat(response.points().get(19).ma20()).isEqualByComparingTo("109.500000");
        assertThat(response.points().get(0).ma20()).isNull();
        assertThat(response.points().get(0).ma200()).isNull();
    }

    @Test
    void usesWarmupBeforeFromAndDoesNotReturnIt() {
        LocalDate from = LocalDate.of(2026, 2, 1);
        LocalDate to = LocalDate.of(2026, 2, 2);
        Symbol symbol = new Symbol(1L, "GOLD", "Gold", "France", "PA", "USD", "ETF", "FR0001");

        when(symbolService.findById(1L)).thenReturn(symbol);
        when(symbolPriceRepository.findEvolutionSeries(1L, from, to)).thenReturn(List.of(
                new SymbolPrice(1L, "GOLD", LocalDate.of(2026, 1, 31), new BigDecimal("100")),
                new SymbolPrice(1L, "GOLD", from, new BigDecimal("110")),
                new SymbolPrice(1L, "GOLD", to, new BigDecimal("120"))));

        SymbolEvolutionResponse response = service().evolve(1L, from, to);

        assertThat(response.points()).hasSize(2);
        assertThat(response.points().get(0).date()).isEqualTo(from);
        assertThat(response.points().get(1).date()).isEqualTo(to);
    }

    @Test
    void rejectsInvalidParameters() {
        SymbolEvolutionService evolutionService = service();
        assertThatThrownBy(() -> evolutionService.evolve(null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> evolutionService.evolve(1L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("from date must be before or equal to to date");
    }

    @Test
    void filtersInvalidPricesAndReturnsEmptyPoints() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 31);
        Symbol symbol = new Symbol(1L, "GOLD", "Gold", "France", "PA", "USD", "ETF", "FR0001");

        when(symbolService.findById(1L)).thenReturn(symbol);
        when(symbolPriceRepository.findEvolutionSeries(1L, from, to)).thenReturn(List.of(
                new SymbolPrice(1L, "GOLD", from, null),
                new SymbolPrice(1L, "GOLD", from.plusDays(1), BigDecimal.ZERO),
                new SymbolPrice(1L, "GOLD", from.plusDays(2), new BigDecimal("-1"))));

        assertThat(service().evolve(1L, from, to).points()).isEmpty();
    }

    private SymbolEvolutionService service() {
        return new SymbolEvolutionService(symbolService, symbolPriceRepository);
    }
}
