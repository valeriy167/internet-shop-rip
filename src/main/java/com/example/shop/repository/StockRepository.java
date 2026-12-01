package com.example.shop.repository;

import com.example.shop.entity.Stock;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class StockRepository {
    private final Map<Long, Stock> storage = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public Stock add(long productId, String warehouse, int quantity) {
        Stock s = new Stock(seq.getAndIncrement(), productId, warehouse, quantity);
        storage.put(s.getId(), s);
        return s;
    }

    public List<Stock> findByProductId(long productId) {
        return storage.values().stream().filter(s -> s.getProductId() == productId).toList();
    }

    public int availableQuantity(long productId) {
        return findByProductId(productId).stream().mapToInt(Stock::getQuantity).sum();
    }

    public synchronized void decrease(long productId, int qty) {
        for (Stock s : findByProductId(productId)) {
            if (s.getQuantity() >= qty) { s.setQuantity(s.getQuantity() - qty); return; }
        }
        throw new IllegalStateException("Not enough stock"); // недостижимо: проверка в сервисе
    }

    public synchronized void increase(long productId, int qty) {
        List<Stock> list = findByProductId(productId);
        if (list.isEmpty()) { add(productId, "main", qty); return; }
        Stock s = list.get(0);
        s.setQuantity(s.getQuantity() + qty);
    }

    public void deleteByProductId(long productId) {
        storage.values().removeIf(s -> s.getProductId() == productId);
    }
}