package com.example.shop.service;

import com.example.shop.dto.request.OrderCreateRequest;
import com.example.shop.dto.request.OrderItemRequest;
import com.example.shop.dto.response.OrderResponse;
import com.example.shop.entity.*;
import com.example.shop.event.OrderEvent;
import com.example.shop.exception.CacheException;
import com.example.shop.exception.ConflictException;
import com.example.shop.exception.NotFoundException;
import com.example.shop.repository.OrderRepository;
import com.example.shop.repository.ProductRepository;
import com.example.shop.repository.StockRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final ProductRepository products;
    private final StockRepository stocks;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final KafkaProducerService kafkaProducer;

    private static final String ORDER_KEY_PREFIX = "order:";
    private static final String CUSTOMER_LIST_KEY = "customer:";
    private static final Duration ORDER_TTL = Duration.ofMinutes(10);
    private static final Duration LIST_TTL = Duration.ofMinutes(5);

    public OrderService(OrderRepository orders, ProductRepository products,
                        StockRepository stocks, StringRedisTemplate redis,
                        ObjectMapper mapper, KafkaProducerService kafkaProducer) {
        this.orders = orders; this.products = products; this.stocks = stocks;
        this.redis = redis; this.mapper = mapper;
        this.kafkaProducer = kafkaProducer;
    }

    @Transactional
    public OrderResponse create(OrderCreateRequest r) {
        Map<Long, Integer> requested = new LinkedHashMap<>();
        Map<Long, Product> cache = new HashMap<>();
        for (OrderItemRequest ir : r.items()) {
            Product p = products.findById(ir.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: id=" + ir.productId()));
            cache.put(p.getId(), p);
            requested.merge(p.getId(), ir.quantity(), Integer::sum);
        }

        Map<Long, List<Stock>> locked = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> e : requested.entrySet()) {
            List<Stock> rows = stocks.findByProductIdForUpdate(e.getKey());
            int available = rows.stream().mapToInt(Stock::getQuantity).sum();
            if (available < e.getValue()) {
                throw new ConflictException("Not enough stock for product id=" + e.getKey()
                        + ": requested " + e.getValue() + ", available " + available);
            }
            locked.put(e.getKey(), rows);
        }

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest ir : r.items()) {
            Product p = cache.get(ir.productId());
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(ir.quantity())));
        }

        Order order = new Order(r.customerId(), total, OrderStatus.PENDING, LocalDateTime.now());
        for (OrderItemRequest ir : r.items()) {
            Product p = cache.get(ir.productId());
            order.addItem(new OrderItem(order, p, ir.quantity(), p.getPrice()));
        }

        locked.forEach((productId, rows) -> {
            int remaining = requested.get(productId);
            for (Stock s : rows) {
                if (remaining == 0) break;
                int take = Math.min(s.getQuantity(), remaining);
                s.setQuantity(s.getQuantity() - take);
                remaining -= take;
            }
        });

        orders.save(order);
        invalidateCustomerOrdersCache(r.customerId());
        
        // Отправляем событие в Kafka
        kafkaProducer.sendOrderEvent(new OrderEvent(
            UUID.randomUUID().toString(),
            "CREATED",
            order.getId(),
            r.customerId(),
            LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        ));
        
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(long id) {
        String key = ORDER_KEY_PREFIX + id;
        String cached = redis.opsForValue().get(key);
        if (cached != null) {
            try {
                return mapper.readValue(cached, OrderResponse.class);
            } catch (Exception e) {
                throw new CacheException("Failed to deserialize order " + id, e);
            }
        }
        Order o = find(id);
        OrderResponse response = OrderResponse.from(o);
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(response), ORDER_TTL);
        } catch (Exception e) {
            throw new CacheException("Failed to cache order " + id, e);
        }
        return response;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findByCustomer(long customerId) {
        String listKey = CUSTOMER_LIST_KEY + customerId;
        List<String> cachedIds = redis.opsForList().range(listKey, 0, -1);

        if (cachedIds != null && !cachedIds.isEmpty()) {
            List<OrderResponse> result = new ArrayList<>();
            for (String idStr : cachedIds) {
                String orderKey = ORDER_KEY_PREFIX + idStr;
                String cached = redis.opsForValue().get(orderKey);
                if (cached != null) {
                    try {
                        result.add(mapper.readValue(cached, OrderResponse.class));
                    } catch (Exception e) {
                        throw new CacheException("Failed to deserialize order " + idStr, e);
                    }
                }
            }
            return result;
        }

        List<Order> dbOrders = orders.findByCustomerIdOrderByIdAsc(customerId);
        List<OrderResponse> result = new ArrayList<>();
        for (Order o : dbOrders) {
            OrderResponse resp = OrderResponse.from(o);
            result.add(resp);
            try {
                redis.opsForValue().set(ORDER_KEY_PREFIX + o.getId(),
                        mapper.writeValueAsString(resp), ORDER_TTL);
                redis.opsForList().rightPush(listKey, String.valueOf(o.getId()));
            } catch (Exception e) {
                throw new CacheException("Failed to cache order " + o.getId(), e);
            }
        }
        redis.expire(listKey, LIST_TTL);
        return result;
    }

    // Реактивный метод: Mono<OrderResponse> — неблокирующее получение заказа
    public Mono<OrderResponse> getOrderReactive(long id) {
        return Mono.fromCallable(() -> {
            Order o = orders.findById(id)
                    .orElseThrow(() -> new NotFoundException("Order not found: id=" + id));
            return OrderResponse.from(o);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Transactional
    public OrderResponse confirm(long id) {
        Order o = find(id);
        if (o.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Only PENDING order can be confirmed, current: " + o.getStatus());
        }
        o.setStatus(OrderStatus.CONFIRMED);
        redis.delete(ORDER_KEY_PREFIX + id);
        invalidateCustomerOrdersCache(o.getCustomerId());
        return OrderResponse.from(o);
    }

    @Transactional
    public OrderResponse cancel(long id) {
        Order o = find(id);
        if (o.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Order already cancelled: id=" + id);
        }
        for (OrderItem item : o.getItems()) {
            returnStock(item.getProduct().getId(), item.getQuantity());
        }
        o.setStatus(OrderStatus.CANCELLED);
        redis.delete(ORDER_KEY_PREFIX + id);
        invalidateCustomerOrdersCache(o.getCustomerId());
        
        // Отправляем событие в Kafka
        kafkaProducer.sendOrderEvent(new OrderEvent(
            UUID.randomUUID().toString(),
            "CANCELLED",
            o.getId(),
            o.getCustomerId(),
            LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        ));
        
        return OrderResponse.from(o);
    }

    private void invalidateCustomerOrdersCache(long customerId) {
        redis.delete(CUSTOMER_LIST_KEY + customerId);
    }

    private void returnStock(Long productId, int qty) {
        List<Stock> rows = stocks.findByProductIdForUpdate(productId);
        if (rows.isEmpty()) {
            Product p = products.findById(productId).orElseThrow();
            stocks.save(new Stock(p, "main", qty));
            return;
        }
        Stock s = rows.get(0);
        s.setQuantity(s.getQuantity() + qty);
    }

    private Order find(long id) {
        return orders.findById(id)
                .orElseThrow(() -> new NotFoundException("Order not found: id=" + id));
    }
}