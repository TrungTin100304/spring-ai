package com.ragvector.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ragvector.dto.IntentResult;
import com.ragvector.dto.IntentResult.IntentType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Service for classifying user intent using LLM
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IntentClassifierService {

    private final ChatClient.Builder chatClientBuilder;
    private final ObjectMapper objectMapper;

    private static final String INTENT_CLASSIFICATION_PROMPT = """
        Bạn là một AI phân loại intent cho shop quà Tết. Hãy phân tích câu hỏi của khách hàng và trả về JSON với format sau:
        
        {
            "intent": "PRODUCT_SEARCH | STOCK_CHECK | BULK_ORDER | DISCOUNT_POLICY | SHOP_INFO | GENERAL_CHAT",
            "maxPrice": số tiền tối đa (nếu có, đơn vị VNĐ),
            "minPrice": số tiền tối thiểu (nếu có, đơn vị VNĐ),
            "targetAudience": "elderly | boss | family | corporate | null" (đối tượng được nhắc đến),
            "quantity": số lượng cần mua (nếu có),
            "keyword": từ khóa chính (nếu có)
        }
        
        Quy tắc phân loại:
        - PRODUCT_SEARCH: Tìm kiếm sản phẩm, gợi ý quà, hỏi về sản phẩm
        - STOCK_CHECK: Hỏi về số lượng tồn kho, còn hàng không
        - BULK_ORDER: Đặt hàng số lượng lớn (>10), mua sỉ
        - DISCOUNT_POLICY: Hỏi về giảm giá, khuyến mãi, chính sách
        - SHOP_INFO: Hỏi địa chỉ, giờ mở cửa, thông tin shop
        - GENERAL_CHAT: Các câu hỏi chung khác
        
        Chỉ trả về JSON, không có text khác.
        
        Câu hỏi: %s
        """;

    public IntentResult classifyIntent(String userMessage) {
        log.info("Classifying intent for: {}", userMessage);

        try {
            ChatClient chatClient = chatClientBuilder.build();

            String response = chatClient.prompt()
                .user(String.format(INTENT_CLASSIFICATION_PROMPT, userMessage))
                .call()
                .content();

            log.debug("Intent classification response: {}", response);

            return parseIntentResponse(response, userMessage);

        } catch (Exception e) {
            log.error("Error classifying intent", e);
            return IntentResult.builder()
                .intent(IntentType.GENERAL_CHAT)
                .rawQuery(userMessage)
                .build();
        }
    }

    private IntentResult parseIntentResponse(String response, String originalQuery) {
        try {
            // Clean response - remove markdown code blocks if present
            String cleanResponse = response.trim();
            if (cleanResponse.startsWith("```json")) {
                cleanResponse = cleanResponse.substring(7);
            }
            if (cleanResponse.startsWith("```")) {
                cleanResponse = cleanResponse.substring(3);
            }
            if (cleanResponse.endsWith("```")) {
                cleanResponse = cleanResponse.substring(0, cleanResponse.length() - 3);
            }
            cleanResponse = cleanResponse.trim();

            JsonNode jsonNode = objectMapper.readTree(cleanResponse);

            IntentResult.IntentResultBuilder builder = IntentResult.builder()
                .rawQuery(originalQuery);

            // Parse intent
            String intentStr = jsonNode.has("intent") ? jsonNode.get("intent").asText() : "GENERAL_CHAT";
            builder.intent(IntentType.valueOf(intentStr));

            // Parse optional fields
            if (jsonNode.has("maxPrice") && !jsonNode.get("maxPrice").isNull()) {
                builder.maxPrice(new BigDecimal(jsonNode.get("maxPrice").asText()));
            }

            if (jsonNode.has("minPrice") && !jsonNode.get("minPrice").isNull()) {
                builder.minPrice(new BigDecimal(jsonNode.get("minPrice").asText()));
            }

            if (jsonNode.has("targetAudience") && !jsonNode.get("targetAudience").isNull()
                && !"null".equals(jsonNode.get("targetAudience").asText())) {
                builder.targetAudience(jsonNode.get("targetAudience").asText());
            }

            if (jsonNode.has("quantity") && !jsonNode.get("quantity").isNull()) {
                builder.quantity(jsonNode.get("quantity").asInt());
            }

            if (jsonNode.has("keyword") && !jsonNode.get("keyword").isNull()) {
                builder.keyword(jsonNode.get("keyword").asText());
            }

            return builder.build();

        } catch (Exception e) {
            log.error("Error parsing intent response: {}", response, e);
            return IntentResult.builder()
                .intent(IntentType.GENERAL_CHAT)
                .rawQuery(originalQuery)
                .build();
        }
    }
}
