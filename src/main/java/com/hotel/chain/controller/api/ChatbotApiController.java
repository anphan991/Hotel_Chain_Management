package com.hotel.chain.controller.api;

import com.hotel.chain.chatbot.HotelChatbotService;
import com.hotel.chain.dto.request.ChatbotRequest;
import com.hotel.chain.dto.response.ChatbotResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chatbot")
@RequiredArgsConstructor
@Tag(name = "AI Chatbot", description = "Trợ lý ảo tư vấn đặt phòng & chính sách khách sạn UTEHotel")
public class ChatbotApiController {

    private final HotelChatbotService hotelChatbotService;

    @PostMapping("/chat")
    @Operation(summary = "Gửi tin nhắn tới Trợ lý ảo UTEHotel AI")
    public ResponseEntity<ChatbotResponse> chat(@Valid @RequestBody ChatbotRequest request) {
        return ResponseEntity.ok(hotelChatbotService.processUserMessage(request));
    }
}
