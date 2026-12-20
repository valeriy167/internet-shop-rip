package com.example.shop.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "stocks")
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private String warehouse;

    @Column(nullable = false)
    private int quantity;

    protected Stock() { }

    public Stock(Product product, String warehouse, int quantity) {
        this.product = product; this.warehouse = warehouse; this.quantity = quantity;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getWarehouse() { return warehouse; }
    public void setWarehouse(String warehouse) { this.warehouse = warehouse; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}