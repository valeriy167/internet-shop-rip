package com.example.shop.controller;

import com.example.shop.dto.response.OrderResponse;
import com.example.shop.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
public class OrderReactiveController {
    private final OrderService orderService;

    public OrderReactiveController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Реактивный endpoint: Mono<OrderResponse> — неблокирующее получение
    @GetMapping("/{id}/reactive")
    public Mono<OrderResponse> getOrderReactive(@PathVariable long id) {
        return orderService.getOrderReactive(id);
    }
}