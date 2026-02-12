package com.ragvector.repository;

import com.ragvector.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCategory(String category);

    List<Product> findByTargetAudience(String targetAudience);

    List<Product> findByPriceLessThanEqual(BigDecimal maxPrice);

    List<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);

    List<Product> findByStockQuantityGreaterThanEqual(Integer quantity);

    @Query("SELECT p FROM Product p WHERE p.price <= :maxPrice AND p.stockQuantity >= :quantity")
    List<Product> findByPriceAndAvailability(@Param("maxPrice") BigDecimal maxPrice,
                                              @Param("quantity") Integer quantity);

    @Query("SELECT p FROM Product p WHERE p.targetAudience = :audience AND p.price <= :maxPrice")
    List<Product> findByAudienceAndMaxPrice(@Param("audience") String audience,
                                             @Param("maxPrice") BigDecimal maxPrice);

    @Query("SELECT p FROM Product p WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Product> searchByKeyword(@Param("keyword") String keyword);
}
