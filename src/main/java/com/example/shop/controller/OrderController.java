package com.example.shop.controller;

import com.example.shop.dto.request.OrderCreateRequest;
import com.example.shop.dto.response.OrderResponse;
import com.example.shop.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderCreateRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable long id) { return service.get(id); }

    @GetMapping("/customer/{customerId}")
    public List<OrderResponse> byCustomer(@PathVariable long customerId) {
        return service.findByCustomer(customerId);
    }

    @PatchMapping("/{id}/confirm")
    public OrderResponse confirm(@PathVariable long id) { return service.confirm(id); }

    @PatchMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable long id) { return service.cancel(id); }
}