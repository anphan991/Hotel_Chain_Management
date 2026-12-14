package com.hotel.chain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatbotRequest {

    @NotBlank(message = "Nội dung tin nhắn không được để trống")
    @Size(max = 1000, message = "Tin nhắn tối đa 1000 ký tự")
    private String message;

    /** Lịch sử hội thoại gần nhất từ sessionStorage của trình duyệt (tối đa 6 lượt được dùng) */
    @Builder.Default
    private List<ChatHistoryItem> history = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChatHistoryItem {
        private String role; // "user" hoặc "model"
        private String text;
    }
}
