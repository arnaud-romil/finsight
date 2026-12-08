package com.finsight.service;

import com.finsight.dto.Base100ComparisonPoint;
import com.finsight.dto.Base100ComparisonResponse;
import com.finsight.dto.Base100ComparisonSeries;
import com.finsight.dto.CorrelationMatrix;
import com.finsight.model.Symbol;
import com.finsight.model.SymbolPrice;
import com.finsight.repository.SymbolPriceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class Base100ComparisonService {

    private static final int MAX_SYMBOLS = 50;
    private static final int CALCULATION_SCALE = 12;
    private static final int RESULT_SCALE = 6;

    private final SymbolService symbolService;
    private final SymbolPriceRepository symbolPriceRepository;

    public Base100ComparisonService(
            SymbolService symbolService,
            SymbolPriceRepository symbolPriceRepository) {
        this.symbolService = symbolService;
        this.symbolPriceRepository = symbolPriceRepository;
    }

    public Base100ComparisonResponse compare(List<Long> symbolIds, LocalDate from, LocalDate to) {
        validateParameters(symbolIds, from, to);

        List<Long> distinctIds = symbolIds.stream().distinct().toList();
        List<Symbol> symbols = symbolService.findByIds(distinctIds);
        List<SymbolPrice> prices = symbolPriceRepository.findBySymbolIdsAndDateBetween(distinctIds, from, to);

        Map<Long, Symbol> symbolsById = symbols.stream()
                .collect(Collectors.toMap(Symbol::id, symbol -> symbol));

        Map<Long, List<SymbolPrice>> pricesBySymbol = new LinkedHashMap<>();
        for (SymbolPrice price : prices) {
            pricesBySymbol.computeIfAbsent(price.symbolId(), ignored -> new ArrayList<>()).add(price);
        }

        List<Base100ComparisonSeries> series = new ArrayList<>();
        List<Long> ignoredSymbolIds = new ArrayList<>();

        for (Long symbolId : distinctIds) {
            Symbol symbol = symbolsById.get(symbolId);
            if (symbol == null) {
                ignoredSymbolIds.add(symbolId);
                continue;
            }

            List<SymbolPrice> symbolPrices = pricesBySymbol.get(symbolId);
            if (symbolPrices == null || symbolPrices.isEmpty()) {
                ignoredSymbolIds.add(symbolId);
                continue;
            }

            symbolPrices.sort((left, right) -> left.date().compareTo(right.date()));
            BigDecimal baseline = symbolPrices.getFirst().adjustedClose();
            if (baseline == null || baseline.compareTo(BigDecimal.ZERO) <= 0) {
                ignoredSymbolIds.add(symbolId);
                continue;
            }

            List<Base100ComparisonPoint> points = symbolPrices.stream()
                    .filter(price -> price.adjustedClose() != null)
                    .filter(price -> price.adjustedClose().compareTo(BigDecimal.ZERO) > 0)
                    .map(price -> new Base100ComparisonPoint(
                            price.date(),
                            price.adjustedClose(),
                            calculateBase100(price.adjustedClose(), baseline)))
                    .toList();

            if (points.isEmpty()) {
                ignoredSymbolIds.add(symbolId);
                continue;
            }

            series.add(new Base100ComparisonSeries(
                    symbol.id(),
                    symbol.code(),
                    symbol.name(),
                    symbol.exchange(),
                    symbol.currency(),
                    baseline,
                    points));
        }

        return new Base100ComparisonResponse(from, to, series, ignoredSymbolIds, calculateCorrelationMatrix(series));
    }

    private CorrelationMatrix calculateCorrelationMatrix(List<Base100ComparisonSeries> series) {
        int size = series.size();
        List<List<Double>> values = new ArrayList<>(size);
        List<List<Integer>> observationCounts = new ArrayList<>(size);

        for (int row = 0; row < size; row++) {
            List<Double> valueRow = new ArrayList<>(size);
            List<Integer> countRow = new ArrayList<>(size);
            Map<LocalDate, Double> left = pointsByDate(series.get(row));

            for (int column = 0; column < size; column++) {
                Map<LocalDate, Double> right = pointsByDate(series.get(column));
                List<Double> leftValues = new ArrayList<>();
                List<Double> rightValues = new ArrayList<>();

                for (Map.Entry<LocalDate, Double> entry : left.entrySet()) {
                    Double rightValue = right.get(entry.getKey());
                    if (rightValue != null) {
                        leftValues.add(entry.getValue());
                        rightValues.add(rightValue);
                    }
                }

                countRow.add(leftValues.size());
                valueRow.add(calculatePearson(leftValues, rightValues));
            }

            values.add(valueRow);
            observationCounts.add(countRow);
        }

        return new CorrelationMatrix(values, observationCounts);
    }

    private Map<LocalDate, Double> pointsByDate(Base100ComparisonSeries series) {
        Map<LocalDate, Double> points = new LinkedHashMap<>();
        for (Base100ComparisonPoint point : series.points()) {
            if (point.base100() != null) {
                points.put(point.date(), point.base100().doubleValue());
            }
        }
        return points;
    }

    private Double calculatePearson(List<Double> left, List<Double> right) {
        if (left.size() < 2 || left.size() != right.size())
            return null;

        double leftMean = left.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double rightMean = right.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double covariance = 0.0;
        double leftVariance = 0.0;
        double rightVariance = 0.0;

        for (int index = 0; index < left.size(); index++) {
            double leftDelta = left.get(index) - leftMean;
            double rightDelta = right.get(index) - rightMean;
            covariance += leftDelta * rightDelta;
            leftVariance += leftDelta * leftDelta;
            rightVariance += rightDelta * rightDelta;
        }

        if (leftVariance == 0.0 || rightVariance == 0.0)
            return null;

        double correlation = covariance / Math.sqrt(leftVariance * rightVariance);
        if (!Double.isFinite(correlation))
            return null;
        double bounded = Math.clamp(correlation, -1.0, 1.0);
        if (bounded > 0.999999999999)
            return 1.0;
        if (bounded < -0.999999999999)
            return -1.0;
        return bounded;
    }

    private void validateParameters(List<Long> symbolIds, LocalDate from, LocalDate to) {
        if (symbolIds == null || symbolIds.isEmpty()) {
            throw new IllegalArgumentException("symbolIds must not be empty");
        }
        if (symbolIds.size() > MAX_SYMBOLS) {
            throw new IllegalArgumentException("A maximum of " + MAX_SYMBOLS + " symbols is allowed");
        }
        if (symbolIds.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("symbolIds must not contain null values");
        }
        if (from == null || to == null) {
            throw new IllegalArgumentException("from and to dates must not be null");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("from date must be before or equal to to date");
        }
    }

    private BigDecimal calculateBase100(BigDecimal current, BigDecimal baseline) {
        return BigDecimal.valueOf(100)
                .multiply(current)
                .divide(baseline, CALCULATION_SCALE, RoundingMode.HALF_UP)
                .setScale(RESULT_SCALE, RoundingMode.HALF_UP);
    }
}
