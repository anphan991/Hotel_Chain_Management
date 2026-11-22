package com.hotel.chain.chatbot;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class GeminiClient {

    @Value("${gemini.api-key:}")
    private String apiKey;

    @Value("${gemini.api-url:https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent}")
    private String apiUrl;

    private final RestClient restClient;

    public GeminiClient() {
        this.restClient = RestClient.builder().build();
    }

    /**
     * Gửi câu hỏi dạng text tới Gemini 1.5 Flash và nhận phản hồi văn bản
     */
    public String askGemini(String prompt) {
        if (apiKey == null || apiKey.isBlank() || apiKey.contains("YOUR_FREE_API_KEY")) {
            return "UTEHotel AI Prototype: API Key chưa được cấu hình. Vui lòng set biến môi trường GEMINI_API_KEY.";
        }

        String fullUrl = apiUrl + "?key=" + apiKey;

        // Chuẩn bị payload đúng schema của Google AI Studio
        Map<String, Object> requestBody = Map.of(
            "contents", List.of(
                Map.of("parts", List.of(Map.of("text", prompt)))
            )
        );

        try {
            Map response = restClient.post()
                .uri(fullUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

            if (response != null && response.containsKey("candidates")) {
                List candidates = (List) response.get("candidates");
                if (!candidates.isEmpty()) {
                    Map firstCandidate = (Map) candidates.get(0);
                    Map content = (Map) firstCandidate.get("content");
                    List parts = (List) content.get("parts");
                    Map firstPart = (Map) parts.get(0);
                    return (String) firstPart.get("text");
                }
            }
            return "Không nhận được phản hồi từ AI.";
        } catch (Exception e) {
            log.error("Lỗi khi gọi Gemini API: {}", e.getMessage());
            return "Lỗi kết nối Gemini AI: " + e.getMessage();
        }
    }
}
