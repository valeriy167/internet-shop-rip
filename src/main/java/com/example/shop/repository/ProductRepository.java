package com.example.shop.repository;

import com.example.shop.entity.Product;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class ProductRepository {
    private final Map<Long, Product> storage = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public long nextId() { return seq.getAndIncrement(); }
    public void save(Product p) { storage.put(p.getId(), p); }
    public Optional<Product> findById(long id) { return Optional.ofNullable(storage.get(id)); }
    public List<Product> findAll() { return new ArrayList<>(storage.values()); }
    public void deleteById(long id) { storage.remove(id); }
}