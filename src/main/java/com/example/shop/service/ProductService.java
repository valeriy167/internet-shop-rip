package com.example.shop.service;

import com.example.shop.dto.request.*;
import com.example.shop.dto.response.*;
import com.example.shop.entity.Product;
import com.example.shop.entity.Stock;
import com.example.shop.event.ProductEvent;
import com.example.shop.exception.CacheException;
import com.example.shop.exception.ConflictException;
import com.example.shop.exception.NotFoundException;
import com.example.shop.repository.ProductRepository;
import com.example.shop.repository.StockRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository products;
    private final StockRepository stocks;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final KafkaProducerService kafkaProducer;

    private static final String PRODUCT_KEY_PREFIX = "product:";
    private static final String ALL_PRODUCTS_KEY = "products:all";
    private static final Duration PRODUCT_TTL = Duration.ofMinutes(10);
    private static final Duration LIST_TTL = Duration.ofMinutes(5);

    public ProductService(ProductRepository products, StockRepository stocks,
                          StringRedisTemplate redis, ObjectMapper mapper,
                          KafkaProducerService kafkaProducer) {
        this.products = products; this.stocks = stocks;
        this.redis = redis; this.mapper = mapper;
        this.kafkaProducer = kafkaProducer;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest r) {
        Product p = products.save(
                new Product(r.name(), r.description(), r.category(), r.price(), r.manufacturer()));
        invalidateAllProductsCache();
        
        // Отправляем событие в Kafka
        kafkaProducer.sendProductEvent(new ProductEvent(
            UUID.randomUUID().toString(),
            "CREATED",
            p.getId(),
            p.getName(),
            LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        ));
        
        return ProductResponse.from(p);
    }

    @Transactional(readOnly = true)
    public ProductResponse get(long id) {
        String key = PRODUCT_KEY_PREFIX + id;
        String cached = redis.opsForValue().get(key);
        if (cached != null) {
            try {
                return mapper.readValue(cached, ProductResponse.class);
            } catch (Exception e) {
                throw new CacheException("Failed to deserialize product " + id, e);
            }
        }
        Product p = find(id);
        ProductResponse response = ProductResponse.from(p);
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(response), PRODUCT_TTL);
        } catch (Exception e) {
            throw new CacheException("Failed to cache product " + id, e);
        }
        return response;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        String cached = redis.opsForValue().get(ALL_PRODUCTS_KEY);
        if (cached != null) {
            try {
                return mapper.readValue(cached, new TypeReference<List<ProductResponse>>() {});
            } catch (Exception e) {
                throw new CacheException("Failed to deserialize products list", e);
            }
        }
        List<ProductResponse> list = products.findAll().stream()
                .map(ProductResponse::from).toList();
        try {
            redis.opsForValue().set(ALL_PRODUCTS_KEY, mapper.writeValueAsString(list), LIST_TTL);
        } catch (Exception e) {
            throw new CacheException("Failed to cache products list", e);
        }
        return list;
    }

    @Transactional
    public ProductResponse update(long id, ProductUpdateRequest r) {
        Product p = find(id);
        p.setName(r.name()); p.setDescription(r.description()); p.setCategory(r.category());
        p.setPrice(r.price()); p.setManufacturer(r.manufacturer());
        redis.delete(PRODUCT_KEY_PREFIX + id);
        invalidateAllProductsCache();
        
        // Отправляем событие в Kafka
        kafkaProducer.sendProductEvent(new ProductEvent(
            UUID.randomUUID().toString(),
            "UPDATED",
            p.getId(),
            p.getName(),
            LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        ));
        
        return ProductResponse.from(p);
    }

    @Transactional
    public void delete(long id) {
        Product p = find(id);
        if (stocks.availableQuantity(p.getId()) > 0) {
            throw new ConflictException("Cannot delete product with non-zero stock: id=" + id);
        }
        stocks.deleteByProductId(p.getId());
        products.delete(p);
        redis.delete(PRODUCT_KEY_PREFIX + id);
        invalidateAllProductsCache();
        
        // Отправляем событие в Kafka
        kafkaProducer.sendProductEvent(new ProductEvent(
            UUID.randomUUID().toString(),
            "DELETED",
            p.getId(),
            p.getName(),
            LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        ));
    }

    @Transactional
    public StockResponse addStock(long productId, StockCreateRequest r) {
        Product p = find(productId);
        StockResponse resp = StockResponse.from(stocks.save(new Stock(p, r.warehouse(), r.quantity())));
        invalidateAllProductsCache();
        return resp;
    }

    @Transactional(readOnly = true)
    public List<StockResponse> getStock(long productId) {
        find(productId);
        return stocks.findByProductId(productId).stream().map(StockResponse::from).toList();
    }

    private void invalidateAllProductsCache() {
        redis.delete(ALL_PRODUCTS_KEY);
    }

    private Product find(long id) {
        return products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: id=" + id));
    }
}