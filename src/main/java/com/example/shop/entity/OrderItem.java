package com.example.shop.entity;

import java.math.BigDecimal;

public class OrderItem {
    private final long productId;
    private final String productName;
    private final int quantity;
    private final BigDecimal priceAtOrder;

    public OrderItem(long productId, String productName, int quantity, BigDecimal priceAtOrder) {
        this.productId = productId; this.productName = productName;
        this.quantity = quantity; this.priceAtOrder = priceAtOrder;
    }
    public long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getPriceAtOrder() { return priceAtOrder; }
}