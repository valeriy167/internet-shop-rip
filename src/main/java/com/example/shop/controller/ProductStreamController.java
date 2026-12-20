package com.example.shop.controller;

import com.example.shop.dto.response.ProductResponse;
import com.example.shop.service.ProductService;
import java.time.Duration;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/products")
public class ProductStreamController {
    private final ProductService productService;

    public ProductStreamController(ProductService productService) {
        this.productService = productService;
    }

    // Реактивный endpoint: Flux<ProductResponse> — поток обновлений
    // Каждые 5 секунд отправляем актуальный список продуктов
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<List<ProductResponse>> streamProducts() {
        return Flux.interval(Duration.ofSeconds(5))
                .map(tick -> productService.findAll());
    }
}