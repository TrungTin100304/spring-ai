package com.ragvector.service;

import com.ragvector.dto.ChatRequest;
import com.ragvector.dto.ChatResponse;
import com.ragvector.dto.IntentResult;
import com.ragvector.dto.IntentResult.IntentType;
import com.ragvector.entity.ChatMessage;
import com.ragvector.entity.ChatMessage.MessageRole;
import com.ragvector.entity.ChatSession;
import com.ragvector.entity.Product;
import com.ragvector.repository.ChatMessageRepository;
import com.ragvector.repository.ChatSessionRepository;
import com.ragvector.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Core Chat Service - RAG Pipeline Orchestrator
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatClient.Builder chatClientBuilder;
    private final IntentClassifierService intentClassifierService;
    private final EmbeddingService embeddingService;
    private final ProductRepository productRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;

    private static final String SYSTEM_PROMPT = """
        Bạn là nhân viên tư vấn bán hàng của Shop Quà Tết. Nhiệm vụ của bạn:
        
        1. Tư vấn và gợi ý các sản phẩm quà Tết phù hợp với nhu cầu khách hàng
        2. Trả lời câu hỏi về sản phẩm, giá cả, tồn kho
        3. Hỗ trợ thông tin về chính sách giảm giá, đặt hàng số lượng lớn
        
        QUY TẮC QUAN TRỌNG:
        - KHÔNG được bịa thông tin về sản phẩm, giá, tồn kho
        - CHỈ sử dụng thông tin từ context được cung cấp
        - Nếu không có thông tin, hãy nói rõ và đề xuất liên hệ hotline
        - Trả lời lịch sự, thân thiện, bằng tiếng Việt
        
        Thông tin cửa hàng:
        - Địa chỉ: 123 Đường Nguyễn Huệ, Quận 1, TP.HCM
        - Hotline: 1900-1234
        - Giờ mở cửa: 8:00 - 21:00 hàng ngày
        
        Chính sách giảm giá:
        - Mua từ 10 sản phẩm: Giảm 5%
        - Mua từ 50 sản phẩm: Giảm 10%
        - Mua từ 100 sản phẩm: Giảm 15% + Free ship
        """;

    @Transactional
    public ChatResponse chat(ChatRequest request) {
        log.info("Processing chat request: {}", request.getMessage());

        try {
            // 1. Get or create session
            ChatSession session = getOrCreateSession(request);

            // 2. Save user message
            saveMessage(session, MessageRole.USER, request.getMessage());

            // 3. Classify intent
            IntentResult intent = intentClassifierService.classifyIntent(request.getMessage());
            log.info("Detected intent: {}", intent.getIntent());

            // 4. Retrieve relevant data based on intent
            String context = retrieveContext(intent);

            // 5. Build RAG prompt and call LLM
            String response = generateResponse(request.getMessage(), context, intent);

            // 6. Save assistant message
            saveMessage(session, MessageRole.ASSISTANT, response);

            return ChatResponse.success(session.getId(), response, intent.getIntent());

        } catch (Exception e) {
            log.error("Error processing chat request", e);
            return ChatResponse.error(e.getMessage());
        }
    }

    private ChatSession getOrCreateSession(ChatRequest request) {
        if (request.getSessionId() != null) {
            return chatSessionRepository.findById(request.getSessionId())
                .orElseGet(() -> createNewSession(request.getUserId()));
        }
        return createNewSession(request.getUserId());
    }

    private ChatSession createNewSession(String userId) {
        ChatSession session = ChatSession.builder()
            .userId(userId)
            .build();
        return chatSessionRepository.save(session);
    }

    private void saveMessage(ChatSession session, MessageRole role, String content) {
        ChatMessage message = ChatMessage.builder()
            .session(session)
            .role(role)
            .content(content)
            .build();
        chatMessageRepository.save(message);
    }

    private String retrieveContext(IntentResult intent) {
        StringBuilder context = new StringBuilder();

        switch (intent.getIntent()) {
            case PRODUCT_SEARCH -> {
                // Combine semantic search with structured query
                List<Product> products = retrieveProducts(intent);
                List<Document> semanticResults = embeddingService.searchSimilar(intent.getRawQuery(), 5);

                context.append("=== SẢN PHẨM TÌM THẤY ===\n");

                // Add products from structured query
                if (!products.isEmpty()) {
                    context.append("\nKết quả từ database:\n");
                    for (Product p : products) {
                        context.append(formatProduct(p)).append("\n");
                    }
                }

                // Add semantic search results
                if (!semanticResults.isEmpty()) {
                    context.append("\nKết quả tìm kiếm liên quan:\n");
                    for (Document doc : semanticResults) {
                        context.append(doc.getText()).append("\n---\n");
                    }
                }

                if (products.isEmpty() && semanticResults.isEmpty()) {
                    context.append("Không tìm thấy sản phẩm phù hợp.\n");
                }
            }

            case STOCK_CHECK -> {
                List<Product> products = retrieveProducts(intent);
                context.append("=== THÔNG TIN TỒN KHO ===\n");
                for (Product p : products) {
                    context.append(String.format("- %s: Còn %d sản phẩm (Giá: %s VNĐ)\n",
                        p.getName(), p.getStockQuantity(), p.getPrice()));
                }
            }

            case BULK_ORDER -> {
                context.append("=== CHÍNH SÁCH ĐẶT HÀNG SỐ LƯỢNG LỚN ===\n");
                context.append("- Mua từ 10 sản phẩm: Giảm 5%\n");
                context.append("- Mua từ 50 sản phẩm: Giảm 10%\n");
                context.append("- Mua từ 100 sản phẩm: Giảm 15% + Free ship\n");
                context.append("- Đơn hàng doanh nghiệp: Liên hệ hotline để được báo giá riêng\n");

                // Include relevant products if quantity specified
                if (intent.getQuantity() != null) {
                    List<Product> availableProducts = productRepository
                        .findByStockQuantityGreaterThanEqual(intent.getQuantity());
                    context.append("\nSản phẩm có đủ số lượng:\n");
                    for (Product p : availableProducts) {
                        context.append(formatProduct(p)).append("\n");
                    }
                }
            }

            case DISCOUNT_POLICY -> {
                context.append("=== CHÍNH SÁCH GIẢM GIÁ ===\n");
                context.append("1. Giảm giá theo số lượng:\n");
                context.append("   - 10-49 sản phẩm: Giảm 5%\n");
                context.append("   - 50-99 sản phẩm: Giảm 10%\n");
                context.append("   - 100+ sản phẩm: Giảm 15% + Free ship\n\n");
                context.append("2. Khuyến mãi Tết 2026:\n");
                context.append("   - Giảm thêm 5% cho đơn hàng thanh toán trước\n");
                context.append("   - Tặng thiệp chúc Tết cao cấp cho mỗi đơn hàng\n");
            }

            case SHOP_INFO -> {
                context.append("=== THÔNG TIN CỬA HÀNG ===\n");
                context.append("Tên: Shop Quà Tết\n");
                context.append("Địa chỉ: 123 Đường Nguyễn Huệ, Quận 1, TP.HCM\n");
                context.append("Hotline: 1900-1234\n");
                context.append("Email: contact@quatet.vn\n");
                context.append("Giờ mở cửa: 8:00 - 21:00 hàng ngày\n");
                context.append("Giao hàng: Toàn quốc\n");
            }

            case GENERAL_CHAT -> {
                // For general chat, use semantic search to find relevant context
                List<Document> results = embeddingService.searchSimilar(intent.getRawQuery(), 3);
                if (!results.isEmpty()) {
                    context.append("=== THÔNG TIN LIÊN QUAN ===\n");
                    for (Document doc : results) {
                        context.append(doc.getText()).append("\n---\n");
                    }
                }
            }
        }

        return context.toString();
    }

    private List<Product> retrieveProducts(IntentResult intent) {
        // Apply filters based on intent constraints
        if (intent.getMaxPrice() != null && intent.getTargetAudience() != null) {
            return productRepository.findByAudienceAndMaxPrice(
                intent.getTargetAudience(), intent.getMaxPrice());
        }

        if (intent.getMaxPrice() != null && intent.getQuantity() != null) {
            return productRepository.findByPriceAndAvailability(
                intent.getMaxPrice(), intent.getQuantity());
        }

        if (intent.getMaxPrice() != null) {
            return productRepository.findByPriceLessThanEqual(intent.getMaxPrice());
        }

        if (intent.getTargetAudience() != null) {
            return productRepository.findByTargetAudience(intent.getTargetAudience());
        }

        if (intent.getKeyword() != null) {
            return productRepository.searchByKeyword(intent.getKeyword());
        }

        // Default: return top products
        return productRepository.findAll().stream().limit(10).collect(Collectors.toList());
    }

    private String formatProduct(Product p) {
        return String.format("• %s - Giá: %s VNĐ - Phù hợp: %s - Còn: %d",
            p.getName(),
            p.getPrice(),
            p.getTargetAudience() != null ? p.getTargetAudience() : "Mọi đối tượng",
            p.getStockQuantity());
    }

    private String generateResponse(String userMessage, String context, IntentResult intent) {
        ChatClient chatClient = chatClientBuilder.build();

        String augmentedPrompt = String.format("""
            %s
            
            === CONTEXT ===
            %s
            
            === CÂU HỎI KHÁCH HÀNG ===
            %s
            
            Hãy trả lời câu hỏi dựa trên context ở trên. Nếu không có thông tin trong context, hãy nói rõ và gợi ý liên hệ hotline.
            """, SYSTEM_PROMPT, context, userMessage);

        return chatClient.prompt()
            .user(augmentedPrompt)
            .call()
            .content();
    }

    /**
     * Get conversation history for a session
     */
    public List<ChatMessage> getHistory(Long sessionId) {
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }
}
