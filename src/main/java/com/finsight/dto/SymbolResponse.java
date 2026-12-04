package com.finsight.dto;

public record SymbolResponse(
                Long id,
                String code,
                String name,
                String country,
                String exchange,
                String currency,
                String type,
                String isin) {
}
