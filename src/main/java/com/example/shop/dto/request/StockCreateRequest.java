package com.example.shop.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record StockCreateRequest(
        @NotBlank String warehouse,
        @Positive int quantity) {}