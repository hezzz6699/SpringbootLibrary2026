package com.hejingbo.library.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hejingbo.library.common.BusinessException;
import com.hejingbo.library.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 轻量 JWT（HS256）实现，不引入完整 Spring Security 过滤器链，
 * 由 AuthInterceptor 统一做登录拦截。
 */
@Service
public class TokenService {

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long expireSeconds;

    public TokenService(ObjectMapper objectMapper,
                        @Value("${app.jwt.secret}") String secret,
                        @Value("${app.jwt.expire-hours:12}") long expireHours) {
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expireSeconds = Math.max(1, expireHours) * 3600;
    }

    public String create(User user) {
        try {
            String header = base64Url(objectMapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", user.getId());
            payload.put("role", user.getRole());
            payload.put("name", user.getName());
            payload.put("iat", Instant.now().getEpochSecond());
            payload.put("exp", Instant.now().plusSeconds(expireSeconds).getEpochSecond());
            String body = base64Url(objectMapper.writeValueAsBytes(payload));
            String content = header + "." + body;
            return content + "." + sign(content);
        } catch (Exception e) {
            throw new IllegalStateException("生成登录令牌失败", e);
        }
    }

    public TokenClaims parse(String token) {
        if (token == null || token.isBlank()) {
            throw BusinessException.unauthorized("请先登录");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw BusinessException.unauthorized("登录凭证格式不正确");
        }
        String content = parts[0] + "." + parts[1];
        String expected = sign(content);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            throw BusinessException.unauthorized("登录凭证无效");
        }
        try {
            JsonNode node = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            long exp = node.path("exp").asLong();
            if (exp <= Instant.now().getEpochSecond()) {
                throw BusinessException.unauthorized("登录已过期，请重新登录");
            }
            return new TokenClaims(
                    node.path("sub").asText(),
                    node.path("role").asText(),
                    node.path("name").asText(),
                    exp
            );
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw BusinessException.unauthorized("登录凭证无效");
        }
    }

    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return base64Url(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record TokenClaims(String userId, String role, String name, long expireAt) {
    }
}
