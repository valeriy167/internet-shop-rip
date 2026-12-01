package com.example.shop.entity;

public class Stock {
    private final long id;
    private final long productId;
    private String warehouse;
    private int quantity;

    public Stock(long id, long productId, String warehouse, int quantity) {
        this.id = id; this.productId = productId; this.warehouse = warehouse; this.quantity = quantity;
    }
    public long getId() { return id; }
    public long getProductId() { return productId; }
    public String getWarehouse() { return warehouse; }
    public void setWarehouse(String warehouse) { this.warehouse = warehouse; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}