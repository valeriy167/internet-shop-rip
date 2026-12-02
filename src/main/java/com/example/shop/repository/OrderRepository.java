package com.example.shop.repository;

import com.example.shop.entity.Order;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {
    private final Map<Long, Order> storage = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public long nextId() { return seq.getAndIncrement(); }
    public void save(Order o) { storage.put(o.getId(), o); }
    public Optional<Order> findById(long id) { return Optional.ofNullable(storage.get(id)); }
    public List<Order> findByCustomerId(long customerId) {
        return storage.values().stream().filter(o -> o.getCustomerId() == customerId).toList();
    }
}