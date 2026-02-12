package com.ragvector.controller;

import com.ragvector.entity.Product;
import com.ragvector.repository.ProductRepository;
import com.ragvector.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for Product Management
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductRepository productRepository;
    private final EmbeddingService embeddingService;

    /**
     * Get all products
     */
    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        return ResponseEntity.ok(productRepository.findAll());
    }

    /**
     * Get product by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable Long id) {
        return productRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new product
     */
    @PostMapping
    public ResponseEntity<Product> createProduct(@RequestBody Product product) {
        Product saved = productRepository.save(product);
        // Generate embedding for the new product
        embeddingService.embedProduct(saved);
        return ResponseEntity.ok(saved);
    }

    /**
     * Update a product
     */
    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(@PathVariable Long id, @RequestBody Product product) {
        return productRepository.findById(id)
            .map(existing -> {
                existing.setName(product.getName());
                existing.setDescription(product.getDescription());
                existing.setPrice(product.getPrice());
                existing.setCategory(product.getCategory());
                existing.setTargetAudience(product.getTargetAudience());
                existing.setStockQuantity(product.getStockQuantity());
                Product saved = productRepository.save(existing);
                // Re-generate embedding
                embeddingService.embedProduct(saved);
                return ResponseEntity.ok(saved);
            })
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Delete a product
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        if (productRepository.existsById(id)) {
            productRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Re-generate embeddings for all products
     */
    @PostMapping("/embeddings/regenerate")
    public ResponseEntity<Map<String, String>> regenerateEmbeddings() {
        log.info("Regenerating all product embeddings...");
        embeddingService.embedAllProducts();
        return ResponseEntity.ok(Map.of("status", "Embeddings regenerated successfully"));
    }
}
