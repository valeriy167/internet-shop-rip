package com.example.shop.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record OrderCreateRequest(
        @NotNull Long customerId,
        @NotEmpty(message = "Order must contain at least one item")
        List<@Valid OrderItemRequest> items) {}