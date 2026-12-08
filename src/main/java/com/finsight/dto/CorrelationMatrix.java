package com.finsight.dto;

import java.util.List;

public record CorrelationMatrix(
        List<List<Double>> values,
        List<List<Integer>> observationCounts) {
}
