package com.finsight.service;

import com.finsight.dto.SymbolEvolutionPoint;
import com.finsight.dto.SymbolEvolutionResponse;
import com.finsight.model.Symbol;
import com.finsight.model.SymbolPrice;
import com.finsight.repository.SymbolPriceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SymbolEvolutionService {

    private static final int RESULT_SCALE = 6;
    private static final int CALCULATION_SCALE = 12;

    private final SymbolService symbolService;
    private final SymbolPriceRepository symbolPriceRepository;

    public SymbolEvolutionService(SymbolService symbolService, SymbolPriceRepository symbolPriceRepository) {
        this.symbolService = symbolService;
        this.symbolPriceRepository = symbolPriceRepository;
    }

    public SymbolEvolutionResponse evolve(Long symbolId, LocalDate from, LocalDate to) {
        validate(symbolId, from, to);
        Symbol symbol = symbolService.findById(symbolId);

        List<SymbolPrice> prices = symbolPriceRepository.findEvolutionSeries(symbolId, from, to).stream()
                .filter(price -> price.adjustedClose() != null)
                .filter(price -> price.adjustedClose().compareTo(BigDecimal.ZERO) > 0)
                .sorted((left, right) -> left.date().compareTo(right.date()))
                .toList();

        List<SymbolEvolutionPoint> points = new ArrayList<>();
        for (int index = 0; index < prices.size(); index++) {
            SymbolPrice price = prices.get(index);
            if (price.date().isBefore(from)) {
                continue;
            }

            points.add(new SymbolEvolutionPoint(
                    price.date(),
                    price.adjustedClose().setScale(RESULT_SCALE, RoundingMode.HALF_UP),
                    movingAverage(prices, index, 20),
                    movingAverage(prices, index, 50),
                    movingAverage(prices, index, 100),
                    movingAverage(prices, index, 200)));
        }

        return new SymbolEvolutionResponse(
                symbol.id(), symbol.code(), symbol.name(), symbol.exchange(), symbol.currency(),
                from, to, points);
    }

    private void validate(Long symbolId, LocalDate from, LocalDate to) {
        if (symbolId == null) {
            throw new IllegalArgumentException("symbolId must not be null");
        }
        if (symbolId <= 0) {
            throw new IllegalArgumentException("symbolId must be positive");
        }
        if (from == null || to == null) {
            throw new IllegalArgumentException("from and to must not be null");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("from date must be before or equal to to date");
        }
    }

    private BigDecimal movingAverage(List<SymbolPrice> prices, int currentIndex, int window) {
        if (currentIndex + 1 < window) {
            return null;
        }

        BigDecimal sum = BigDecimal.ZERO;
        for (int index = currentIndex - window + 1; index <= currentIndex; index++) {
            sum = sum.add(prices.get(index).adjustedClose());
        }
        return sum.divide(BigDecimal.valueOf(window), CALCULATION_SCALE, RoundingMode.HALF_UP)
                .setScale(RESULT_SCALE, RoundingMode.HALF_UP);
    }
}
