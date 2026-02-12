package com.ragvector.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Intent classification result from LLM
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntentResult {

    private IntentType intent;
    private BigDecimal maxPrice;
    private BigDecimal minPrice;
    private String targetAudience;
    private Integer quantity;
    private String keyword;
    private String rawQuery;

    public enum IntentType {
        PRODUCT_SEARCH,      // Tìm sản phẩm
        STOCK_CHECK,         // Kiểm tra tồn kho
        BULK_ORDER,          // Đơn hàng số lượng lớn
        DISCOUNT_POLICY,     // Chính sách giảm giá
        SHOP_INFO,           // Thông tin cửa hàng
        GENERAL_CHAT         // Trò chuyện chung
    }
}
