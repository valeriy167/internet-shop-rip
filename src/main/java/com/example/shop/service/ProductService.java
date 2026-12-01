package com.example.shop.service;

import com.example.shop.dto.request.*;
import com.example.shop.dto.response.*;
import com.example.shop.entity.Product;
import com.example.shop.exception.ConflictException;
import com.example.shop.exception.NotFoundException;
import com.example.shop.repository.ProductRepository;
import com.example.shop.repository.StockRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ProductService {
    private final ProductRepository products;
    private final StockRepository stocks;

    public ProductService(ProductRepository products, StockRepository stocks) {
        this.products = products; this.stocks = stocks;
    }

    public ProductResponse create(ProductCreateRequest r) {
        Product p = new Product(products.nextId(), r.name(), r.description(),
                r.category(), r.price(), r.manufacturer());
        products.save(p);
        return ProductResponse.from(p);
    }

    public List<ProductResponse> findAll() {
        return products.findAll().stream().map(ProductResponse::from).toList();
    }

    public ProductResponse get(long id) { return ProductResponse.from(find(id)); }

    public ProductResponse update(long id, ProductUpdateRequest r) {
        Product p = find(id);
        p.setName(r.name()); p.setDescription(r.description()); p.setCategory(r.category());
        p.setPrice(r.price()); p.setManufacturer(r.manufacturer());
        return ProductResponse.from(p);
    }

    public void delete(long id) {
        find(id);
        if (stocks.availableQuantity(id) > 0) {
            throw new ConflictException("Cannot delete product with non-zero stock: id=" + id);
        }
        stocks.deleteByProductId(id);
        products.deleteById(id);
    }

    public StockResponse addStock(long productId, StockCreateRequest r) {
        find(productId);
        return StockResponse.from(stocks.add(productId, r.warehouse(), r.quantity()));
    }

    public List<StockResponse> getStock(long productId) {
        find(productId);
        return stocks.findByProductId(productId).stream().map(StockResponse::from).toList();
    }

    private Product find(long id) {
        return products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: id=" + id));
    }
}