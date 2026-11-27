package com.malmal.kiosk.controller;

import com.malmal.kiosk.domain.Menu;
import com.malmal.kiosk.domain.OrderRecord;
import com.malmal.kiosk.repository.MenuRepository;
import com.malmal.kiosk.repository.OrderRecordRepository;
import com.malmal.kiosk.repository.AdminRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 관리자 페이지(/admin) API. 프론트 AdminPage.jsx 가 호출하는 경로·응답 형식 기준으로 복원.
 * 로그인은 admin 테이블 계정으로 확인 (원본 DB 방식). 테이블이 비면 AdminInitializer 가 설정값으로 생성.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final MenuRepository menuRepository;
    private final OrderRecordRepository orderRecordRepository;
    private final AdminRepository adminRepository;

    public AdminController(MenuRepository menuRepository,
                           OrderRecordRepository orderRecordRepository,
                           AdminRepository adminRepository) {
        this.menuRepository = menuRepository;
        this.orderRecordRepository = orderRecordRepository;
        this.adminRepository = adminRepository;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String password = body.get("password");
        boolean ok = adminRepository.findByUsername(body.getOrDefault("username", ""))
                .map(admin -> admin.getPassword().equals(password))
                .orElse(false);
        return ok
                ? Map.of("success", true)
                : Map.of("success", false, "message", "아이디 또는 비밀번호가 올바르지 않습니다.");
    }

    @GetMapping("/menus")
    public List<Menu> menus() {
        return menuRepository.findAll();
    }

    @PutMapping("/menus/{id}/stock")
    public ResponseEntity<Menu> updateStock(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer stock = body.get("stock");
        if (stock == null) return ResponseEntity.badRequest().build();
        return menuRepository.findById(id)
                .map(menu -> {
                    menu.setStock(Math.max(0, stock));
                    return ResponseEntity.ok(menuRepository.save(menu));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        List<OrderRecord> orders = todayOrders();
        long sales = orders.stream().mapToLong(OrderRecord::getTotalAmount).sum();
        return Map.of("sales", sales, "orders", orders.size());
    }

    @GetMapping("/orders/today")
    public List<OrderRecord> todayOrders() {
        LocalDate today = LocalDate.now();
        return orderRecordRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
                today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }
}
