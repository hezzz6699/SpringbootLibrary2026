package com.hejingbo.library.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 操作日志。由 AOP 切面自动写入。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "operation_log")
public class OperationLog extends BaseEntity {

    @Column(name = "user_id", length = 36)
    private String userId;

    @Column(name = "user_name", length = 50)
    private String userName;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(length = 10)
    private String method;

    @Column(length = 255)
    private String uri;

    @Column(length = 64)
    private String ip;

    @Column(nullable = false)
    private boolean success;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "duration_ms")
    private Long durationMs;
}
