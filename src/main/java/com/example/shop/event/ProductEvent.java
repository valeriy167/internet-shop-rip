package com.example.shop.event;

public record ProductEvent(
    String eventId,
    String type,
    long productId,
    String productName,
    String timestamp
) {}