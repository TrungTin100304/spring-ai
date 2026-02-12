package com.ragvector.config;

import com.ragvector.entity.Product;
import com.ragvector.repository.ProductRepository;
import com.ragvector.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;
import java.util.List;

/**
 * Data Initializer - Seeds sample products
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    private final ProductRepository productRepository;
    private final EmbeddingService embeddingService;

    @Bean
    public CommandLineRunner initData() {
        return args -> {
            if (productRepository.count() == 0) {
                log.info("Initializing sample product data...");

                List<Product> products = List.of(
                    Product.builder()
                        .name("Giỏ quà Tết An Khang")
                        .description("Giỏ quà Tết cao cấp gồm bánh kẹo, mứt Tết, trà, rượu vang. Phù hợp biếu tặng người lớn tuổi, bố mẹ.")
                        .price(new BigDecimal("450000"))
                        .category("Giỏ quà Tết")
                        .targetAudience("elderly")
                        .stockQuantity(100)
                        .build(),

                    Product.builder()
                        .name("Giỏ quà Tết Phú Quý")
                        .description("Giỏ quà sang trọng với rượu vang Pháp, hạt điều, chocola Bỉ. Thích hợp tặng sếp, đối tác kinh doanh.")
                        .price(new BigDecimal("1200000"))
                        .category("Giỏ quà cao cấp")
                        .targetAudience("boss")
                        .stockQuantity(50)
                        .build(),

                    Product.builder()
                        .name("Hộp bánh Tết Truyền Thống")
                        .description("Hộp bánh Tết các loại: bánh chưng, bánh tét, bánh in. Hương vị truyền thống Việt Nam.")
                        .price(new BigDecimal("280000"))
                        .category("Bánh Tết")
                        .targetAudience("family")
                        .stockQuantity(200)
                        .build(),

                    Product.builder()
                        .name("Set quà Tết Doanh Nghiệp")
                        .description("Bộ quà tặng doanh nghiệp gồm hộp quà cao cấp, có thể in logo công ty. Phù hợp tặng khách hàng, nhân viên.")
                        .price(new BigDecimal("800000"))
                        .category("Quà doanh nghiệp")
                        .targetAudience("corporate")
                        .stockQuantity(300)
                        .build(),

                    Product.builder()
                        .name("Hộp mứt Tết Đặc Sản")
                        .description("Mứt dừa, mứt gừng, mứt bí các loại. Làm từ nguyên liệu tự nhiên, không chất bảo quản.")
                        .price(new BigDecimal("150000"))
                        .category("Mứt Tết")
                        .targetAudience("family")
                        .stockQuantity(500)
                        .build(),

                    Product.builder()
                        .name("Rượu vang Chile Reserva")
                        .description("Rượu vang đỏ Chile nhập khẩu, hương vị đậm đà. Thích hợp làm quà biếu sang trọng.")
                        .price(new BigDecimal("650000"))
                        .category("Rượu vang")
                        .targetAudience("boss")
                        .stockQuantity(80)
                        .build(),

                    Product.builder()
                        .name("Trà Ô Long Đài Loan")
                        .description("Trà Ô Long cao cấp từ Đài Loan, hộp quà tặng sang trọng. Phù hợp người lớn tuổi yêu thích trà.")
                        .price(new BigDecimal("350000"))
                        .category("Trà cao cấp")
                        .targetAudience("elderly")
                        .stockQuantity(120)
                        .build(),

                    Product.builder()
                        .name("Hạt điều rang muối Bình Phước")
                        .description("Hạt điều loại 1 Bình Phước, rang muối vừa ăn. Đóng hộp quà tặng đẹp mắt.")
                        .price(new BigDecimal("200000"))
                        .category("Hạt khô")
                        .targetAudience("family")
                        .stockQuantity(400)
                        .build(),

                    Product.builder()
                        .name("Giỏ trái cây nhập khẩu")
                        .description("Giỏ trái cây nhập khẩu cao cấp gồm táo Mỹ, nho Úc, lê Hàn Quốc. Tươi ngon, bổ dưỡng.")
                        .price(new BigDecimal("550000"))
                        .category("Trái cây")
                        .targetAudience("elderly")
                        .stockQuantity(60)
                        .build(),

                    Product.builder()
                        .name("Yến sào cao cấp")
                        .description("Yến sào Khánh Hòa chính gốc, hộp quà tặng sang trọng. Bổ dưỡng cho sức khỏe.")
                        .price(new BigDecimal("2500000"))
                        .category("Yến sào")
                        .targetAudience("elderly")
                        .stockQuantity(30)
                        .build()
                );

                productRepository.saveAll(products);
                log.info("Saved {} sample products", products.size());

                // Generate embeddings for all products
                log.info("Generating embeddings for products...");
                embeddingService.embedAllProducts();
                log.info("Data initialization complete!");
            }
        };
    }
}
