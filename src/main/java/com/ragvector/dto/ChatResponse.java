package com.ragvector.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    private Long sessionId;
    private String message;
    private LocalDateTime timestamp;
    private IntentResult.IntentType detectedIntent;
    private boolean success;
    private String errorMessage;

    public static ChatResponse success(Long sessionId, String message, IntentResult.IntentType intent) {
        return ChatResponse.builder()
                .sessionId(sessionId)
                .message(message)
                .timestamp(LocalDateTime.now())
                .detectedIntent(intent)
                .success(true)
                .build();
    }

    public static ChatResponse error(String errorMessage) {
        return ChatResponse.builder()
                .message("Xin lỗi, đã có lỗi xảy ra. Vui lòng thử lại sau.")
                .timestamp(LocalDateTime.now())
                .success(false)
                .errorMessage(errorMessage)
                .build();
    }
}
