package com.finsight.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SymbolEvolutionPoint(
        LocalDate date,
        BigDecimal adjustedClose,
        BigDecimal ma20,
        BigDecimal ma50,
        BigDecimal ma100,
        BigDecimal ma200) {
}
