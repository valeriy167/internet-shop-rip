package com.example.shop.service;

import com.example.shop.event.OrderEvent;
import com.example.shop.event.ProductEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper mapper;

    public KafkaProducerService(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper mapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.mapper = mapper;
    }

    public void sendProductEvent(ProductEvent event) {
        try {
            kafkaTemplate.send("product-events", event.eventId(), mapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize ProductEvent", e);
        }
    }

    public void sendOrderEvent(OrderEvent event) {
        try {
            kafkaTemplate.send("order-events", event.eventId(), mapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize OrderEvent", e);
        }
    }
}