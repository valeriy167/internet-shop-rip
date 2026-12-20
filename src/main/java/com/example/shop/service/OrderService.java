package com.example.shop.service;

import com.example.shop.dto.request.OrderCreateRequest;
import com.example.shop.dto.request.OrderItemRequest;
import com.example.shop.dto.response.OrderResponse;
import com.example.shop.entity.*;
import com.example.shop.exception.ConflictException;
import com.example.shop.exception.NotFoundException;
import com.example.shop.repository.OrderRepository;
import com.example.shop.repository.ProductRepository;
import com.example.shop.repository.StockRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final ProductRepository products;
    private final StockRepository stocks;

    public OrderService(OrderRepository orders, ProductRepository products, StockRepository stocks) {
        this.orders = orders; this.products = products; this.stocks = stocks;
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
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(long id) { return OrderResponse.from(find(id)); }

    @Transactional(readOnly = true)
    public List<OrderResponse> findByCustomer(long customerId) {
        return orders.findByCustomerIdOrderByIdAsc(customerId).stream()
                .map(OrderResponse::from).toList();
    }

    @Transactional
    public OrderResponse confirm(long id) {
        Order o = find(id);
        if (o.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Only PENDING order can be confirmed, current: " + o.getStatus());
        }
        o.setStatus(OrderStatus.CONFIRMED);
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
        return OrderResponse.from(o);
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