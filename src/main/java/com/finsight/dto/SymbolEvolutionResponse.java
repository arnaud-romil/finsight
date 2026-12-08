package com.finsight.dto;

import java.time.LocalDate;
import java.util.List;

public record SymbolEvolutionResponse(
        Long symbolId,
        String symbolCode,
        String name,
        String exchange,
        String currency,
        LocalDate from,
        LocalDate to,
        List<SymbolEvolutionPoint> points) {
}
