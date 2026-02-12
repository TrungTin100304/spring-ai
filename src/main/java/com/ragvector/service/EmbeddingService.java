package com.ragvector.service;

import com.ragvector.entity.Product;
import com.ragvector.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Service for managing product embeddings in pgvector
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmbeddingService {

    private final VectorStore vectorStore;
    private final ProductRepository productRepository;

    /**
     * Generate and store embedding for a product
     */
    @Transactional
    public void embedProduct(Product product) {
        log.info("Generating embedding for product: {}", product.getName());

        Document document = new Document(
            product.toEmbeddingText(),
            Map.of(
                "productId", product.getId().toString(),
                "name", product.getName(),
                "price", product.getPrice().toString(),
                "category", product.getCategory() != null ? product.getCategory() : "",
                "targetAudience", product.getTargetAudience() != null ? product.getTargetAudience() : "",
                "stockQuantity", product.getStockQuantity().toString()
            )
        );

        vectorStore.add(List.of(document));
        log.info("Embedding stored for product ID: {}", product.getId());
    }

    /**
     * Generate embeddings for all products
     */
    @Transactional
    public void embedAllProducts() {
        log.info("Generating embeddings for all products...");
        List<Product> products = productRepository.findAll();

        List<Document> documents = products.stream()
            .map(product -> new Document(
                product.toEmbeddingText(),
                Map.of(
                    "productId", product.getId().toString(),
                    "name", product.getName(),
                    "price", product.getPrice().toString(),
                    "category", product.getCategory() != null ? product.getCategory() : "",
                    "targetAudience", product.getTargetAudience() != null ? product.getTargetAudience() : "",
                    "stockQuantity", product.getStockQuantity().toString()
                )
            ))
            .toList();

        if (!documents.isEmpty()) {
            vectorStore.add(documents);
            log.info("Generated embeddings for {} products", products.size());
        }
    }

    /**
     * Search similar products using semantic search
     */
    public List<Document> searchSimilar(String query, int topK) {
        log.info("Searching for similar products: {}", query);
        return vectorStore.similaritySearch(query);
    }
}
