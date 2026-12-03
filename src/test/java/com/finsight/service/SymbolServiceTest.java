package com.finsight.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.finsight.dto.CreateSymbolRequest;
import com.finsight.model.Symbol;
import com.finsight.repository.SymbolRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SymbolServiceTest {

        @Mock
        private SymbolRepository symbolRepository;

        @InjectMocks
        private SymbolService symbolService;

        @Test
        void createsAndNormalizesSymbol() {
                CreateSymbolRequest request = new CreateSymbolRequest(
                                " aapl ", " Apple ", " United States ", " nasdaq ", " usd ", " stock ",
                                " us0378331005 ");
                Symbol saved = new Symbol(42L, "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock",
                                "US0378331005");

                when(symbolRepository.findByCode("AAPL")).thenReturn(Optional.empty());
                when(symbolRepository.findByIsin("US0378331005")).thenReturn(Optional.empty());
                when(symbolRepository.save(any(Symbol.class))).thenReturn(saved);

                Symbol result = symbolService.create(request);

                assertThat(result).isEqualTo(saved);
                verify(symbolRepository)
                                .save(new Symbol(null, "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock",
                                                "US0378331005"));
        }

        @Test
        void rejectsExistingCodeBeforeSaving() {
                CreateSymbolRequest request = new CreateSymbolRequest(
                                "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock", "US0378331005");
                when(symbolRepository.findByCode("AAPL")).thenReturn(Optional.of(
                                new Symbol(1L, "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock",
                                                "US0378331005")));

                assertThatThrownBy(() -> symbolService.create(request))
                                .isInstanceOf(SymbolAlreadyExistsException.class)
                                .hasMessageContaining("AAPL");
                verify(symbolRepository, never()).save(any(Symbol.class));
        }

        @Test
        void rejectsExistingIsinBeforeSaving() {
                CreateSymbolRequest request = new CreateSymbolRequest(
                                "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock", "US0378331005");
                when(symbolRepository.findByCode("AAPL")).thenReturn(Optional.empty());
                when(symbolRepository.findByIsin("US0378331005")).thenReturn(Optional.of(
                                new Symbol(1L, "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock",
                                                "US0378331005")));

                assertThatThrownBy(() -> symbolService.create(request))
                                .isInstanceOf(SymbolAlreadyExistsException.class)
                                .hasMessageContaining("US0378331005");
                verify(symbolRepository, never()).save(any(Symbol.class));
        }

        @Test
        void rejectsBlankFieldBeforeRepositoryCalls() {
                CreateSymbolRequest request = new CreateSymbolRequest(
                                " ", "Apple", "United States", "NASDAQ", "USD", "stock", "US0378331005");

                assertThatThrownBy(() -> symbolService.create(request))
                                .isInstanceOf(IllegalArgumentException.class)
                                .hasMessageContaining("code");
                verify(symbolRepository, never()).findByCode(any());
                verify(symbolRepository, never()).save(any(Symbol.class));
        }

        @Test
        void deletesExistingSymbol() {
                Symbol existing = new Symbol(42L, "AAPL", "Apple", "United States", "NASDAQ", "USD", "stock",
                                "US0378331005");
                when(symbolRepository.findById(42L)).thenReturn(Optional.of(existing));
                when(symbolRepository.deleteById(42L)).thenReturn(true);

                symbolService.delete(42L);

                verify(symbolRepository).deleteById(42L);
        }

        @Test
        void rejectsUnknownSymbolBeforeDeletion() {
                when(symbolRepository.findById(404L)).thenReturn(Optional.empty());

                assertThatThrownBy(() -> symbolService.delete(404L))
                                .isInstanceOf(SymbolNotFoundException.class)
                                .hasMessageContaining("404");
                verify(symbolRepository, never()).deleteById(any());
        }

        @Test
        void rejectsNullSymbolId() {
                assertThatThrownBy(() -> symbolService.delete(null))
                                .isInstanceOf(IllegalArgumentException.class)
                                .hasMessageContaining("null");
                verify(symbolRepository, never()).findById(any());
        }

        @Test
        void rejectsNegativeSymbolId() {
                assertThatThrownBy(() -> symbolService.delete(-1L))
                                .isInstanceOf(IllegalArgumentException.class)
                                .hasMessageContaining("positive");
                verify(symbolRepository, never()).findById(any());
        }
}
