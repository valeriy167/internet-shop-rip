package com.example.shop.entity;

import java.math.BigDecimal;

public class Product {
    private final long id;
    private String name;
    private String description;
    private String category;
    private BigDecimal price;
    private String manufacturer;

    public Product(long id, String name, String description, String category,
                   BigDecimal price, String manufacturer) {
        this.id = id; this.name = name; this.description = description;
        this.category = category; this.price = price; this.manufacturer = manufacturer;
    }
    public long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
}