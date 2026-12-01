package com.example.shop.controller;

import com.example.shop.dto.request.*;
import com.example.shop.dto.response.*;
import com.example.shop.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) { this.service = service; }

    @PostMapping                                                    // 201
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductCreateRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));
    }

    @GetMapping                                                     // 200
    public List<ProductResponse> list() { return service.findAll(); }

    @GetMapping("/{id}")                                            // 200 / 404
    public ProductResponse get(@PathVariable long id) { return service.get(id); }

    @PutMapping("/{id}")                                            // 200 / 404
    public ProductResponse update(@PathVariable long id, @Valid @RequestBody ProductUpdateRequest r) {
        return service.update(id, r);
    }

    @DeleteMapping("/{id}")                                         // 204 / 404 / 409
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/stock")                                     // 201
    public ResponseEntity<StockResponse> addStock(@PathVariable long id,
                                                  @Valid @RequestBody StockCreateRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addStock(id, r));
    }

    @GetMapping("/{id}/stock")                                      // 200
    public List<StockResponse> stock(@PathVariable long id) { return service.getStock(id); }
}