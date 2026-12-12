package com.hejingbo.library.aop;

import com.hejingbo.library.entity.OperationLog;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.OperationLogRepository;
import com.hejingbo.library.security.AuthContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 面向切面（AOP）记录每种业务操作的日志：操作人、动作、URI、IP、耗时、结果。
 */
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    private final OperationLogRepository operationLogRepository;

    @Around("@annotation(operation)")
    public Object record(ProceedingJoinPoint joinPoint, LogOperation operation) throws Throwable {
        long start = System.currentTimeMillis();
        boolean success = true;
        String errorMessage = null;
        Object result = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable throwable) {
            success = false;
            errorMessage = throwable.getMessage();
            throw throwable;
        } finally {
            try {
                saveLog(operation.value(), success, errorMessage, System.currentTimeMillis() - start);
            } catch (Exception e) {
                log.warn("写入操作日志失败", e);
            }
        }
    }

    private void saveLog(String action, boolean success, String errorMessage, long duration) {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return;
        }
        User user = AuthContext.getOrNull();
        OperationLog entity = new OperationLog();
        if (user != null) {
            entity.setUserId(user.getId());
            entity.setUserName(user.getName());
        } else {
            Object loginName = request.getAttribute("logUserName");
            entity.setUserName(loginName == null ? "匿名用户" : String.valueOf(loginName));
        }
        entity.setAction(action);
        entity.setMethod(request.getMethod());
        entity.setUri(request.getRequestURI());
        entity.setIp(clientIp(request));
        entity.setSuccess(success);
        entity.setErrorMessage(truncate(errorMessage, 500));
        entity.setDurationMs(duration);
        operationLogRepository.save(entity);
    }

    private HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            return servletAttributes.getRequest();
        }
        return null;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
