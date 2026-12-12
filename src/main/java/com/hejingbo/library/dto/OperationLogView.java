package com.hejingbo.library.dto;

import com.hejingbo.library.entity.OperationLog;

import java.time.LocalDateTime;

public record OperationLogView(
        String id,
        String userName,
        String action,
        String method,
        String uri,
        String ip,
        boolean success,
        String errorMessage,
        Long durationMs,
        LocalDateTime createTime
) {

    public static OperationLogView from(OperationLog log) {
        return new OperationLogView(
                log.getId(),
                log.getUserName(),
                log.getAction(),
                log.getMethod(),
                log.getUri(),
                log.getIp(),
                log.isSuccess(),
                log.getErrorMessage(),
                log.getDurationMs(),
                log.getCreateTime()
        );
    }
}
