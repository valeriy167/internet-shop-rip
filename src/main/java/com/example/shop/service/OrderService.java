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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final ProductRepository products;
    private final StockRepository stocks;

    public OrderService(OrderRepository orders, ProductRepository products, StockRepository stocks) {
        this.orders = orders; this.products = products; this.stocks = stocks;
    }

    public OrderResponse create(OrderCreateRequest r) {
        // 1. товары существуют? копим запрошенное количество по каждому товару
        Map<Long, Integer> requested = new HashMap<>();
        for (OrderItemRequest ir : r.items()) {
            Product p = products.findById(ir.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: id=" + ir.productId()));
            requested.merge(p.getId(), ir.quantity(), Integer::sum);
        }
        // 2. бизнес-проверка наличия -> 409
        requested.forEach((productId, qty) -> {
            int available = stocks.availableQuantity(productId);
            if (available < qty) {
                throw new ConflictException("Not enough stock for product id=" + productId
                        + ": requested " + qty + ", available " + available);
            }
        });
        // 3. позиции по АКТУАЛЬНЫМ ценам + итоговая сумма
        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest ir : r.items()) {
            Product p = products.findById(ir.productId()).orElseThrow();
            items.add(new OrderItem(p.getId(), p.getName(), ir.quantity(), p.getPrice()));
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(ir.quantity())));
        }
        // 4. списываем остатки и сохраняем заказ
        requested.forEach(stocks::decrease);
        Order order = new Order(orders.nextId(), r.customerId(), items, total,
                OrderStatus.PENDING, LocalDateTime.now());
        orders.save(order);
        return OrderResponse.from(order);
    }

    public OrderResponse get(long id) { return OrderResponse.from(find(id)); }

    public List<OrderResponse> findByCustomer(long customerId) {
        return orders.findByCustomerId(customerId).stream().map(OrderResponse::from).toList();
    }

    public OrderResponse confirm(long id) {
        Order o = find(id);
        if (o.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Only PENDING order can be confirmed, current: " + o.getStatus());
        }
        o.setStatus(OrderStatus.CONFIRMED);
        return OrderResponse.from(o);
    }

    public OrderResponse cancel(long id) {
        Order o = find(id);
        if (o.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Order already cancelled: id=" + id);
        }
        o.getItems().forEach(i -> stocks.increase(i.getProductId(), i.getQuantity()));
        o.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.from(o);
    }

    private Order find(long id) {
        return orders.findById(id)
                .orElseThrow(() -> new NotFoundException("Order not found: id=" + id));
    }
}