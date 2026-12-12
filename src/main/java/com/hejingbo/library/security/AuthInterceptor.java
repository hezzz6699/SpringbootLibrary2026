package com.hejingbo.library.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 登录拦截器：除登录、注册、SSE 连接外，所有 /api/** 必须携带有效 Bearer Token。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final Set<String> PUBLIC_APIS = Set.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/health",
            "/api/notifications/stream"
    );

    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        if (!path.startsWith("/api/") || PUBLIC_APIS.contains(path)) {
            return true;
        }

        String token = resolveToken(request);
        if (token == null) {
            writeUnauthorized(response, "请先登录后再操作");
            return false;
        }

        TokenService.TokenClaims claims;
        try {
            claims = tokenService.parse(token);
        } catch (Exception e) {
            writeUnauthorized(response, e.getMessage() == null ? "登录凭证无效" : e.getMessage());
            return false;
        }

        User user = userRepository.findById(claims.userId()).orElse(null);
        if (user == null) {
            writeUnauthorized(response, "用户不存在，请重新登录");
            return false;
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            writeUnauthorized(response, "账号已被停用，请联系管理员");
            return false;
        }

        request.setAttribute("currentUser", user);
        AuthContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AuthContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7).trim();
            if (!token.isEmpty()) {
                return token;
            }
        }
        // EventSource 不能自定义请求头，SSE 端点通过 query 参数传递 token
        if ("/api/notifications/stream".equals(request.getRequestURI())) {
            return request.getParameter("token");
        }
        return null;
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(401, message));
    }
}
