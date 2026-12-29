package com.hotel.chain.controller.api;

import com.hotel.chain.chatbot.GeminiClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@Profile({"local", "dev"})
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/chatbot")
@RequiredArgsConstructor
public class ChatbotTestApiController {

    private final GeminiClient geminiClient;

    @GetMapping("/test")
    public ResponseEntity<Map<String, Object>> testChatbot(
        @RequestParam(value = "message", defaultValue = "Xin chào, hãy giới thiệu ngắn gọn về trợ lý ảo chuỗi khách sạn UTEHotel.") String message) {

        String prompt = "Bạn là trợ lý ảo thân thiện của chuỗi khách sạn UTEHotel Collection 5 sao. Hãy trả lời câu sau bằng tiếng Việt: " + message;
        String reply = geminiClient.askGemini(prompt);

        return ResponseEntity.ok(Map.of(
            "status", "SUCCESS",
            "prompt", message,
            "aiResponse", reply
        ));
    }
}
