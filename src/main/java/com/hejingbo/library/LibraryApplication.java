package com.hejingbo.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 图书馆信息管理系统启动类。
 *
 * <p>技术栈：Spring Boot 3 + Spring Data JPA + MySQL 8 + 原生 HTML/CSS/JavaScript。</p>
 */
@EnableScheduling
@SpringBootApplication
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }
}
