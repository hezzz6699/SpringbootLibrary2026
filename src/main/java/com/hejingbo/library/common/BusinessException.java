package com.hejingbo.library.common;

import org.springframework.http.HttpStatus;

/**
 * 业务异常：由全局异常处理器转换为统一 JSON。
 */
public class BusinessException extends RuntimeException {

    private final int status;

    public BusinessException(String message) {
        this(HttpStatus.BAD_REQUEST.value(), message);
    }

    public BusinessException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST.value(), message);
    }

    public static BusinessException unauthorized(String message) {
        return new BusinessException(HttpStatus.UNAUTHORIZED.value(), message);
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException(HttpStatus.FORBIDDEN.value(), message);
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(HttpStatus.NOT_FOUND.value(), message);
    }
}
