package com.ragvector.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "product")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private BigDecimal price;

    private String category;

    @Column(name = "target_audience")
    private String targetAudience; // elderly, boss, family, corporate

    @Column(name = "stock_quantity")
    private Integer stockQuantity;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Generate text for embedding
     */
    public String toEmbeddingText() {
        return String.format("""
            Tên sản phẩm: %s
            Mô tả: %s
            Giá: %s VNĐ
            Danh mục: %s
            Đối tượng phù hợp: %s
            """,
            name,
            description,
            price,
            category != null ? category : "Không xác định",
            targetAudience != null ? targetAudience : "Mọi đối tượng"
        );
    }
}
