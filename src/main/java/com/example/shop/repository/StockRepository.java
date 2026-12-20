package com.example.shop.repository;

import com.example.shop.entity.Stock;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockRepository extends JpaRepository<Stock, Long> {

    List<Stock> findByProductId(Long productId);

    @Query("select coalesce(sum(s.quantity), 0) from Stock s where s.product.id = :productId")
    int availableQuantity(@Param("productId") Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.product.id = :productId order by s.id")
    List<Stock> findByProductIdForUpdate(@Param("productId") Long productId);

    void deleteByProductId(Long productId);
}