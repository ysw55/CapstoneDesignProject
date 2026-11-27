package com.malmal.kiosk.controller;

import com.malmal.kiosk.domain.OrderRecord;
import com.malmal.kiosk.service.OrderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final OrderService orderService;
    private final RestTemplate restTemplate = new RestTemplate();
    private final String secretKey;

    public PaymentController(OrderService orderService, @Value("${toss.secret.key}") String secretKey) {
        this.orderService = orderService;
        this.secretKey = secretKey;
    }

    /** 토스페이먼츠 결제창 결제 후 승인 (VITE_PAYMENT_MODE=toss 일 때 사용) */
    @PostMapping("/confirm")
    public ResponseEntity<?> confirmPayment(@RequestBody Map<String, Object> requestData) {
        String paymentKey = (String) requestData.get("paymentKey");
        String orderId = (String) requestData.get("orderId");
        Number amount = (Number) requestData.get("amount");
        List<Map<String, Object>> cartItems = cartItemsOf(requestData);

        if (paymentKey == null || orderId == null || amount == null) {
            return error(HttpStatus.BAD_REQUEST, "paymentKey, orderId, amount 가 필요합니다.");
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String encodedAuth = Base64.getEncoder().encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);

            Map<String, Object> body = Map.of("paymentKey", paymentKey, "orderId", orderId, "amount", amount);
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    "https://api.tosspayments.com/v1/payments/confirm", new HttpEntity<>(body, headers), Map.class);

            if (cartItems != null && !cartItems.isEmpty()) {
                orderService.completeOrder(cartItems, amount.intValue());
            }
            return ResponseEntity.ok(response.getBody());
        } catch (HttpStatusCodeException e) {
            // 토스가 거절한 경우: 사유(code/message)를 그대로 전달
            System.out.println("[토스 승인 거절] " + e.getStatusCode() + " " + e.getResponseBodyAsString());
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        } catch (Exception e) {
            e.printStackTrace();
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "결제 승인 처리 중 오류: " + e.getMessage());
        }
    }

    /** 현금 결제 (키오스크 화면의 5초 시뮬레이션 후 호출) */
    @PostMapping("/cash")
    public ResponseEntity<?> confirmCashPayment(@RequestBody Map<String, Object> requestData) {
        return completeWithoutPg(requestData, "CASH");
    }

    /** 시연용 신용카드 결제 (실제 카드 승인 없음, VITE_PAYMENT_MODE=demo 기본값) */
    @PostMapping("/demo-card")
    public ResponseEntity<?> confirmDemoCardPayment(@RequestBody Map<String, Object> requestData) {
        return completeWithoutPg(requestData, "DEMO_CARD");
    }

    private ResponseEntity<?> completeWithoutPg(Map<String, Object> requestData, String method) {
        List<Map<String, Object>> cartItems = cartItemsOf(requestData);
        if (cartItems == null || cartItems.isEmpty()) {
            return error(HttpStatus.BAD_REQUEST, "장바구니가 비어 있습니다.");
        }
        int total = orderService.calculateTotal(cartItems);
        if (total <= 0) {
            return error(HttpStatus.BAD_REQUEST, "결제 금액이 올바르지 않습니다.");
        }
        try {
            OrderRecord saved = orderService.completeOrder(cartItems, total);
            System.out.println("[" + method + "] 주문 저장 완료 #" + saved.getId() + " " + total + "원");
            return ResponseEntity.ok(Map.of("success", true, "orderId", saved.getId(), "totalAmount", total, "method", method));
        } catch (Exception e) {
            e.printStackTrace();
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "주문 저장 중 오류: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> cartItemsOf(Map<String, Object> requestData) {
        Object items = requestData.get("cartItems");
        return items instanceof List ? (List<Map<String, Object>>) items : null;
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
