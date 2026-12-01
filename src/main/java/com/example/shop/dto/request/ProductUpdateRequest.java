package com.example.shop.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductUpdateRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @Size(max = 1000) String description,
        @NotBlank String category,
        @NotNull @Positive BigDecimal price,
        @Size(max = 100) String manufacturer) {}