package com.example.shop.event;

public record OrderEvent(
    String eventId,
    String type,
    long orderId,
    long customerId,
    String timestamp
) {}