package com.example.shop.dto.response;

import com.example.shop.entity.Stock;

public record StockResponse(long id, long productId, String warehouse, int quantity) {
    public static StockResponse from(Stock s) {
        return new StockResponse(s.getId(), s.getProduct().getId(), s.getWarehouse(), s.getQuantity());
    }
}