package com.malmal.kiosk.service;

import com.malmal.kiosk.domain.Admin;
import com.malmal.kiosk.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * admin 테이블이 비어 있을 때만 설정값(app.admin.*)으로 관리자 계정 1개를 만든다.
 * 이미 계정이 있으면 아무것도 하지 않음 (기존 계정·비밀번호 유지).
 */
@Component
public class AdminInitializer implements CommandLineRunner {

    private final AdminRepository adminRepository;
    private final String username;
    private final String password;

    public AdminInitializer(AdminRepository adminRepository,
                            @Value("${app.admin.username:}") String username,
                            @Value("${app.admin.password:}") String password) {
        this.adminRepository = adminRepository;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (adminRepository.count() > 0) return;
        if (username.isBlank() || password.isBlank()) {
            System.out.println(">>> 관리자 계정이 없습니다. ADMIN_USERNAME / ADMIN_PASSWORD 를 설정하면 자동 생성됩니다.");
            return;
        }
        adminRepository.save(new Admin(username, password));
        System.out.println(">>> 관리자 계정 생성: " + username);
    }
}
