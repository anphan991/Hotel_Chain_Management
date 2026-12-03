package com.hotel.chain.chatbot;

import com.hotel.chain.dto.request.ChatbotRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class GeminiClient {

    private static final String DEFAULT_GEMINI_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    @Value("${gemini.api-key:}")
    private String apiKey;

    @Value("${gemini.api-url:}")
    private String apiUrl;

    private final RestClient restClient;

    public GeminiClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(8000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return apiKey != null
            && !apiKey.isBlank()
            && !apiKey.contains("YOUR_FREE_API_KEY")
            && !apiKey.contains("your_api_key");
    }

    /** Tương thích endpoint /api/chatbot/test của Sprint 1 */
    public String askGemini(String prompt) {
        if (!isConfigured()) {
            return "UTEHotel AI Prototype: API Key chưa được cấu hình. Vui lòng set biến môi trường GEMINI_API_KEY.";
        }
        String reply = chatWithSystemPrompt(HotelKnowledgePrompt.SYSTEM_INSTRUCTION, List.of(), prompt);
        return reply != null ? reply : "Không nhận được phản hồi từ AI.";
    }

    /**
     * Gọi Gemini với System Instruction + lịch sử hội thoại + tin nhắn kèm dữ liệu động.
     * Trả về null nếu chưa cấu hình key hoặc lỗi để caller kích hoạt Fallback.
     */
    @SuppressWarnings("unchecked")
    public String chatWithSystemPrompt(
        String systemInstruction,
        List<ChatbotRequest.ChatHistoryItem> history,
        String userMessageWithContext
    ) {
        if (!isConfigured()) {
            return null;
        }

        String effectiveUrl = (apiUrl != null && !apiUrl.isBlank()) ? apiUrl.trim() : DEFAULT_GEMINI_URL;
        String fullUrl = effectiveUrl + "?key=" + apiKey.trim();

        List<Map<String, Object>> contents = new ArrayList<>();
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - 6);
            for (int i = start; i < history.size(); i++) {
                ChatbotRequest.ChatHistoryItem item = history.get(i);
                if (item.getText() == null || item.getText().isBlank()) {
                    continue;
                }
                String role = "model".equalsIgnoreCase(item.getRole()) ? "model" : "user";
                contents.add(Map.of("role", role, "parts", List.of(Map.of("text", item.getText().trim()))));
            }
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", userMessageWithContext))));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("system_instruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
        body.put("contents", contents);
        body.put("generationConfig", Map.of("temperature", 0.4, "maxOutputTokens", 450));

        try {
            Map<String, Object> response = restClient.post()
                .uri(fullUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

            if (response != null && response.get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                Map<String, Object> first = (Map<String, Object>) candidates.get(0);
                Map<String, Object> content = (Map<String, Object>) first.get("content");
                if (content != null && content.get("parts") instanceof List<?> parts && !parts.isEmpty()) {
                    Object text = ((Map<String, Object>) parts.get(0)).get("text");
                    if (text != null) {
                        return text.toString().trim();
                    }
                }
            }
            log.warn("Gemini API trả về phản hồi rỗng.");
            return null;
        } catch (Exception e) {
            log.error("Lỗi khi gọi Gemini API: {}", e.getMessage());
            return null;
        }
    }
}
