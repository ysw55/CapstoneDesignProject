package com.malmal.kiosk.repository;

import com.malmal.kiosk.domain.OrderRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRecordRepository extends JpaRepository<OrderRecord, Long> {

    // [start, end) 구간의 주문을 최신순으로 조회 (오늘 주문 목록·매출 집계)
    List<OrderRecord> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            LocalDateTime start, LocalDateTime end);
}
