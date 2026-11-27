package com.malmal.kiosk.domain;

import jakarta.persistence.*;

/** 관리자(/admin) 로그인 계정. 원본 DB(malmal_db.admin) 구조 그대로 복원. */
@Entity
@Table(name = "admin")
public class Admin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    protected Admin() {}

    public Admin(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
}
