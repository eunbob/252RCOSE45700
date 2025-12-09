package com.koreauniv.interview_bot;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    record ChatRequest(String sessionId, String message){}

    @PostMapping
    public Map<String, String> chat(@RequestBody ChatRequest request){
        // 세션 ID가 없으면 임시로 하나 생성 (첫 접속인 경우)
        String sessionId = (request.sessionId() == null || request.sessionId().isEmpty())
                ? UUID.randomUUID().toString()
                : request.sessionId();

        String response = chatService.chat(sessionId, request.message());

        return Map.of(
                "sessionId", sessionId,
                "response", response
        );
    }
}
