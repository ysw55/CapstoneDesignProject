package com.malmal.kiosk.controller;

import com.malmal.kiosk.service.GeminiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GeminiService geminiService;

    public AiController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    @PostMapping("/recommend")
    public ResponseEntity<Map<String, String>> recommend(@RequestBody Map<String, String> request) {
        if (!geminiService.isConfigured()) {
            // 키가 없으면 재시도 없이 즉시 503 → 프론트가 대체 추천을 보여주고 콘솔에 원인 출력
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("code", "GEMINI_API_KEY_MISSING",
                                 "message", "서버에 GEMINI_API_KEY 가 설정되지 않아 AI 추천을 사용할 수 없습니다."));
        }
        String userMessage = request.getOrDefault("message", "");
        return ResponseEntity.ok(Map.of("recommendation", geminiService.getRecommendation(userMessage)));
    }
}
