package com.malmal.kiosk.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.malmal.kiosk.domain.Menu;
import com.malmal.kiosk.repository.MenuRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Gemini 메뉴 추천.
 * - 지침(System Instruction): resources/prompts/menu-recommend-system.txt
 * - 상황별 Few-shot 예시:     resources/prompts/menu-recommend-fewshot.json
 * - 판매 중인 메뉴 목록은 매 요청마다 DB에서 읽어 지침 뒤에 붙임 (품절 메뉴 제외 → 없는 메뉴 추천 방지)
 * 반환 형식은 기존과 같은 문장 1개(String). 프론트는 이 문장을 TTS로 읽고, 문장 속 메뉴명으로 추천 카드를 만든다.
 */
@Service
public class GeminiService {

    private static final String GEMINI_API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=";
    private static final String FALLBACK_MESSAGE = "지금은 AI 추천 이용자가 많아서, 인기 메뉴를 대신 골라 드릴게요.";
    private static final int MAX_USER_MESSAGE_LENGTH = 300;

    @Value("${gemini.api.key}")
    private String apiKey;

    private final MenuRepository menuRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final String systemInstruction;
    private final List<FewShotExample> fewShotExamples;

    public record FewShotExample(String situation, String user, String model) {}

    public GeminiService(MenuRepository menuRepository, ObjectMapper objectMapper) throws IOException {
        this.menuRepository = menuRepository;
        this.systemInstruction = readResource("prompts/menu-recommend-system.txt");
        this.fewShotExamples = objectMapper.readValue(
                readResource("prompts/menu-recommend-fewshot.json"), new TypeReference<List<FewShotExample>>() {});
        System.out.println(">>> Gemini 추천 프롬프트 로드: Few-shot " + fewShotExamples.size() + "개");
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank() && !apiKey.equals("YOUR_API_KEY_HERE");
    }

    @SuppressWarnings("unchecked")
    public String getRecommendation(String userMessage) {
        String message = userMessage == null ? "" : userMessage.trim();
        if (message.length() > MAX_USER_MESSAGE_LENGTH) message = message.substring(0, MAX_USER_MESSAGE_LENGTH);

        Map<String, Object> request = buildRequest(message);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

        int maxRetries = 3;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                ResponseEntity<Map> response = restTemplate.postForEntity(GEMINI_API_URL + apiKey, entity, Map.class);
                String text = extractText(response.getBody());
                if (text == null || text.isBlank()) {
                    // 안전 필터 차단 등으로 본문이 없을 때: 재시도해도 같으므로 바로 안내
                    System.err.println("Gemini 응답에 본문이 없습니다: " + response.getBody());
                    return "죄송합니다, 지금은 추천을 드리기 어려워요. 원하시는 맛이나 온도를 말씀해 주시겠어요?";
                }
                return toSpeechText(text);
            } catch (HttpClientErrorException.TooManyRequests e) {
                // 무료 사용량(분당 호출 수) 초과: 몇 초 재시도해도 풀리지 않으므로 바로 대체 문구
                System.err.println("Gemini 사용량 한도 초과(429) → 대체 추천으로 응답");
                return FALLBACK_MESSAGE;
            } catch (Exception e) {
                System.err.println("Gemini API 호출 실패 (시도 " + attempt + "/" + maxRetries + "): " + e.getMessage());
                if (attempt == maxRetries) return FALLBACK_MESSAGE;
                try {
                    Thread.sleep(1500L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return FALLBACK_MESSAGE;
                }
            }
        }
        return FALLBACK_MESSAGE;
    }

    /** systemInstruction(지침 + 판매 메뉴) + Few-shot 대화 + 실제 손님 발화 */
    private Map<String, Object> buildRequest(String message) {
        List<Map<String, Object>> contents = new ArrayList<>();
        for (FewShotExample ex : fewShotExamples) {
            contents.add(turn("user", ex.user()));
            contents.add(turn("model", ex.model()));
        }
        contents.add(turn("user", message.isEmpty() ? "메뉴 추천해 주세요." : message));

        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction + "\n\n" + menuSection()))),
                "contents", contents,
                "generationConfig", Map.of(
                        "temperature", 0.4,          // 상황에 맞게 조금씩 다르게, 지어내지는 않을 정도
                        "maxOutputTokens", 256,
                        "thinkingConfig", Map.of("thinkingBudget", 0)  // 짧은 답변이라 사고 과정 생략 → 응답 지연 감소
                ));
    }

    private static Map<String, Object> turn(String role, String text) {
        return Map.of("role", role, "parts", List.of(Map.of("text", text)));
    }

    /** 현재 DB 기준 판매 중(재고 있음)인 메뉴 목록 */
    private String menuSection() {
        StringBuilder sb = new StringBuilder("[판매 중인 메뉴] 메뉴명 | 종류 | 가격 | 온도\n");
        for (Menu m : menuRepository.findAll()) {
            if (m.getStock() != null && m.getStock() <= 0) continue; // 품절 제외
            sb.append("- ").append(m.getName())
              .append(" | ").append(categoryLabel(m.getCategory()))
              .append(" | ").append(m.getPrice()).append("원")
              .append(" | ").append(temperatureLabel(m.getType()));
            if (m.getComponentNames() != null && !m.getComponentNames().isBlank()) {
                sb.append(" | 구성: ").append(m.getComponentNames().replace(",", ", "));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static String categoryLabel(String category) {
        if (category == null) return "기타";
        return switch (category) {
            case "set" -> "세트";
            case "signature" -> "시그니처";
            case "caffeine" -> "커피";
            case "noncoffee" -> "논커피";
            case "ade" -> "에이드";
            case "dessert" -> "디저트";
            case "tea" -> "차";
            default -> category;
        };
    }

    private static String temperatureLabel(String type) {
        if (type == null) return "온도 정보 없음";
        return switch (type) {
            case "HOT" -> "HOT만";
            case "ICE" -> "ICE만";
            case "BOTH" -> "HOT/ICE";
            case "NONE" -> "온도 선택 없음";
            default -> type;
        };
    }

    @SuppressWarnings("unchecked")
    private static String extractText(Map<String, Object> body) {
        if (body == null) return null;
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
        if (candidates == null || candidates.isEmpty()) return null;
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        if (content == null) return null;
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
        if (parts == null) return null;
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> part : parts) {
            Object t = part.get("text");
            if (t != null) sb.append(t);
        }
        return sb.toString();
    }

    /** TTS로 바로 읽히도록 마크다운·이모지·줄바꿈 제거 */
    static String toSpeechText(String text) {
        String s = text
                .replaceAll("[*#_`~>|]", "")
                .replaceAll("!", ".")
                .replaceAll("[\\p{So}\\p{Cn}\\x{FE0F}\\x{200D}]", "")   // 이모지·기호
                .replaceAll("\\s+", " ")
                .replaceAll("\\.{2,}", ".")
                .trim();
        return s.isEmpty() ? FALLBACK_MESSAGE : s;
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
