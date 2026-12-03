package com.finsight.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSymbolRequest(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 100) String country,
        @NotBlank @Size(max = 20) String exchange,
        @NotBlank @Size(max = 10) String currency,
        @NotBlank @Size(max = 50) String type,
        @NotBlank @Size(max = 12) String isin) {
}
