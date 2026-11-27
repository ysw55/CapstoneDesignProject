package com.malmal.kiosk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class KioskApplication {

	public static void main(String[] args) {
		// 서버(도커 등)가 UTC여도 주문 시각·"오늘 매출"이 한국 시간 기준이 되도록 고정
		TimeZone.setDefault(TimeZone.getTimeZone(System.getenv().getOrDefault("APP_TIMEZONE", "Asia/Seoul")));
		SpringApplication.run(KioskApplication.class, args);
	}

}
