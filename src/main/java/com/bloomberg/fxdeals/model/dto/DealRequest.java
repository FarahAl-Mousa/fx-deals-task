package com.bloomberg.fxdeals.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DealRequest {

    @NotBlank(message = "dealUniqueId is required")
    private String dealUniqueId;

    @NotNull(message = "fromCurrencyCode is required")
    @Pattern(regexp = "^[A-Z]{3}$", message = "fromCurrencyCode must be 3 uppercase letters (e.g., USD)")
    private String fromCurrencyCode;

    @NotNull(message = "toCurrencyCode is required")
    @Pattern(regexp = "^[A-Z]{3}$", message = "toCurrencyCode must be 3 uppercase letters (e.g., EUR)")
    private String toCurrencyCode;

    @NotNull(message = "dealTimestamp is required")
    private LocalDateTime dealTimestamp;

    @NotNull(message = "dealAmount is required")
    @Positive(message = "dealAmount must be greater than zero")
    private BigDecimal dealAmount;
}
