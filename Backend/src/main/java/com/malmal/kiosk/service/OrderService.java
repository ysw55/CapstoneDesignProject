package com.malmal.kiosk.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.malmal.kiosk.domain.Menu;
import com.malmal.kiosk.domain.OrderRecord;
import com.malmal.kiosk.repository.MenuRepository;
import com.malmal.kiosk.repository.OrderRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 결제 완료 후 공통 처리: 재고 차감(세트는 구성품까지) + 주문 기록 저장.
 * 토스 승인 / 현금 / 시연용 카드 결제가 모두 이 메서드를 사용한다.
 */
@Service
public class OrderService {

    private final MenuRepository menuRepository;
    private final OrderRecordRepository orderRecordRepository;
    private final ObjectMapper objectMapper;

    public OrderService(MenuRepository menuRepository, OrderRecordRepository orderRecordRepository, ObjectMapper objectMapper) {
        this.menuRepository = menuRepository;
        this.orderRecordRepository = orderRecordRepository;
        this.objectMapper = objectMapper;
    }

    /** cartItems 합계(price × count). 금액 검증·현금/시연 결제 총액 계산에 사용 */
    public int calculateTotal(List<Map<String, Object>> cartItems) {
        int total = 0;
        for (Map<String, Object> item : cartItems) {
            Number count = (Number) item.get("count");
            Number price = (Number) item.get("price");
            if (count != null && price != null) total += count.intValue() * price.intValue();
        }
        return total;
    }

    @Transactional
    public OrderRecord completeOrder(List<Map<String, Object>> cartItems, int totalAmount) {
        for (Map<String, Object> item : cartItems) {
            Number menuIdNum = (Number) item.get("id");
            Number countNum = (Number) item.get("count");
            if (menuIdNum == null || countNum == null) continue;
            int count = countNum.intValue();

            Menu menu = menuRepository.findById(menuIdNum.longValue()).orElse(null);
            if (menu == null || menu.getStock() == null) {
                System.out.println("[주문] 메뉴를 찾을 수 없어 재고 차감 생략. menuId=" + menuIdNum);
                continue;
            }
            menu.setStock(Math.max(0, menu.getStock() - count));

            // 세트 메뉴일 경우 구성 단품들의 재고도 차감
            if (menu.getComponentNames() != null && !menu.getComponentNames().isEmpty()) {
                for (String compName : menu.getComponentNames().split(",")) {
                    menuRepository.findByName(compName.trim()).ifPresent(comp -> {
                        if (comp.getStock() != null) comp.setStock(Math.max(0, comp.getStock() - count));
                    });
                }
            }
        }

        String cartItemsJson;
        try {
            cartItemsJson = objectMapper.writeValueAsString(cartItems);
        } catch (Exception e) {
            cartItemsJson = "[]";
        }
        return orderRecordRepository.save(new OrderRecord(totalAmount, LocalDateTime.now(), cartItemsJson));
    }
}
