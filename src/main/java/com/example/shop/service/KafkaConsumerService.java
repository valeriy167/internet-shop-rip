package com.example.shop.service;

import com.example.shop.event.ProductEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
public class KafkaConsumerService {
    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerService.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private static final String PROCESSED_PREFIX = "processed:";
    private static final Duration PROCESSED_TTL = Duration.ofHours(24);

    public KafkaConsumerService(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "product-events", groupId = "shop-group")
    public void consumeProductEvent(String message) {
        try {
            ProductEvent event = mapper.readValue(message, ProductEvent.class);
            
            // Идемпотентность: проверяем, не обрабатывали ли уже
            String key = PROCESSED_PREFIX + event.eventId();
            Boolean alreadyProcessed = redis.hasKey(key);
            if (Boolean.TRUE.equals(alreadyProcessed)) {
                log.info("Duplicate event skipped: {}", event.eventId());
                return;
            }
            
            log.info("Product event received: type={}, productId={}, name={}", 
                event.type(), event.productId(), event.productName());
            
            // Помечаем как обработанный
            redis.opsForValue().set(key, "true", PROCESSED_TTL);
            
        } catch (Exception e) {
            log.error("Failed to process product event: {}", message, e);
        }
    }
}