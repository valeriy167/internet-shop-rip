package com.example.shop.dto.response;

import com.example.shop.entity.Order;
import com.example.shop.entity.OrderItem;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(long id, long customerId, List<Item> items,
                            BigDecimal totalAmount, String status, LocalDateTime createdAt) {

    public record Item(long productId, String productName, int quantity, BigDecimal priceAtOrder) {
        static Item from(OrderItem i) {
            return new Item(i.getProduct().getId(), i.getProduct().getName(),
                    i.getQuantity(), i.getPriceAtOrder());
        }
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getCustomerId(),
                o.getItems().stream().map(Item::from).toList(),
                o.getTotalAmount(), o.getStatus().name(), o.getCreatedAt());
    }
}