package com.hotel.chain.dto.response;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatbotResponse {

    private String reply;

    @Builder.Default
    private List<ChatbotRoomSuggestionDTO> suggestedRooms = new ArrayList<>();

    @Builder.Default
    private List<String> quickReplies = new ArrayList<>();

    private long responseTimeMs;
}
