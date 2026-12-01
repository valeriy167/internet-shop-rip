package com.example.shop.dto.response;

import com.example.shop.entity.Product;
import java.math.BigDecimal;

public record ProductResponse(long id, String name, String description,
                              String category, BigDecimal price, String manufacturer) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(),
                p.getCategory(), p.getPrice(), p.getManufacturer());
    }
}