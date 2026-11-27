package com.malmal.kiosk.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 결제 완료된 주문 기록. 관리자 페이지의 오늘 매출/주문 목록/영수증에 사용.
 * (PaymentController 의 생성자 호출과 AdminPage 가 읽는 필드 기준으로 복원)
 */
@Entity
@Table(name = "order_record")
public class OrderRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer totalAmount;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(columnDefinition = "TEXT")
    private String cartItemsJson;

    protected OrderRecord() {}

    public OrderRecord(Integer totalAmount, LocalDateTime createdAt, String cartItemsJson) {
        this.totalAmount = totalAmount;
        this.createdAt = createdAt;
        this.cartItemsJson = cartItemsJson;
    }

    public Long getId() { return id; }
    public Integer getTotalAmount() { return totalAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCartItemsJson() { return cartItemsJson; }
}
