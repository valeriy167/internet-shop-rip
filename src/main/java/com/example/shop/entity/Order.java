package com.example.shop.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class Order {
    private final long id;
    private final long customerId;
    private final List<OrderItem> items;
    private final BigDecimal totalAmount;
    private final LocalDateTime createdAt;
    private OrderStatus status;

    public Order(long id, long customerId, List<OrderItem> items,
                 BigDecimal totalAmount, OrderStatus status, LocalDateTime createdAt) {
        this.id = id; this.customerId = customerId; this.items = items;
        this.totalAmount = totalAmount; this.status = status; this.createdAt = createdAt;
    }
    public long getId() { return id; }
    public long getCustomerId() { return customerId; }
    public List<OrderItem> getItems() { return items; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
}